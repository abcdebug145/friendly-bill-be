package com.project.friendly_bill.features.settlement.controller;

import com.project.friendly_bill.features.settlement.dto.CreateSettlementRequest;
import com.project.friendly_bill.features.settlement.dto.SettlementResponse;
import com.project.friendly_bill.features.settlement.service.SettlementService;
import com.project.friendly_bill.shared.common.api.ApiResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/groups/{groupId}/settlements")
@RequiredArgsConstructor
public class SettlementController {

    private final SettlementService settlementService;

    @PostMapping
    public ApiResponse<SettlementResponse> create(
            Authentication authentication,
            @PathVariable UUID groupId,
            @RequestBody @Valid CreateSettlementRequest request) {
        return ApiResponse.<SettlementResponse>builder()
                .data(settlementService.create(authentication.getName(), groupId, request))
                .message("Settlement created successfully")
                .build();
    }

    @GetMapping
    public ApiResponse<List<SettlementResponse>> list(
            Authentication authentication,
            @PathVariable UUID groupId) {
        return ApiResponse.<List<SettlementResponse>>builder()
                .data(settlementService.list(authentication.getName(), groupId))
                .message("Settlements fetched successfully")
                .build();
    }

    @PostMapping("/{settlementId}/complete")
    public ApiResponse<SettlementResponse> markCompleted(
            Authentication authentication,
            @PathVariable UUID groupId,
            @PathVariable UUID settlementId) {
        return ApiResponse.<SettlementResponse>builder()
                .data(settlementService.markCompleted(authentication.getName(), groupId, settlementId))
                .message("Settlement completed successfully")
                .build();
    }

    @PostMapping("/{settlementId}/cancel")
    public ApiResponse<SettlementResponse> cancel(
            Authentication authentication,
            @PathVariable UUID groupId,
            @PathVariable UUID settlementId) {
        return ApiResponse.<SettlementResponse>builder()
                .data(settlementService.cancel(authentication.getName(), groupId, settlementId))
                .message("Settlement cancelled successfully")
                .build();
    }
}
