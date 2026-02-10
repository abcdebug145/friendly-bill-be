package com.project.friendly_bill.features.expense.dto;

import com.project.friendly_bill.shared.common.enums.SplitType;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import lombok.Data;

import java.math.BigDecimal;
import java.time.ZonedDateTime;
import java.util.List;
import java.util.UUID;

@Data
public class UpdateExpenseRequest {

    @Positive(message = "Amount must be positive")
    private BigDecimal amount;

    private String description;

    private String category;

    private ZonedDateTime expenseDate;

    private String notes;

    private String receiptImageUrl;

    private UUID paidByUserId;

    private SplitType splitType;

    @Valid
    private List<ExpenseSplitRequest> splits;
}
