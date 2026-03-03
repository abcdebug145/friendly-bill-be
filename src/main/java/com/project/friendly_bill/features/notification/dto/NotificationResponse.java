package com.project.friendly_bill.features.notification.dto;

import lombok.Builder;
import lombok.Data;

import java.time.ZonedDateTime;
import java.util.UUID;

@Data
@Builder
public class NotificationResponse {
    private UUID id;
    private UUID userId;
    private String type;
    private String title;
    private String body;
    private String link;
    private Boolean isRead;
    private ZonedDateTime createdAt;
}
