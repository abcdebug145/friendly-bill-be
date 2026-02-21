package com.project.friendly_bill.features.settlement.dto;

import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.time.ZonedDateTime;
import java.util.UUID;

@Data
@Builder
public class SettlementResponse {
    private UUID id;
    private UUID groupId;
    private UUID fromUserId;
    private String fromUserName;
    private String fromUserEmail;
    private UUID toUserId;
    private String toUserName;
    private String toUserEmail;
    private BigDecimal amount;
    private ZonedDateTime settlementDate;
    private String paymentMethod;
    private String notes;
    private String status;
    private ZonedDateTime createdAt;
}
