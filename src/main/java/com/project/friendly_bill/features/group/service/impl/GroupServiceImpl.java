package com.project.friendly_bill.features.group.service.impl;

import com.project.friendly_bill.features.expense.entity.Expense;
import com.project.friendly_bill.features.expense.entity.ExpenseSplit;
import com.project.friendly_bill.features.expense.repository.ExpenseRepository;
import com.project.friendly_bill.features.expense.repository.ExpenseSplitRepository;
import com.project.friendly_bill.features.group.dto.BalanceResponse;
import com.project.friendly_bill.features.group.dto.CreateGroupRequest;
import com.project.friendly_bill.features.group.dto.DebtEdgeResponse;
import com.project.friendly_bill.features.group.dto.GroupBalancesResponse;
import com.project.friendly_bill.features.group.dto.GroupResponse;
import com.project.friendly_bill.features.group.dto.GroupSummaryResponse;
import com.project.friendly_bill.features.group.dto.UpdateGroupRequest;
import com.project.friendly_bill.features.group.entity.Group;
import com.project.friendly_bill.features.group.entity.GroupMember;
import com.project.friendly_bill.features.group.repository.GroupMemberRepository;
import com.project.friendly_bill.features.group.repository.GroupRepository;
import com.project.friendly_bill.features.group.service.GroupService;
import com.project.friendly_bill.features.settlement.entity.Settlement;
import com.project.friendly_bill.features.settlement.repository.SettlementRepository;
import com.project.friendly_bill.features.user.entity.User;
import com.project.friendly_bill.features.user.repository.UserRepository;
import com.project.friendly_bill.shared.exception.ErrorCode;
import com.project.friendly_bill.shared.exception.FBException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.ZonedDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class GroupServiceImpl implements GroupService {

    private final GroupRepository groupRepository;
    private final GroupMemberRepository groupMemberRepository;
    private final UserRepository userRepository;
    private final ExpenseRepository expenseRepository;
    private final ExpenseSplitRepository expenseSplitRepository;
    private final SettlementRepository settlementRepository;

    private User fetchUser(String email) {
        return userRepository.findByEmail(email)
                .orElseThrow(() -> new FBException(ErrorCode.USER_NOT_FOUND));
    }

    private GroupMember validateGroupAccess(Group group, User user) {
        return groupMemberRepository.findByGroupIdAndUserId(group.getId(), user.getId())
                .orElseThrow(() -> new FBException(ErrorCode.MEMBER_NOT_FOUND)); // or UNAUTHORIZED_ACCESS
    }

    @Override
    @Transactional
    public GroupResponse createGroup(String userEmail, CreateGroupRequest request) {
        User creator = fetchUser(userEmail);

        Group group = Group.builder()
                .name(request.getName())
                .description(request.getDescription())
                .avatarUrl(request.getAvatarUrl())
                .createdBy(creator)
                .build();

        group = groupRepository.save(group);

        GroupMember adminMember = GroupMember.builder()
                .group(group)
                .user(creator)
                .role("ADMIN")
                .invitationStatus("ACCEPTED")
                .joinedAt(ZonedDateTime.now())
                .build();

        groupMemberRepository.save(adminMember);

        return mapToResponse(group);
    }

    @Override
    public List<GroupResponse> getGroups(String userEmail) {
        User user = fetchUser(userEmail);
        List<GroupMember> memberships = groupMemberRepository.findByUserId(user.getId());

        return memberships.stream()
                .filter(m -> "ACCEPTED".equals(m.getInvitationStatus()))
                .map(GroupMember::getGroup)
                .filter(Group::getIsActive)
                .map(this::mapToResponse)
                .collect(Collectors.toList());
    }

    @Override
    public GroupResponse getGroup(String userEmail, UUID groupId) {
        User user = fetchUser(userEmail);
        Group group = groupRepository.findById(groupId)
                .orElseThrow(() -> new FBException(ErrorCode.GROUP_NOT_FOUND));

        if (!group.getIsActive()) {
            throw new FBException(ErrorCode.GROUP_NOT_FOUND);
        }

        validateGroupAccess(group, user);

        return mapToResponse(group);
    }

    @Override
    @Transactional
    public GroupResponse updateGroup(String userEmail, UUID groupId, UpdateGroupRequest request) {
        User user = fetchUser(userEmail);
        Group group = groupRepository.findById(groupId)
                .orElseThrow(() -> new FBException(ErrorCode.GROUP_NOT_FOUND));

        GroupMember member = validateGroupAccess(group, user);

        if (!"ADMIN".equals(member.getRole())) {
            throw new FBException(ErrorCode.UNAUTHORIZED_ACCESS);
        }

        if (request.getName() != null) {
            group.setName(request.getName());
        }
        if (request.getDescription() != null) {
            group.setDescription(request.getDescription());
        }
        if (request.getAvatarUrl() != null) {
            group.setAvatarUrl(request.getAvatarUrl());
        }

        group = groupRepository.save(group);
        return mapToResponse(group);
    }

    @Override
    @Transactional
    public void deleteGroup(String userEmail, UUID groupId) {
        User user = fetchUser(userEmail);
        Group group = groupRepository.findById(groupId)
                .orElseThrow(() -> new FBException(ErrorCode.GROUP_NOT_FOUND));

        GroupMember member = validateGroupAccess(group, user);

        if (!"ADMIN".equals(member.getRole())) {
            throw new FBException(ErrorCode.UNAUTHORIZED_ACCESS);
        }

        // Soft delete
        group.setIsActive(false);
        groupRepository.save(group);
    }

    @Override
    @Transactional(readOnly = true)
    public GroupSummaryResponse getGroupSummary(String userEmail, UUID groupId) {
        User user = fetchUser(userEmail);
        Group group = groupRepository.findById(groupId)
                .orElseThrow(() -> new FBException(ErrorCode.GROUP_NOT_FOUND));
        validateGroupAccess(group, user);

        List<Expense> expenses = expenseRepository.findByGroup_IdOrderByExpenseDateDesc(groupId);
        List<Settlement> completedSettlements = settlementRepository.findByGroupIdAndStatus(groupId, "COMPLETED");

        BigDecimal totalSpent = BigDecimal.ZERO;
        BigDecimal totalSettled = BigDecimal.ZERO;
        Map<String, BigDecimal> totalsByCategory = new LinkedHashMap<>();
        Map<UUID, BigDecimal> paidByTotals = new HashMap<>();
        Map<UUID, User> paidByUsers = new HashMap<>();

        for (Expense expense : expenses) {
            BigDecimal amount = valueOrZero(expense.getAmount());
            totalSpent = totalSpent.add(amount);
            String category = expense.getCategory() == null || expense.getCategory().isBlank()
                    ? "OTHER"
                    : expense.getCategory();
            totalsByCategory.merge(category, amount, BigDecimal::add);
            User payer = expense.getPaidBy();
            if (payer != null) {
                paidByTotals.merge(payer.getId(), amount, BigDecimal::add);
                paidByUsers.put(payer.getId(), payer);
            }
        }

        for (Settlement settlement : completedSettlements) {
            totalSettled = totalSettled.add(valueOrZero(settlement.getAmount()));
        }

        UUID topSpenderId = null;
        BigDecimal topSpenderAmount = BigDecimal.ZERO;
        for (Map.Entry<UUID, BigDecimal> entry : paidByTotals.entrySet()) {
            if (entry.getValue().compareTo(topSpenderAmount) > 0) {
                topSpenderId = entry.getKey();
                topSpenderAmount = entry.getValue();
            }
        }
        User topSpender = topSpenderId == null ? null : paidByUsers.get(topSpenderId);

        return GroupSummaryResponse.builder()
                .groupId(groupId)
                .totalSpent(totalSpent)
                .totalSettled(totalSettled)
                .expenseCount(expenses.size())
                .settlementCount(completedSettlements.size())
                .totalsByCategory(totalsByCategory)
                .topSpenderId(topSpenderId)
                .topSpenderName(topSpender != null ? topSpender.getFullName() : null)
                .topSpenderEmail(topSpender != null ? topSpender.getEmail() : null)
                .topSpenderAmount(topSpenderAmount)
                .build();
    }

    @Override
    @Transactional(readOnly = true)
    public GroupBalancesResponse getGroupBalances(String userEmail, UUID groupId) {
        User user = fetchUser(userEmail);
        Group group = groupRepository.findById(groupId)
                .orElseThrow(() -> new FBException(ErrorCode.GROUP_NOT_FOUND));
        validateGroupAccess(group, user);

        List<GroupMember> members = groupMemberRepository.findByGroupIdAndInvitationStatus(groupId, "ACCEPTED");
        Map<UUID, User> users = new LinkedHashMap<>();
        Map<UUID, BigDecimal> netByUser = new LinkedHashMap<>();
        for (GroupMember member : members) {
            if (member.getUser() != null) {
                users.put(member.getUser().getId(), member.getUser());
                netByUser.put(member.getUser().getId(), BigDecimal.ZERO);
            }
        }

        List<Expense> expenses = expenseRepository.findByGroup_IdOrderByExpenseDateDesc(groupId);
        for (Expense expense : expenses) {
            User payer = expense.getPaidBy();
            if (payer != null && netByUser.containsKey(payer.getId())) {
                netByUser.merge(payer.getId(), valueOrZero(expense.getAmount()), BigDecimal::add);
            }
            for (ExpenseSplit split : expenseSplitRepository.findByExpenseId(expense.getId())) {
                User splitUser = split.getUser();
                if (splitUser != null && netByUser.containsKey(splitUser.getId())) {
                    netByUser.merge(splitUser.getId(), valueOrZero(split.getShareAmount()).negate(), BigDecimal::add);
                }
            }
        }

        for (Settlement settlement : settlementRepository.findByGroupIdAndStatus(groupId, "COMPLETED")) {
            User from = settlement.getFromUser();
            User to = settlement.getToUser();
            BigDecimal amount = valueOrZero(settlement.getAmount());
            if (from != null && netByUser.containsKey(from.getId())) {
                netByUser.merge(from.getId(), amount, BigDecimal::add);
            }
            if (to != null && netByUser.containsKey(to.getId())) {
                netByUser.merge(to.getId(), amount.negate(), BigDecimal::add);
            }
        }

        List<BalanceResponse> balances = netByUser.entrySet().stream()
                .map(entry -> {
                    User u = users.get(entry.getKey());
                    return BalanceResponse.builder()
                            .userId(entry.getKey())
                            .userName(u != null ? u.getFullName() : null)
                            .userEmail(u != null ? u.getEmail() : null)
                            .netAmount(entry.getValue())
                            .build();
                })
                .toList();

        return GroupBalancesResponse.builder()
                .balances(balances)
                .debts(buildDebtEdges(netByUser, users))
                .build();
    }

    private List<DebtEdgeResponse> buildDebtEdges(Map<UUID, BigDecimal> netByUser, Map<UUID, User> users) {
        List<Map.Entry<UUID, BigDecimal>> debtors = netByUser.entrySet().stream()
                .filter(e -> e.getValue().compareTo(BigDecimal.ZERO) < 0)
                .map(e -> Map.entry(e.getKey(), e.getValue().abs()))
                .sorted(Map.Entry.<UUID, BigDecimal>comparingByValue(Comparator.reverseOrder()))
                .collect(Collectors.toCollection(ArrayList::new));
        List<Map.Entry<UUID, BigDecimal>> creditors = netByUser.entrySet().stream()
                .filter(e -> e.getValue().compareTo(BigDecimal.ZERO) > 0)
                .sorted(Map.Entry.<UUID, BigDecimal>comparingByValue(Comparator.reverseOrder()))
                .collect(Collectors.toCollection(ArrayList::new));

        List<DebtEdgeResponse> debts = new ArrayList<>();
        int d = 0;
        int c = 0;
        while (d < debtors.size() && c < creditors.size()) {
            UUID debtorId = debtors.get(d).getKey();
            UUID creditorId = creditors.get(c).getKey();
            BigDecimal debtorAmount = debtors.get(d).getValue();
            BigDecimal creditorAmount = creditors.get(c).getValue();
            BigDecimal amount = debtorAmount.min(creditorAmount);
            if (amount.compareTo(BigDecimal.ZERO) > 0) {
                User debtor = users.get(debtorId);
                User creditor = users.get(creditorId);
                debts.add(DebtEdgeResponse.builder()
                        .fromUserId(debtorId)
                        .fromUserName(debtor != null ? debtor.getFullName() : null)
                        .fromUserEmail(debtor != null ? debtor.getEmail() : null)
                        .toUserId(creditorId)
                        .toUserName(creditor != null ? creditor.getFullName() : null)
                        .toUserEmail(creditor != null ? creditor.getEmail() : null)
                        .amount(amount)
                        .build());
            }
            debtorAmount = debtorAmount.subtract(amount);
            creditorAmount = creditorAmount.subtract(amount);
            debtors.set(d, Map.entry(debtorId, debtorAmount));
            creditors.set(c, Map.entry(creditorId, creditorAmount));
            if (debtorAmount.compareTo(BigDecimal.ZERO) <= 0) d++;
            if (creditorAmount.compareTo(BigDecimal.ZERO) <= 0) c++;
        }
        return debts;
    }

    private static BigDecimal valueOrZero(BigDecimal value) {
        return value == null ? BigDecimal.ZERO : value;
    }

    private GroupResponse mapToResponse(Group group) {
        return GroupResponse.builder()
                .id(group.getId())
                .name(group.getName())
                .description(group.getDescription())
                .avatarUrl(group.getAvatarUrl())
                .createdBy(group.getCreatedBy() != null ? group.getCreatedBy().getId() : null)
                .isActive(group.getIsActive())
                .createdAt(group.getCreatedAt())
                .memberCount(groupMemberRepository.countByGroupId(group.getId()))
                .build();
    }
}
