package com.project.friendly_bill.features.group.repository;

import com.project.friendly_bill.features.group.entity.GroupMember;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface GroupMemberRepository extends JpaRepository<GroupMember, UUID> {
    List<GroupMember> findByGroupId(UUID groupId);

    List<GroupMember> findByUserId(UUID userId);

    Optional<GroupMember> findByGroupIdAndUserId(UUID groupId, UUID userId);

    Optional<GroupMember> findByInviteToken(String inviteToken);

    long countByGroupId(UUID groupId);

    List<GroupMember> findByGroupIdAndInvitationStatus(UUID groupId, String invitationStatus);
}
