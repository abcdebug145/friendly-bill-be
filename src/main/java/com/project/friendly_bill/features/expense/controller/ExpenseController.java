package com.project.friendly_bill.features.expense.controller;

import com.project.friendly_bill.features.expense.dto.CreateExpenseRequest;
import com.project.friendly_bill.features.expense.dto.ExpenseResponse;
import com.project.friendly_bill.features.expense.dto.UpdateExpenseRequest;
import com.project.friendly_bill.features.expense.service.ExpenseService;
import com.project.friendly_bill.shared.common.api.ApiResponse;
import com.project.friendly_bill.shared.exception.ErrorCode;
import com.project.friendly_bill.shared.exception.FBException;
import com.project.friendly_bill.shared.service.CloudinaryUploadService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.security.core.Authentication;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/groups/{groupId}/expenses")
@RequiredArgsConstructor
public class ExpenseController {

    private final ExpenseService expenseService;
    private final CloudinaryUploadService cloudinaryUploadService;

    @PostMapping(value = "/attachments", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ApiResponse<Map<String, String>> uploadAttachment(
            Authentication authentication,
            @PathVariable UUID groupId,
            @RequestParam("file") MultipartFile file) {
        try {
            expenseService.validateGroupMember(authentication.getName(), groupId);
            String url = cloudinaryUploadService.upload(file, "friendly-bill/expenses");
            if (url == null || url.isBlank()) {
                throw new FBException(ErrorCode.UNCATEGORIZED_EXCEPTION);
            }
            return ApiResponse.<Map<String, String>>builder()
                    .data(Map.of("url", url))
                    .message("Attachment uploaded successfully")
                    .build();
        } catch (IllegalArgumentException ex) {
            throw new FBException(ErrorCode.BAD_REQUEST);
        } catch (FBException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new FBException(ErrorCode.UNCATEGORIZED_EXCEPTION);
        }
    }

    @PostMapping
    public ApiResponse<ExpenseResponse> createExpense(
            Authentication authentication,
            @PathVariable UUID groupId,
            @RequestBody @Valid CreateExpenseRequest request) {
        return ApiResponse.<ExpenseResponse>builder()
                .data(expenseService.createExpense(authentication.getName(), groupId, request))
                .message("Expense created successfully")
                .build();
    }

    @GetMapping
    public ApiResponse<List<ExpenseResponse>> getExpenses(
            Authentication authentication,
            @PathVariable UUID groupId) {
        return ApiResponse.<List<ExpenseResponse>>builder()
                .data(expenseService.getExpenses(authentication.getName(), groupId))
                .message("Expenses fetched successfully")
                .build();
    }

    @GetMapping("/{expenseId}")
    public ApiResponse<ExpenseResponse> getExpense(
            Authentication authentication,
            @PathVariable UUID groupId,
            @PathVariable UUID expenseId) {
        return ApiResponse.<ExpenseResponse>builder()
                .data(expenseService.getExpense(authentication.getName(), groupId, expenseId))
                .message("Expense fetched successfully")
                .build();
    }

    @PutMapping("/{expenseId}")
    public ApiResponse<ExpenseResponse> updateExpense(
            Authentication authentication,
            @PathVariable UUID groupId,
            @PathVariable UUID expenseId,
            @RequestBody @Valid UpdateExpenseRequest request) {
        return ApiResponse.<ExpenseResponse>builder()
                .data(expenseService.updateExpense(authentication.getName(), groupId, expenseId, request))
                .message("Expense updated successfully")
                .build();
    }

    @DeleteMapping("/{expenseId}")
    public ApiResponse<Void> deleteExpense(
            Authentication authentication,
            @PathVariable UUID groupId,
            @PathVariable UUID expenseId) {
        expenseService.deleteExpense(authentication.getName(), groupId, expenseId);
        return ApiResponse.<Void>builder()
                .message("Expense deleted successfully")
                .build();
    }
}
