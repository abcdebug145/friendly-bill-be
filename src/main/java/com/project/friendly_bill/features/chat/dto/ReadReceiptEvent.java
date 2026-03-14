package com.project.friendly_bill.features.chat.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ReadReceiptEvent {
    private String type = "READ";
    private UUID groupId;
    private UUID userId;
    private UUID lastReadMessageId;
}
