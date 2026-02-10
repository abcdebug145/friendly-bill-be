package com.project.friendly_bill.features.expense.service.impl;

import com.project.friendly_bill.features.expense.dto.*;
import com.project.friendly_bill.features.expense.entity.Expense;
import com.project.friendly_bill.features.expense.entity.ExpenseSplit;
import com.project.friendly_bill.features.expense.repository.ExpenseRepository;
import com.project.friendly_bill.features.expense.repository.ExpenseSplitRepository;
import com.project.friendly_bill.features.expense.service.ExpenseService;
import com.project.friendly_bill.features.group.entity.Group;
import com.project.friendly_bill.features.group.entity.GroupMember;
import com.project.friendly_bill.features.group.repository.GroupMemberRepository;
import com.project.friendly_bill.features.group.repository.GroupRepository;
import com.project.friendly_bill.features.notification.service.NotificationService;
import com.project.friendly_bill.features.user.entity.User;
import com.project.friendly_bill.features.user.repository.UserRepository;
import com.project.friendly_bill.shared.common.enums.SplitType;
import com.project.friendly_bill.shared.exception.ErrorCode;
import com.project.friendly_bill.shared.exception.FBException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.ZonedDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class ExpenseServiceImpl implements ExpenseService {

    private final ExpenseRepository expenseRepository;
    private final ExpenseSplitRepository expenseSplitRepository;
    private final GroupRepository groupRepository;
    private final GroupMemberRepository groupMemberRepository;
    private final UserRepository userRepository;
    private final NotificationService notificationService;

    private User fetchUser(String email) {
        return userRepository.findByEmail(email)
                .orElseThrow(() -> new FBException(ErrorCode.USER_NOT_FOUND));
    }

    private Group fetchGroup(UUID groupId) {
        return groupRepository.findById(groupId)
                .orElseThrow(() -> new FBException(ErrorCode.GROUP_NOT_FOUND));
    }

    private void requireMember(UUID groupId, UUID userId) {
        groupMemberRepository.findByGroupIdAndUserId(groupId, userId)
                .orElseThrow(() -> new FBException(ErrorCode.UNAUTHORIZED_ACCESS));
    }

    @Override
    public void validateGroupMember(String userEmail, UUID groupId) {
        User user = fetchUser(userEmail);
        fetchGroup(groupId);
        requireMember(groupId, user.getId());
    }

    @Override
    @Transactional
    public ExpenseResponse createExpense(String userEmail, UUID groupId, CreateExpenseRequest request) {
        User actor = fetchUser(userEmail);
        Group group = fetchGroup(groupId);
        requireMember(groupId, actor.getId());

        User paidBy = request.getPaidByUserId() != null
                ? userRepository.findById(request.getPaidByUserId())
                        .orElseThrow(() -> new FBException(ErrorCode.USER_NOT_FOUND))
                : actor;

        Expense expense = Expense.builder()
                .group(group)
                .paidBy(paidBy)
                .amount(request.getAmount())
                .description(request.getDescription())
                .category(request.getCategory())
                .expenseDate(request.getExpenseDate() != null ? request.getExpenseDate() : ZonedDateTime.now())
                .notes(request.getNotes())
                .receiptImageUrl(request.getReceiptImageUrl())
                .build();

        expense = expenseRepository.save(expense);

        List<ExpenseSplit> splits = buildSplits(expense, groupId, request.getSplitType(), request.getSplits(), request.getAmount());
        expenseSplitRepository.saveAll(splits);

        notifyGroupMembers(groupId, actor.getId(), "EXPENSE_CREATED", "Chi phí mới",
                actor.getFullName() + " vừa thêm chi phí: " + expense.getDescription());
        return mapToResponse(expense, splits);
    }

    @Override
    public List<ExpenseResponse> getExpenses(String userEmail, UUID groupId) {
        User user = fetchUser(userEmail);
        fetchGroup(groupId);
        requireMember(groupId, user.getId());

        return expenseRepository.findByGroup_IdOrderByExpenseDateDesc(groupId)
                .stream()
                .map(e -> mapToResponse(e, expenseSplitRepository.findByExpenseId(e.getId())))
                .collect(Collectors.toList());
    }

    @Override
    public ExpenseResponse getExpense(String userEmail, UUID groupId, UUID expenseId) {
        User user = fetchUser(userEmail);
        fetchGroup(groupId);
        requireMember(groupId, user.getId());

        Expense expense = expenseRepository.findById(expenseId)
                .orElseThrow(() -> new FBException(ErrorCode.EXPENSE_NOT_FOUND));

        return mapToResponse(expense, expenseSplitRepository.findByExpenseId(expenseId));
    }

    @Override
    @Transactional
    public ExpenseResponse updateExpense(String userEmail, UUID groupId, UUID expenseId, UpdateExpenseRequest request) {
        User actor = fetchUser(userEmail);
        fetchGroup(groupId);
        requireMember(groupId, actor.getId());

        Expense expense = expenseRepository.findById(expenseId)
                .orElseThrow(() -> new FBException(ErrorCode.EXPENSE_NOT_FOUND));

        boolean isPayer = expense.getPaidBy() != null && expense.getPaidBy().getId().equals(actor.getId());
        boolean isAdmin = groupMemberRepository.findByGroupIdAndUserId(groupId, actor.getId())
                .map(m -> "ADMIN".equals(m.getRole())).orElse(false);

        if (!isPayer && !isAdmin) {
            throw new FBException(ErrorCode.UNAUTHORIZED_ACCESS);
        }

        if (request.getAmount() != null) expense.setAmount(request.getAmount());
        if (request.getDescription() != null) expense.setDescription(request.getDescription());
        if (request.getCategory() != null) expense.setCategory(request.getCategory());
        if (request.getExpenseDate() != null) expense.setExpenseDate(request.getExpenseDate());
        if (request.getNotes() != null) expense.setNotes(request.getNotes());
        if (request.getReceiptImageUrl() != null) expense.setReceiptImageUrl(request.getReceiptImageUrl());
        if (request.getPaidByUserId() != null) {
            User newPayer = userRepository.findById(request.getPaidByUserId())
                    .orElseThrow(() -> new FBException(ErrorCode.USER_NOT_FOUND));
            expense.setPaidBy(newPayer);
        }

        expense = expenseRepository.save(expense);

        List<ExpenseSplit> splits;
        if (request.getSplitType() != null || (request.getSplits() != null && !request.getSplits().isEmpty())) {
            expenseSplitRepository.deleteAll(expenseSplitRepository.findByExpenseId(expenseId));
            SplitType st = request.getSplitType() != null ? request.getSplitType() : SplitType.EQUAL;
            splits = buildSplits(expense, groupId, st, request.getSplits(), expense.getAmount());
            expenseSplitRepository.saveAll(splits);
        } else {
            splits = expenseSplitRepository.findByExpenseId(expenseId);
        }

        notifyGroupMembers(groupId, actor.getId(), "EXPENSE_UPDATED", "Chi phí đã cập nhật",
                actor.getFullName() + " vừa cập nhật chi phí: " + expense.getDescription());
        return mapToResponse(expense, splits);
    }

    @Override
    @Transactional
    public void deleteExpense(String userEmail, UUID groupId, UUID expenseId) {
        User actor = fetchUser(userEmail);
        fetchGroup(groupId);
        requireMember(groupId, actor.getId());

        Expense expense = expenseRepository.findById(expenseId)
                .orElseThrow(() -> new FBException(ErrorCode.EXPENSE_NOT_FOUND));

        boolean isPayer = expense.getPaidBy() != null && expense.getPaidBy().getId().equals(actor.getId());
        boolean isAdmin = groupMemberRepository.findByGroupIdAndUserId(groupId, actor.getId())
                .map(m -> "ADMIN".equals(m.getRole())).orElse(false);

        if (!isPayer && !isAdmin) {
            throw new FBException(ErrorCode.UNAUTHORIZED_ACCESS);
        }

        expenseSplitRepository.deleteAll(expenseSplitRepository.findByExpenseId(expenseId));
        expenseRepository.delete(expense);
        notifyGroupMembers(groupId, actor.getId(), "EXPENSE_DELETED", "Chi phí đã xóa",
                actor.getFullName() + " vừa xóa chi phí: " + expense.getDescription());
    }

    private void notifyGroupMembers(UUID groupId, UUID actorId, String type, String title, String body) {
        groupMemberRepository.findByGroupIdAndInvitationStatus(groupId, "ACCEPTED").stream()
                .map(GroupMember::getUser)
                .filter(u -> u != null && !u.getId().equals(actorId))
                .forEach(u -> notificationService.notify(u.getId(), type, title, body, "/dashboard?groupId=" + groupId));
    }

    private List<ExpenseSplit> buildSplits(Expense expense, UUID groupId, SplitType splitType,
            List<ExpenseSplitRequest> splitRequests, BigDecimal amount) {

        List<ExpenseSplit> splits = new ArrayList<>();

        if (splitType == SplitType.PERCENTAGE) {
            if (splitRequests == null || splitRequests.isEmpty()) {
                throw new FBException(ErrorCode.BAD_REQUEST);
            }
            for (ExpenseSplitRequest req : splitRequests) {
                User member = userRepository.findById(req.getUserId())
                        .orElseThrow(() -> new FBException(ErrorCode.USER_NOT_FOUND));
                BigDecimal pct = req.getPercentage() != null ? req.getPercentage() : BigDecimal.ZERO;
                BigDecimal share = amount.multiply(pct).divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);
                splits.add(ExpenseSplit.builder()
                        .expense(expense)
                        .user(member)
                        .shareAmount(share)
                        .percentage(pct)
                        .build());
            }
        } else {
            // EQUAL
            List<User> participants;
            if (splitRequests != null && !splitRequests.isEmpty()) {
                participants = splitRequests.stream()
                        .map(r -> userRepository.findById(r.getUserId())
                                .orElseThrow(() -> new FBException(ErrorCode.USER_NOT_FOUND)))
                        .collect(Collectors.toList());
            } else {
                participants = groupMemberRepository
                        .findByGroupIdAndInvitationStatus(groupId, "ACCEPTED")
                        .stream()
                        .map(GroupMember::getUser)
                        .filter(u -> u != null)
                        .collect(Collectors.toList());
            }

            if (participants.isEmpty()) {
                throw new FBException(ErrorCode.BAD_REQUEST);
            }

            BigDecimal share = amount.divide(BigDecimal.valueOf(participants.size()), 2, RoundingMode.HALF_UP);
            for (User p : participants) {
                splits.add(ExpenseSplit.builder()
                        .expense(expense)
                        .user(p)
                        .shareAmount(share)
                        .percentage(null)
                        .build());
            }
        }

        return splits;
    }

    private ExpenseResponse mapToResponse(Expense expense, List<ExpenseSplit> splits) {
        List<ExpenseSplitResponse> splitResponses = splits.stream()
                .map(s -> ExpenseSplitResponse.builder()
                        .id(s.getId())
                        .userId(s.getUser() != null ? s.getUser().getId() : null)
                        .userFullName(s.getUser() != null ? s.getUser().getFullName() : null)
                        .userEmail(s.getUser() != null ? s.getUser().getEmail() : null)
                        .shareAmount(s.getShareAmount())
                        .percentage(s.getPercentage())
                        .isSettled(s.getIsSettled())
                        .settledAt(s.getSettledAt())
                        .build())
                .collect(Collectors.toList());

        User paidBy = expense.getPaidBy();
        return ExpenseResponse.builder()
                .id(expense.getId())
                .groupId(expense.getGroup() != null ? expense.getGroup().getId() : null)
                .paidBy(paidBy != null ? paidBy.getId() : null)
                .paidByName(paidBy != null ? paidBy.getFullName() : null)
                .paidByEmail(paidBy != null ? paidBy.getEmail() : null)
                .amount(expense.getAmount())
                .description(expense.getDescription())
                .category(expense.getCategory())
                .expenseDate(expense.getExpenseDate())
                .notes(expense.getNotes())
                .receiptImageUrl(expense.getReceiptImageUrl())
                .createdAt(expense.getCreatedAt())
                .splits(splitResponses)
                .build();
    }
}
