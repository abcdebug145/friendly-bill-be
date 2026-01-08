package com.project.friendly_bill.features.group.dto;

import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.util.Map;
import java.util.UUID;

@Data
@Builder
public class GroupSummaryResponse {
    private UUID groupId;
    private BigDecimal totalSpent;
    private BigDecimal totalSettled;
    private int expenseCount;
    private int settlementCount;
    private Map<String, BigDecimal> totalsByCategory;
    private UUID topSpenderId;
    private String topSpenderName;
    private String topSpenderEmail;
    private BigDecimal topSpenderAmount;
}
