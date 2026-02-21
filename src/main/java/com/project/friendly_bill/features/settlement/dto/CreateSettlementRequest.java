package com.project.friendly_bill.features.settlement.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.math.BigDecimal;
import java.util.UUID;

@Data
public class CreateSettlementRequest {
    @NotNull
    private UUID fromUserId;

    @NotNull
    private UUID toUserId;

    @NotNull
    @DecimalMin(value = "0.01")
    private BigDecimal amount;

    private String paymentMethod;

    private String note;
}
