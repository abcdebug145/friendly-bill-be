package com.project.friendly_bill.shared.config;

import java.security.Principal;
import java.util.UUID;

import org.springframework.lang.NonNull;
import org.springframework.messaging.Message;
import org.springframework.messaging.MessageChannel;
import org.springframework.messaging.simp.stomp.StompCommand;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.messaging.support.ChannelInterceptor;
import org.springframework.messaging.support.MessageHeaderAccessor;
import org.springframework.stereotype.Component;

import org.springframework.messaging.MessagingException;

import com.project.friendly_bill.features.group.repository.GroupMemberRepository;
import com.project.friendly_bill.features.user.repository.UserRepository;

import lombok.RequiredArgsConstructor;

/**
 * Chỉ cho phép SUBSCRIBE các topic group nếu user là thành viên ACCEPTED.
 */
@Component
@RequiredArgsConstructor
public class StompSubscribeChannelInterceptor implements ChannelInterceptor {

    private final UserRepository userRepository;
    private final GroupMemberRepository groupMemberRepository;

    @Override
    public Message<?> preSend(@NonNull Message<?> message, @NonNull MessageChannel channel) {
        StompHeaderAccessor accessor = MessageHeaderAccessor.getAccessor(message, StompHeaderAccessor.class);
        if (accessor == null) {
            return message;
        }

        if (!StompCommand.SUBSCRIBE.equals(accessor.getCommand())) {
            return message;
        }

        String dest = accessor.getDestination();
        if (dest == null || !dest.startsWith("/topic/group.")) {
            return message;
        }

        UUID groupId = extractGroupId(dest);
        if (groupId == null) {
            throw new org.springframework.messaging.MessagingException("Invalid topic");
        }

        Principal user = accessor.getUser();
        if (user == null || user.getName() == null) {
            throw new org.springframework.messaging.MessagingException("Unauthenticated");
        }

        var u = userRepository.findByEmail(user.getName())
                .orElseThrow(() -> new MessagingException("User not found"));
        var member = groupMemberRepository.findByGroupIdAndUserId(groupId, u.getId())
                .orElseThrow(() -> new MessagingException("Not a group member"));
        if (!"ACCEPTED".equals(member.getInvitationStatus())) {
            throw new MessagingException("Membership not accepted");
        }

        return message;
    }

    private static UUID extractGroupId(String dest) {
        String prefix = "/topic/group.";
        if (!dest.startsWith(prefix)) {
            return null;
        }
        String rest = dest.substring(prefix.length());
        int dot = rest.indexOf('.');
        String idPart = dot < 0 ? rest : rest.substring(0, dot);
        try {
            return UUID.fromString(idPart);
        } catch (IllegalArgumentException e) {
            return null;
        }
    }
}
