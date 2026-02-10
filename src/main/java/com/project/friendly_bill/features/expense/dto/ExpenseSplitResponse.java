package com.project.friendly_bill.features.expense.dto;

import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.time.ZonedDateTime;
import java.util.UUID;

@Data
@Builder
public class ExpenseSplitResponse {
    private UUID id;
    private UUID userId;
    private String userFullName;
    private String userEmail;
    private BigDecimal shareAmount;
    private BigDecimal percentage;
    private Boolean isSettled;
    private ZonedDateTime settledAt;
}
