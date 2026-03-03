package com.project.friendly_bill.features.notification.service;

import com.project.friendly_bill.features.notification.dto.NotificationResponse;

import java.util.List;
import java.util.UUID;

public interface NotificationService {
    NotificationResponse notify(UUID userId, String type, String title, String body, String link);

    List<NotificationResponse> list(String userEmail);

    void markRead(String userEmail, UUID notificationId);
}
