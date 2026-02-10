package com.project.friendly_bill.features.expense.dto;

import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.time.ZonedDateTime;
import java.util.List;
import java.util.UUID;

@Data
@Builder
public class ExpenseResponse {
    private UUID id;
    private UUID groupId;
    private UUID paidBy;
    private String paidByName;
    private String paidByEmail;
    private BigDecimal amount;
    private String description;
    private String category;
    private ZonedDateTime expenseDate;
    private String notes;
    private String receiptImageUrl;
    private ZonedDateTime createdAt;
    private List<ExpenseSplitResponse> splits;
}
