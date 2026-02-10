package com.project.friendly_bill.features.expense.dto;

import com.project.friendly_bill.shared.common.enums.SplitType;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.Data;

import java.math.BigDecimal;
import java.time.ZonedDateTime;
import java.util.List;
import java.util.UUID;

@Data
public class CreateExpenseRequest {

    @NotNull(message = "Amount is required")
    @Positive(message = "Amount must be positive")
    private BigDecimal amount;

    @NotBlank(message = "Description is required")
    private String description;

    private String category;

    private ZonedDateTime expenseDate;

    private String notes;

    private String receiptImageUrl;

    /** null → người dùng hiện tại trả */
    private UUID paidByUserId;

    /** Mặc định EQUAL */
    private SplitType splitType = SplitType.EQUAL;

    /**
     * Danh sách thành viên chia tiền.
     * null / rỗng → chia đều cho tất cả thành viên đã ACCEPTED.
     * PERCENTAGE: mỗi item phải có percentage.
     */
    @Valid
    private List<ExpenseSplitRequest> splits;
}
