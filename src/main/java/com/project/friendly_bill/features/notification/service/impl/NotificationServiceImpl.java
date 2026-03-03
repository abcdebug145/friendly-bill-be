package com.project.friendly_bill.features.notification.service.impl;

import com.project.friendly_bill.features.notification.dto.NotificationResponse;
import com.project.friendly_bill.features.notification.service.NotificationService;
import com.project.friendly_bill.features.user.entity.Notification;
import com.project.friendly_bill.features.user.entity.User;
import com.project.friendly_bill.features.user.repository.NotificationRepository;
import com.project.friendly_bill.features.user.repository.UserRepository;
import com.project.friendly_bill.shared.exception.ErrorCode;
import com.project.friendly_bill.shared.exception.FBException;
import lombok.RequiredArgsConstructor;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Map;
import java.util.UUID;
import java.util.List;

@Service
@RequiredArgsConstructor
public class NotificationServiceImpl implements NotificationService {

    private final NotificationRepository notificationRepository;
    private final UserRepository userRepository;
    private final SimpMessagingTemplate messagingTemplate;

    @Override
    @Transactional
    public NotificationResponse notify(UUID userId, String type, String title, String body, String link) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new FBException(ErrorCode.USER_NOT_FOUND));
        Notification notification = Notification.builder()
                .user(user)
                .type(type)
                .content(toContent(title, body, link))
                .isRead(false)
                .build();
        Notification saved = notificationRepository.save(notification);
        NotificationResponse response = toResponse(saved);
        messagingTemplate.convertAndSendToUser(user.getEmail(), "/queue/notifications", response);
        return response;
    }

    @Override
    @Transactional(readOnly = true)
    public List<NotificationResponse> list(String userEmail) {
        User user = userRepository.findByEmail(userEmail)
                .orElseThrow(() -> new FBException(ErrorCode.USER_NOT_FOUND));
        return notificationRepository.findByUserIdOrderByCreatedAtDesc(user.getId())
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @Override
    @Transactional
    public void markRead(String userEmail, UUID notificationId) {
        User user = userRepository.findByEmail(userEmail)
                .orElseThrow(() -> new FBException(ErrorCode.USER_NOT_FOUND));
        Notification notification = notificationRepository.findById(notificationId)
                .orElseThrow(() -> new FBException(ErrorCode.NOT_FOUND));
        if (!notification.getUser().getId().equals(user.getId())) {
            throw new FBException(ErrorCode.UNAUTHORIZED_ACCESS);
        }
        notification.setIsRead(true);
        notificationRepository.save(notification);
    }

    private Map<String, String> toContent(String title, String body, String link) {
        return Map.of(
                "title", title == null ? "" : title,
                "body", body == null ? "" : body,
                "link", link == null ? "" : link);
    }

    private NotificationResponse toResponse(Notification notification) {
        Map<String, String> content = notification.getContent() == null ? Map.of() : notification.getContent();
        String title = content.getOrDefault("title", "");
        String body = content.getOrDefault("body", "");
        String link = content.getOrDefault("link", "");

        return NotificationResponse.builder()
                .id(notification.getId())
                .userId(notification.getUser() != null ? notification.getUser().getId() : null)
                .type(notification.getType())
                .title(title)
                .body(body)
                .link(link)
                .isRead(notification.getIsRead())
                .createdAt(notification.getCreatedAt())
                .build();
    }
}
