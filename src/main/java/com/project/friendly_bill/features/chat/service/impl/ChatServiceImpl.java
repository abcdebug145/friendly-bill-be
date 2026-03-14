package com.project.friendly_bill.features.chat.service.impl;

import java.time.ZonedDateTime;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import org.springframework.data.domain.PageRequest;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.project.friendly_bill.features.chat.dto.ChatWsEnvelope;
import com.project.friendly_bill.features.chat.dto.EditMessageRequest;
import com.project.friendly_bill.features.chat.dto.MessageResponse;
import com.project.friendly_bill.features.chat.dto.PresenceEvent;
import com.project.friendly_bill.features.chat.dto.ReadReceiptEvent;
import com.project.friendly_bill.features.chat.dto.SendMessageRequest;
import com.project.friendly_bill.features.chat.dto.TypingEvent;
import com.project.friendly_bill.features.chat.entity.Message;
import com.project.friendly_bill.features.chat.repository.MessageRepository;
import com.project.friendly_bill.features.chat.service.ChatService;
import com.project.friendly_bill.features.chat.service.PresenceService;
import com.project.friendly_bill.features.group.entity.Group;
import com.project.friendly_bill.features.group.entity.GroupMember;
import com.project.friendly_bill.features.group.repository.GroupMemberRepository;
import com.project.friendly_bill.features.group.repository.GroupRepository;
import com.project.friendly_bill.features.notification.service.NotificationService;
import com.project.friendly_bill.features.user.entity.User;
import com.project.friendly_bill.features.user.repository.UserRepository;
import com.project.friendly_bill.shared.exception.ErrorCode;
import com.project.friendly_bill.shared.exception.FBException;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class ChatServiceImpl implements ChatService {

    private static final int RATE_WINDOW_MS = 10_000;
    private static final int RATE_MAX = 30;

    private final MessageRepository messageRepository;
    private final GroupRepository groupRepository;
    private final GroupMemberRepository groupMemberRepository;
    private final UserRepository userRepository;
    private final SimpMessagingTemplate messagingTemplate;
    private final PresenceService presenceService;
    private final NotificationService notificationService;

    private final Map<String, Deque<Long>> sendRate = new ConcurrentHashMap<>();

    @Override
    public void assertMember(String userEmail, UUID groupId) {
        User user = userRepository.findByEmail(userEmail)
                .orElseThrow(() -> new FBException(ErrorCode.USER_NOT_FOUND));
        GroupMember member = groupMemberRepository.findByGroupIdAndUserId(groupId, user.getId())
                .orElseThrow(() -> new FBException(ErrorCode.UNAUTHORIZED_ACCESS));
        if (!"ACCEPTED".equals(member.getInvitationStatus())) {
            throw new FBException(ErrorCode.UNAUTHORIZED_ACCESS);
        }
    }

    @Override
    @Transactional
    public MessageResponse send(String userEmail, UUID groupId, SendMessageRequest request) {
        assertMember(userEmail, groupId);
        checkRate(userEmail);

        User sender = userRepository.findByEmail(userEmail)
                .orElseThrow(() -> new FBException(ErrorCode.USER_NOT_FOUND));
        Group group = groupRepository.findById(groupId)
                .orElseThrow(() -> new FBException(ErrorCode.GROUP_NOT_FOUND));

        String type = request.getMessageType() == null ? "TEXT" : request.getMessageType();
        String content = request.getContent() == null ? "" : request.getContent().trim();
        String attachment = request.getAttachmentUrl();

        if (("TEXT".equals(type) || type.isBlank()) && content.isEmpty() && (attachment == null || attachment.isBlank())) {
            throw new FBException(ErrorCode.BAD_REQUEST);
        }

        Message msg = Message.builder()
                .group(group)
                .sender(sender)
                .content(content.isEmpty() ? null : content)
                .messageType(type)
                .attachmentUrl(attachment)
                .isDeleted(false)
                .build();

        msg = messageRepository.save(msg);
        MessageResponse dto = toResponse(msg);

        messagingTemplate.convertAndSend(topicMain(groupId), ChatWsEnvelope.builder()
                .type("MESSAGE")
                .message(dto)
                .build());
        notifyMentionedUsers(groupId, sender, content);

        return dto;
    }

    @Override
    @Transactional
    public MessageResponse edit(String userEmail, UUID groupId, UUID messageId, EditMessageRequest request) {
        assertMember(userEmail, groupId);
        User sender = userRepository.findByEmail(userEmail)
                .orElseThrow(() -> new FBException(ErrorCode.USER_NOT_FOUND));

        Message msg = messageRepository.findByIdAndGroup_Id(messageId, groupId)
                .orElseThrow(() -> new FBException(ErrorCode.NOT_FOUND));
        if (Boolean.TRUE.equals(msg.getIsDeleted())) {
            throw new FBException(ErrorCode.NOT_FOUND);
        }
        if (msg.getSender() == null || !msg.getSender().getId().equals(sender.getId())) {
            throw new FBException(ErrorCode.UNAUTHORIZED_ACCESS);
        }

        msg.setContent(request.getContent().trim());
        msg.setEditedAt(ZonedDateTime.now());
        msg = messageRepository.save(msg);

        MessageResponse dto = toResponse(msg);
        messagingTemplate.convertAndSend(topicMain(groupId), ChatWsEnvelope.builder()
                .type("EDIT")
                .message(dto)
                .build());
        return dto;
    }

    @Override
    @Transactional
    public void delete(String userEmail, UUID groupId, UUID messageId) {
        assertMember(userEmail, groupId);
        User sender = userRepository.findByEmail(userEmail)
                .orElseThrow(() -> new FBException(ErrorCode.USER_NOT_FOUND));

        Message msg = messageRepository.findByIdAndGroup_Id(messageId, groupId)
                .orElseThrow(() -> new FBException(ErrorCode.NOT_FOUND));
        if (msg.getSender() == null || !msg.getSender().getId().equals(sender.getId())) {
            throw new FBException(ErrorCode.UNAUTHORIZED_ACCESS);
        }

        msg.setIsDeleted(true);
        messageRepository.save(msg);

        messagingTemplate.convertAndSend(topicMain(groupId), ChatWsEnvelope.builder()
                .type("DELETE")
                .deletedMessageId(messageId)
                .build());
    }

    @Override
    @Transactional
    public void markRead(String userEmail, UUID groupId, UUID messageId) {
        assertMember(userEmail, groupId);
        User user = userRepository.findByEmail(userEmail)
                .orElseThrow(() -> new FBException(ErrorCode.USER_NOT_FOUND));

        Message msg = messageRepository.findByIdAndGroup_Id(messageId, groupId)
                .orElseThrow(() -> new FBException(ErrorCode.NOT_FOUND));

        GroupMember member = groupMemberRepository.findByGroupIdAndUserId(groupId, user.getId())
                .orElseThrow(() -> new FBException(ErrorCode.MEMBER_NOT_FOUND));

        member.setLastReadMessage(msg);
        member.setLastReadAt(ZonedDateTime.now());
        groupMemberRepository.save(member);

        messagingTemplate.convertAndSend(topicRead(groupId), ReadReceiptEvent.builder()
                .groupId(groupId)
                .userId(user.getId())
                .lastReadMessageId(messageId)
                .build());
    }

    @Override
    @Transactional(readOnly = true)
    public List<MessageResponse> getHistory(String userEmail, UUID groupId, String cursorIso, int limit) {
        assertMember(userEmail, groupId);
        int safe = Math.max(1, Math.min(100, limit));
        var pageable = PageRequest.of(0, safe);

        List<Message> page;
        if (cursorIso == null || cursorIso.isBlank()) {
            page = messageRepository.findByGroupIdOrderByCreatedAtDesc(groupId, pageable);
        } else {
            ZonedDateTime before = ZonedDateTime.parse(cursorIso);
            page = messageRepository.findByGroupIdAndCreatedAtBeforeOrderByCreatedAtDesc(groupId, before, pageable);
        }

        List<MessageResponse> out = new ArrayList<>();
        for (int i = page.size() - 1; i >= 0; i--) {
            out.add(toResponse(page.get(i)));
        }
        return out;
    }

    @Override
    @Transactional(readOnly = true)
    public void broadcastTyping(String userEmail, UUID groupId, boolean typing) {
        assertMember(userEmail, groupId);
        User user = userRepository.findByEmail(userEmail)
                .orElseThrow(() -> new FBException(ErrorCode.USER_NOT_FOUND));
        TypingEvent ev = TypingEvent.builder()
                .groupId(groupId)
                .userId(user.getId())
                .userEmail(user.getEmail())
                .typing(typing)
                .build();
        messagingTemplate.convertAndSend(topicTyping(groupId), ev);
    }

    @Override
    @Transactional(readOnly = true)
    public void heartbeat(String userEmail, UUID groupId) {
        assertMember(userEmail, groupId);
        User user = userRepository.findByEmail(userEmail)
                .orElseThrow(() -> new FBException(ErrorCode.USER_NOT_FOUND));
        presenceService.heartbeat(groupId, user.getId());
        var online = presenceService.getOnlineUserIds(groupId);
        messagingTemplate.convertAndSend(topicPresence(groupId), PresenceEvent.builder()
                .groupId(groupId)
                .onlineUserIds(online)
                .build());
    }

    @Override
    @Transactional(readOnly = true)
    public Set<UUID> getOnlineUserIds(String userEmail, UUID groupId) {
        assertMember(userEmail, groupId);
        return presenceService.getOnlineUserIds(groupId);
    }

    private static String topicMain(UUID groupId) {
        return "/topic/group." + groupId;
    }

    private static String topicTyping(UUID groupId) {
        return "/topic/group." + groupId + ".typing";
    }

    private static String topicRead(UUID groupId) {
        return "/topic/group." + groupId + ".read";
    }

    private static String topicPresence(UUID groupId) {
        return "/topic/group." + groupId + ".presence";
    }

    private void checkRate(String userEmail) {
        long now = System.currentTimeMillis();
        Deque<Long> dq = sendRate.computeIfAbsent(userEmail, k -> new ArrayDeque<>());
        synchronized (dq) {
            while (!dq.isEmpty() && now - dq.peekFirst() > RATE_WINDOW_MS) {
                dq.pollFirst();
            }
            if (dq.size() >= RATE_MAX) {
                throw new FBException(ErrorCode.BAD_REQUEST);
            }
            dq.addLast(now);
        }
    }

    private void notifyMentionedUsers(UUID groupId, User sender, String content) {
        if (content == null || !content.contains("@")) {
            return;
        }
        for (String raw : content.split("\\s+")) {
            String email = raw.replaceAll("^[^@]*@", "@").replaceAll("[^A-Za-z0-9@._+-]", "");
            if (email.startsWith("@")) {
                email = email.substring(1);
            }
            if (email.isBlank() || email.equalsIgnoreCase(sender.getEmail())) {
                continue;
            }
            userRepository.findByEmail(email).ifPresent(user -> {
                boolean isMember = groupMemberRepository.findByGroupIdAndUserId(groupId, user.getId())
                        .filter(m -> "ACCEPTED".equals(m.getInvitationStatus()))
                        .isPresent();
                if (isMember) {
                    notificationService.notify(
                            user.getId(),
                            "CHAT_MENTION",
                            "Bạn được nhắc trong chat",
                            sender.getFullName() + " đã nhắc bạn trong nhóm.",
                            "/dashboard?groupId=" + groupId);
                }
            });
        }
    }

    private MessageResponse toResponse(Message m) {
        User s = m.getSender();
        return MessageResponse.builder()
                .id(m.getId())
                .groupId(m.getGroup() != null ? m.getGroup().getId() : null)
                .senderId(s != null ? s.getId() : null)
                .senderEmail(s != null ? s.getEmail() : null)
                .senderName(s != null ? s.getFullName() : null)
                .content(m.getContent())
                .messageType(m.getMessageType())
                .attachmentUrl(m.getAttachmentUrl())
                .isDeleted(m.getIsDeleted())
                .editedAt(m.getEditedAt())
                .createdAt(m.getCreatedAt())
                .build();
    }
}
