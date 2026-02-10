package com.project.friendly_bill.features.expense.service;

import com.project.friendly_bill.features.expense.dto.CreateExpenseRequest;
import com.project.friendly_bill.features.expense.dto.ExpenseResponse;
import com.project.friendly_bill.features.expense.dto.UpdateExpenseRequest;

import java.util.List;
import java.util.UUID;

public interface ExpenseService {
    void validateGroupMember(String userEmail, UUID groupId);
    ExpenseResponse createExpense(String userEmail, UUID groupId, CreateExpenseRequest request);
    List<ExpenseResponse> getExpenses(String userEmail, UUID groupId);
    ExpenseResponse getExpense(String userEmail, UUID groupId, UUID expenseId);
    ExpenseResponse updateExpense(String userEmail, UUID groupId, UUID expenseId, UpdateExpenseRequest request);
    void deleteExpense(String userEmail, UUID groupId, UUID expenseId);
}
