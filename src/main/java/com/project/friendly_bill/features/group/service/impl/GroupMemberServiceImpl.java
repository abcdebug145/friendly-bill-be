package com.project.friendly_bill.features.group.service.impl;

import com.project.friendly_bill.features.group.dto.GroupMemberResponse;
import com.project.friendly_bill.features.group.dto.InviteCandidateResponse;
import com.project.friendly_bill.features.group.dto.InviteMemberRequest;
import com.project.friendly_bill.features.group.dto.UpdateMemberRoleRequest;
import com.project.friendly_bill.features.group.entity.Group;
import com.project.friendly_bill.features.group.entity.GroupMember;
import com.project.friendly_bill.features.group.repository.GroupMemberRepository;
import com.project.friendly_bill.features.group.repository.GroupRepository;
import com.project.friendly_bill.features.group.service.GroupMemberService;
import com.project.friendly_bill.features.notification.service.NotificationService;
import com.project.friendly_bill.features.user.entity.User;
import com.project.friendly_bill.features.user.repository.UserRepository;
import com.project.friendly_bill.shared.exception.ErrorCode;
import com.project.friendly_bill.shared.exception.FBException;
import com.project.friendly_bill.shared.service.EmailService;
import com.project.friendly_bill.shared.utils.CacheUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.ZonedDateTime;
import java.time.Duration;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class GroupMemberServiceImpl implements GroupMemberService {

    private final GroupRepository groupRepository;
    private final GroupMemberRepository groupMemberRepository;
    private final UserRepository userRepository;
    private final CacheUtils cacheUtils;
    private final EmailService emailService;
    private final NotificationService notificationService;

    private User fetchUser(String email) {
        return userRepository.findByEmail(email)
                .orElseThrow(() -> new FBException(ErrorCode.USER_NOT_FOUND));
    }

    private Group fetchGroup(UUID groupId) {
        return groupRepository.findById(groupId)
                .orElseThrow(() -> new FBException(ErrorCode.GROUP_NOT_FOUND));
    }

    private GroupMember validateAdminAccess(Group group, User user) {
        GroupMember member = groupMemberRepository.findByGroupIdAndUserId(group.getId(), user.getId())
                .orElseThrow(() -> new FBException(ErrorCode.MEMBER_NOT_FOUND));

        if (!"ADMIN".equals(member.getRole())) {
            throw new FBException(ErrorCode.UNAUTHORIZED_ACCESS);
        }
        return member;
    }

    @Override
    @Transactional
    public void inviteMember(String userEmail, UUID groupId, InviteMemberRequest request) {
        User inviter = fetchUser(userEmail);
        Group group = fetchGroup(groupId);

        validateAdminAccess(group, inviter);

        String inviteEmail = request.getEmail();
        Optional<User> inviteeOpt = userRepository.findByEmail(inviteEmail);

        if (inviteeOpt.isPresent()) {
            User invitee = inviteeOpt.get();
            Optional<GroupMember> existingMember = groupMemberRepository.findByGroupIdAndUserId(groupId,
                    invitee.getId());

            if (existingMember.isPresent()) {
                if ("ACCEPTED".equals(existingMember.get().getInvitationStatus())) {
                    throw new FBException(ErrorCode.ALREADY_A_MEMBER);
                } else if ("PENDING".equals(existingMember.get().getInvitationStatus())) {
                    throw new FBException(ErrorCode.MEMBER_REQUEST_ALREADY_EXISTS);
                }
            }
        }

        String inviteToken = UUID.randomUUID().toString();
        ZonedDateTime expiryTime = ZonedDateTime.now().plusDays(7);

        GroupMember newMember = GroupMember.builder()
                .group(group)
                .user(inviteeOpt.orElse(null))
                .inviteEmail(inviteEmail)
                .role(request.getRole() != null ? request.getRole() : "MEMBER")
                .invitedBy(inviter)
                .invitationStatus("PENDING")
                .inviteToken(inviteToken)
                .inviteExpiresAt(expiryTime)
                .build();

        groupMemberRepository.save(newMember);

        emailService.sendGroupInviteEmail(inviteEmail, inviteToken, group, inviter);
        inviteeOpt.ifPresent(invitee -> notificationService.notify(
                invitee.getId(),
                "GROUP_INVITE",
                "Lời mời tham gia nhóm",
                inviter.getFullName() + " mời bạn tham gia nhóm " + group.getName(),
                "/dashboard?groupId=" + group.getId() + "&inviteToken=" + inviteToken));
        cacheUtils.putToCache("invite_" + inviteToken, inviteEmail, Duration.ofDays(7)); // 7 days in redis just in case
        log.info("Invite Token created for email " + inviteEmail + ": " + inviteToken);
    }

    @Override
    public List<InviteCandidateResponse> searchInviteCandidates(String userEmail, UUID groupId, String keyword, int limit) {
        User user = fetchUser(userEmail);
        Group group = fetchGroup(groupId);
        validateAdminAccess(group, user);

        String normalizedKeyword = keyword == null ? "" : keyword.trim().toLowerCase();
        if (normalizedKeyword.length() < 2) {
            return List.of();
        }

        int safeLimit = Math.max(1, Math.min(20, limit));
        List<User> candidates = userRepository.searchByEmailOrUsernamePrefix(normalizedKeyword);
        return candidates.stream()
                .filter(candidate -> !candidate.getId().equals(user.getId()))
                .filter(candidate -> groupMemberRepository.findByGroupIdAndUserId(groupId, candidate.getId()).isEmpty())
                .limit(safeLimit)
                .map(candidate -> InviteCandidateResponse.builder()
                        .userId(candidate.getId())
                        .username(candidate.getUsername())
                        .email(candidate.getEmail())
                        .fullName(candidate.getFullName())
                        .build())
                .collect(Collectors.toList());
    }

    @Override
    @Transactional
    public void joinGroup(String userEmail, UUID groupId, String token) {
        User user = fetchUser(userEmail);
        Group group = fetchGroup(groupId);

        GroupMember inviteRecord = groupMemberRepository.findByInviteToken(token)
                .orElseThrow(() -> new FBException(ErrorCode.MEMBER_NOT_FOUND)); // Or INVALID_TOKEN

        if (!group.getId().equals(inviteRecord.getGroup().getId())) {
            throw new FBException(ErrorCode.BAD_REQUEST);
        }

        if (inviteRecord.getInviteExpiresAt().isBefore(ZonedDateTime.now())) {
            throw new FBException(ErrorCode.INVALID_TOKEN); // Or TOKEN_EXPIRED
        }

        if (!user.getEmail().equals(inviteRecord.getInviteEmail())) {
            throw new FBException(ErrorCode.UNAUTHORIZED_ACCESS);
        }

        inviteRecord.setInvitationStatus("ACCEPTED");
        inviteRecord.setJoinedAt(ZonedDateTime.now());
        inviteRecord.setInviteToken(null);
        inviteRecord.setInviteExpiresAt(null);
        inviteRecord.setUser(user);

        groupMemberRepository.save(inviteRecord);
        cacheUtils.removeFromCache("invite_" + token);
    }

    @Override
    public List<GroupMemberResponse> getMembers(String userEmail, UUID groupId) {
        User user = fetchUser(userEmail);
        Group group = fetchGroup(groupId);

        // Must be a member to see members
        groupMemberRepository.findByGroupIdAndUserId(group.getId(), user.getId())
                .orElseThrow(() -> new FBException(ErrorCode.MEMBER_NOT_FOUND)); // or UNAUTHORIZED_ACCESS

        List<GroupMember> members = groupMemberRepository.findByGroupId(groupId);

        return members.stream()
                .map(this::mapToResponse)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional
    public void updateMemberRole(String userEmail, UUID groupId, UUID targetUserId, UpdateMemberRoleRequest request) {
        User user = fetchUser(userEmail);
        Group group = fetchGroup(groupId);

        validateAdminAccess(group, user);

        GroupMember targetMember = groupMemberRepository.findByGroupIdAndUserId(groupId, targetUserId)
                .orElseThrow(() -> new FBException(ErrorCode.MEMBER_NOT_FOUND));

        targetMember.setRole(request.getRole());
        groupMemberRepository.save(targetMember);
        if (targetMember.getUser() != null) {
            notificationService.notify(
                    targetMember.getUser().getId(),
                    "GROUP_ROLE_CHANGED",
                    "Vai trò nhóm đã thay đổi",
                    "Vai trò của bạn trong nhóm " + group.getName() + " đã đổi thành " + request.getRole(),
                    "/dashboard?groupId=" + groupId);
        }
    }

    @Override
    @Transactional
    public void removeMember(String userEmail, UUID groupId, UUID targetUserId) {
        User requester = fetchUser(userEmail);
        fetchGroup(groupId);

        GroupMember requesterMember = groupMemberRepository.findByGroupIdAndUserId(groupId, requester.getId())
                .orElseThrow(() -> new FBException(ErrorCode.MEMBER_NOT_FOUND));

        GroupMember targetMember = groupMemberRepository.findByGroupIdAndUserId(groupId, targetUserId)
                .orElseThrow(() -> new FBException(ErrorCode.MEMBER_NOT_FOUND));

        // Can remove themselves, or ADMIN can remove anyone
        if (!requester.getId().equals(targetUserId) && !"ADMIN".equals(requesterMember.getRole())) {
            throw new FBException(ErrorCode.UNAUTHORIZED_ACCESS);
        }

        groupMemberRepository.delete(targetMember);
    }

    @Override
    @Transactional
    public void resendInvite(String userEmail, UUID groupId, UUID targetUserId) {
        User admin = fetchUser(userEmail);
        Group group = fetchGroup(groupId);
        validateAdminAccess(group, admin);

        GroupMember inviteRecord = groupMemberRepository.findById(targetUserId)
                .filter(member -> member.getGroup().getId().equals(groupId))
                .or(() -> groupMemberRepository.findByGroupIdAndUserId(groupId, targetUserId))
                .orElseThrow(() -> new FBException(ErrorCode.MEMBER_NOT_FOUND));

        if (!"PENDING".equals(inviteRecord.getInvitationStatus())) {
            throw new FBException(ErrorCode.BAD_REQUEST);
        }
        if (inviteRecord.getInviteEmail() == null || inviteRecord.getInviteEmail().isBlank()) {
            throw new FBException(ErrorCode.BAD_REQUEST);
        }

        String oldToken = inviteRecord.getInviteToken();
        String inviteToken = UUID.randomUUID().toString();
        ZonedDateTime expiryTime = ZonedDateTime.now().plusDays(7);
        inviteRecord.setInviteToken(inviteToken);
        inviteRecord.setInviteExpiresAt(expiryTime);
        groupMemberRepository.save(inviteRecord);

        if (oldToken != null && !oldToken.isBlank()) {
            cacheUtils.removeFromCache("invite_" + oldToken);
        }
        cacheUtils.putToCache("invite_" + inviteToken, inviteRecord.getInviteEmail(), Duration.ofDays(7));
        emailService.sendGroupInviteEmail(inviteRecord.getInviteEmail(), inviteToken, group, admin);
        if (inviteRecord.getUser() != null) {
            notificationService.notify(
                    inviteRecord.getUser().getId(),
                    "GROUP_INVITE_RESENT",
                    "Lời mời đã được gửi lại",
                    admin.getFullName() + " đã gửi lại lời mời tham gia nhóm " + group.getName(),
                    "/dashboard?groupId=" + groupId + "&inviteToken=" + inviteToken);
        }
    }

    private GroupMemberResponse mapToResponse(GroupMember member) {
        User user = member.getUser();
        return GroupMemberResponse.builder()
                .id(member.getId())
                .groupId(member.getGroup().getId())
                .userId(user != null ? user.getId() : null)
                .userEmail(user != null ? user.getEmail() : member.getInviteEmail())
                .userFullName(user != null ? user.getFullName() : null)
                .userAvatarUrl(user != null ? user.getAvatarUrl() : null)
                .role(member.getRole())
                .joinedAt(member.getJoinedAt())
                .invitedBy(member.getInvitedBy() != null ? member.getInvitedBy().getId() : null)
                .invitationStatus(member.getInvitationStatus())
                .inviteEmail(member.getInviteEmail())
                .inviteExpiresAt(member.getInviteExpiresAt())
                .build();
    }
}
