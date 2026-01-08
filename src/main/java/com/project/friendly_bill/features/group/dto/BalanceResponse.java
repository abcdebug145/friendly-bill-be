package com.project.friendly_bill.features.group.dto;

import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.util.UUID;

@Data
@Builder
public class BalanceResponse {
    private UUID userId;
    private String userName;
    private String userEmail;
    private BigDecimal netAmount;
}
