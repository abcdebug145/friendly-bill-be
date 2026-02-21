package com.project.friendly_bill.features.settlement.service.impl;

import com.project.friendly_bill.features.group.entity.Group;
import com.project.friendly_bill.features.group.entity.GroupMember;
import com.project.friendly_bill.features.group.repository.GroupMemberRepository;
import com.project.friendly_bill.features.group.repository.GroupRepository;
import com.project.friendly_bill.features.notification.service.NotificationService;
import com.project.friendly_bill.features.settlement.dto.CreateSettlementRequest;
import com.project.friendly_bill.features.settlement.dto.SettlementResponse;
import com.project.friendly_bill.features.settlement.entity.Settlement;
import com.project.friendly_bill.features.settlement.repository.SettlementRepository;
import com.project.friendly_bill.features.settlement.service.SettlementService;
import com.project.friendly_bill.features.user.entity.User;
import com.project.friendly_bill.features.user.repository.UserRepository;
import com.project.friendly_bill.shared.exception.ErrorCode;
import com.project.friendly_bill.shared.exception.FBException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.ZonedDateTime;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class SettlementServiceImpl implements SettlementService {

    private static final String STATUS_PENDING = "PENDING";
    private static final String STATUS_COMPLETED = "COMPLETED";
    private static final String STATUS_CANCELLED = "CANCELLED";

    private final SettlementRepository settlementRepository;
    private final GroupRepository groupRepository;
    private final GroupMemberRepository groupMemberRepository;
    private final UserRepository userRepository;
    private final NotificationService notificationService;

    @Override
    @Transactional
    public SettlementResponse create(String userEmail, UUID groupId, CreateSettlementRequest request) {
        User actor = fetchUser(userEmail);
        Group group = fetchGroup(groupId);
        requireAcceptedMember(groupId, actor.getId());

        User from = userRepository.findById(request.getFromUserId())
                .orElseThrow(() -> new FBException(ErrorCode.USER_NOT_FOUND));
        User to = userRepository.findById(request.getToUserId())
                .orElseThrow(() -> new FBException(ErrorCode.USER_NOT_FOUND));
        if (from.getId().equals(to.getId())) {
            throw new FBException(ErrorCode.BAD_REQUEST);
        }
        requireAcceptedMember(groupId, from.getId());
        requireAcceptedMember(groupId, to.getId());

        Settlement settlement = Settlement.builder()
                .group(group)
                .fromUser(from)
                .toUser(to)
                .amount(request.getAmount())
                .paymentMethod(request.getPaymentMethod())
                .notes(request.getNote())
                .settlementDate(ZonedDateTime.now())
                .status(STATUS_COMPLETED)
                .build();

        Settlement saved = settlementRepository.save(settlement);
        notifyParticipants(saved, "SETTLEMENT_CREATED", "Đã ghi nhận thanh toán",
                from.getFullName() + " đã trả " + saved.getAmount() + " cho " + to.getFullName());
        return toResponse(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public List<SettlementResponse> list(String userEmail, UUID groupId) {
        User actor = fetchUser(userEmail);
        fetchGroup(groupId);
        requireAcceptedMember(groupId, actor.getId());
        return settlementRepository.findByGroupIdOrderByCreatedAtDesc(groupId)
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @Override
    @Transactional
    public SettlementResponse markCompleted(String userEmail, UUID groupId, UUID settlementId) {
        User actor = fetchUser(userEmail);
        requireAcceptedMember(groupId, actor.getId());
        Settlement settlement = fetchSettlement(groupId, settlementId);
        requireSettlementParticipantOrAdmin(groupId, actor, settlement);

        settlement.setStatus(STATUS_COMPLETED);
        settlement.setSettlementDate(ZonedDateTime.now());
        Settlement saved = settlementRepository.save(settlement);
        notifyParticipants(saved, "SETTLEMENT_COMPLETED", "Thanh toán đã hoàn tất",
                "Một thanh toán trong nhóm đã được đánh dấu hoàn tất.");
        return toResponse(saved);
    }

    @Override
    @Transactional
    public SettlementResponse cancel(String userEmail, UUID groupId, UUID settlementId) {
        User actor = fetchUser(userEmail);
        requireAcceptedMember(groupId, actor.getId());
        Settlement settlement = fetchSettlement(groupId, settlementId);
        requireSettlementParticipantOrAdmin(groupId, actor, settlement);

        settlement.setStatus(STATUS_CANCELLED);
        return toResponse(settlementRepository.save(settlement));
    }

    private User fetchUser(String email) {
        return userRepository.findByEmail(email)
                .orElseThrow(() -> new FBException(ErrorCode.USER_NOT_FOUND));
    }

    private Group fetchGroup(UUID groupId) {
        return groupRepository.findById(groupId)
                .orElseThrow(() -> new FBException(ErrorCode.GROUP_NOT_FOUND));
    }

    private GroupMember requireAcceptedMember(UUID groupId, UUID userId) {
        GroupMember member = groupMemberRepository.findByGroupIdAndUserId(groupId, userId)
                .orElseThrow(() -> new FBException(ErrorCode.UNAUTHORIZED_ACCESS));
        if (!"ACCEPTED".equals(member.getInvitationStatus())) {
            throw new FBException(ErrorCode.UNAUTHORIZED_ACCESS);
        }
        return member;
    }

    private Settlement fetchSettlement(UUID groupId, UUID settlementId) {
        Settlement settlement = settlementRepository.findById(settlementId)
                .orElseThrow(() -> new FBException(ErrorCode.SETTLEMENT_NOT_FOUND));
        if (settlement.getGroup() == null || !settlement.getGroup().getId().equals(groupId)) {
            throw new FBException(ErrorCode.SETTLEMENT_NOT_FOUND);
        }
        return settlement;
    }

    private void requireSettlementParticipantOrAdmin(UUID groupId, User actor, Settlement settlement) {
        GroupMember member = requireAcceptedMember(groupId, actor.getId());
        boolean isAdmin = "ADMIN".equals(member.getRole());
        boolean isParticipant = (settlement.getFromUser() != null && settlement.getFromUser().getId().equals(actor.getId()))
                || (settlement.getToUser() != null && settlement.getToUser().getId().equals(actor.getId()));
        if (!isAdmin && !isParticipant) {
            throw new FBException(ErrorCode.UNAUTHORIZED_ACCESS);
        }
    }

    private void notifyParticipants(Settlement settlement, String type, String title, String body) {
        String link = "/dashboard?groupId=" + settlement.getGroup().getId();
        if (settlement.getFromUser() != null) {
            notificationService.notify(settlement.getFromUser().getId(), type, title, body, link);
        }
        if (settlement.getToUser() != null && !settlement.getToUser().getId().equals(settlement.getFromUser().getId())) {
            notificationService.notify(settlement.getToUser().getId(), type, title, body, link);
        }
    }

    private SettlementResponse toResponse(Settlement settlement) {
        User from = settlement.getFromUser();
        User to = settlement.getToUser();
        return SettlementResponse.builder()
                .id(settlement.getId())
                .groupId(settlement.getGroup() != null ? settlement.getGroup().getId() : null)
                .fromUserId(from != null ? from.getId() : null)
                .fromUserName(from != null ? from.getFullName() : null)
                .fromUserEmail(from != null ? from.getEmail() : null)
                .toUserId(to != null ? to.getId() : null)
                .toUserName(to != null ? to.getFullName() : null)
                .toUserEmail(to != null ? to.getEmail() : null)
                .amount(settlement.getAmount())
                .settlementDate(settlement.getSettlementDate())
                .paymentMethod(settlement.getPaymentMethod())
                .notes(settlement.getNotes())
                .status(settlement.getStatus())
                .createdAt(settlement.getCreatedAt())
                .build();
    }
}
