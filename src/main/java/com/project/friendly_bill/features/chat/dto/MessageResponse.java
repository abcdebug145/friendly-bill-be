package com.project.friendly_bill.features.chat.dto;

import lombok.Builder;
import lombok.Data;

import java.time.ZonedDateTime;
import java.util.UUID;

@Data
@Builder
public class MessageResponse {
    private UUID id;
    private UUID groupId;
    private UUID senderId;
    private String senderEmail;
    private String senderName;
    private String content;
    private String messageType;
    private String attachmentUrl;
    private Boolean isDeleted;
    private ZonedDateTime editedAt;
    private ZonedDateTime createdAt;
}
