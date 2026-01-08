package com.project.friendly_bill.features.group.dto;

import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.util.UUID;

@Data
@Builder
public class DebtEdgeResponse {
    private UUID fromUserId;
    private String fromUserName;
    private String fromUserEmail;
    private UUID toUserId;
    private String toUserName;
    private String toUserEmail;
    private BigDecimal amount;
}
