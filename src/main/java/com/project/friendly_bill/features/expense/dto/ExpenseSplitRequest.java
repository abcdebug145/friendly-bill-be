package com.project.friendly_bill.features.expense.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.math.BigDecimal;
import java.util.UUID;

@Data
public class ExpenseSplitRequest {
    @NotNull(message = "User ID is required")
    private UUID userId;

    /** Chỉ bắt buộc khi splitType = PERCENTAGE */
    private BigDecimal percentage;
}
