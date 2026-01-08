package com.project.friendly_bill.features.group.service;

import com.project.friendly_bill.features.group.dto.GroupMemberResponse;
import com.project.friendly_bill.features.group.dto.InviteMemberRequest;
import com.project.friendly_bill.features.group.dto.InviteCandidateResponse;
import com.project.friendly_bill.features.group.dto.UpdateMemberRoleRequest;

import java.util.List;
import java.util.UUID;

public interface GroupMemberService {
    void inviteMember(String userEmail, UUID groupId, InviteMemberRequest request);

    void joinGroup(String userEmail, UUID groupId, String token);

    List<GroupMemberResponse> getMembers(String userEmail, UUID groupId);

    void updateMemberRole(String userEmail, UUID groupId, UUID targetUserId, UpdateMemberRoleRequest request);

    void removeMember(String userEmail, UUID groupId, UUID targetUserId);

    void resendInvite(String userEmail, UUID groupId, UUID targetUserId);

    List<InviteCandidateResponse> searchInviteCandidates(String userEmail, UUID groupId, String keyword, int limit);
}
