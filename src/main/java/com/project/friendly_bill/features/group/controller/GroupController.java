package com.project.friendly_bill.features.group.controller;

import com.project.friendly_bill.features.group.dto.*;
import com.project.friendly_bill.features.group.service.GroupMemberService;
import com.project.friendly_bill.features.group.service.GroupService;
import com.project.friendly_bill.shared.common.api.ApiResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/groups")
@RequiredArgsConstructor
public class GroupController {

    private final GroupService groupService;
    private final GroupMemberService groupMemberService;

    // --- Group APIs ---

    @PostMapping
    public ApiResponse<GroupResponse> createGroup(
            Authentication authentication,
            @RequestBody @Valid CreateGroupRequest request) {
        String email = authentication.getName();
        return ApiResponse.<GroupResponse>builder()
                .data(groupService.createGroup(email, request))
                .message("Group created successfully")
                .build();
    }

    @GetMapping
    public ApiResponse<List<GroupResponse>> getGroups(Authentication authentication) {
        String email = authentication.getName();
        return ApiResponse.<List<GroupResponse>>builder()
                .data(groupService.getGroups(email))
                .message("Groups fetched successfully")
                .build();
    }

    @GetMapping("/{groupId}")
    public ApiResponse<GroupResponse> getGroup(
            Authentication authentication,
            @PathVariable UUID groupId) {
        String email = authentication.getName();
        return ApiResponse.<GroupResponse>builder()
                .data(groupService.getGroup(email, groupId))
                .message("Group detailed fetched successfully")
                .build();
    }

    @PutMapping("/{groupId}")
    public ApiResponse<GroupResponse> updateGroup(
            Authentication authentication,
            @PathVariable UUID groupId,
            @RequestBody @Valid UpdateGroupRequest request) {
        String email = authentication.getName();
        return ApiResponse.<GroupResponse>builder()
                .data(groupService.updateGroup(email, groupId, request))
                .message("Group updated successfully")
                .build();
    }

    @DeleteMapping("/{groupId}")
    public ApiResponse<Void> deleteGroup(
            Authentication authentication,
            @PathVariable UUID groupId) {
        String email = authentication.getName();
        groupService.deleteGroup(email, groupId);
        return ApiResponse.<Void>builder()
                .message("Group deleted successfully")
                .build();
    }

    // --- Group Member APIs ---

    @PostMapping("/{groupId}/members/invite")
    public ApiResponse<Void> inviteMember(
            Authentication authentication,
            @PathVariable UUID groupId,
            @RequestBody @Valid InviteMemberRequest request) {
        String email = authentication.getName();
        groupMemberService.inviteMember(email, groupId, request);
        return ApiResponse.<Void>builder()
                .message("Member invited successfully")
                .build();
    }

    @GetMapping("/{groupId}/members/invite-candidates")
    public ApiResponse<List<InviteCandidateResponse>> searchInviteCandidates(
            Authentication authentication,
            @PathVariable UUID groupId,
            @RequestParam String keyword,
            @RequestParam(defaultValue = "8") int limit) {
        String email = authentication.getName();
        return ApiResponse.<List<InviteCandidateResponse>>builder()
                .data(groupMemberService.searchInviteCandidates(email, groupId, keyword, limit))
                .message("Invite candidates fetched successfully")
                .build();
    }

    @PostMapping("/{groupId}/members/join")
    public ApiResponse<Void> joinGroup(
            Authentication authentication,
            @PathVariable UUID groupId,
            @RequestParam String token) {
        String email = authentication.getName();
        groupMemberService.joinGroup(email, groupId, token);
        return ApiResponse.<Void>builder()
                .message("Joined group successfully")
                .build();
    }

    @GetMapping("/{groupId}/members")
    public ApiResponse<List<GroupMemberResponse>> getGroupMembers(
            Authentication authentication,
            @PathVariable UUID groupId) {
        String email = authentication.getName();
        return ApiResponse.<List<GroupMemberResponse>>builder()
                .data(groupMemberService.getMembers(email, groupId))
                .message("Group members fetched successfully")
                .build();
    }

    @PutMapping("/{groupId}/members/{userId}/role")
    public ApiResponse<Void> updateMemberRole(
            Authentication authentication,
            @PathVariable UUID groupId,
            @PathVariable UUID userId,
            @RequestBody @Valid UpdateMemberRoleRequest request) {
        String email = authentication.getName();
        groupMemberService.updateMemberRole(email, groupId, userId, request);
        return ApiResponse.<Void>builder()
                .message("Member role updated successfully")
                .build();
    }

    @DeleteMapping("/{groupId}/members/{userId}")
    public ApiResponse<Void> removeMember(
            Authentication authentication,
            @PathVariable UUID groupId,
            @PathVariable UUID userId) {
        String email = authentication.getName();
        groupMemberService.removeMember(email, groupId, userId);
        return ApiResponse.<Void>builder()
                .message("Member removed successfully")
                .build();
    }

    @PostMapping("/{groupId}/members/{userId}/resend-invite")
    public ApiResponse<Void> resendInvite(
            Authentication authentication,
            @PathVariable UUID groupId,
            @PathVariable UUID userId) {
        String email = authentication.getName();
        groupMemberService.resendInvite(email, groupId, userId);
        return ApiResponse.<Void>builder()
                .message("Invite resent successfully")
                .build();
    }

    // --- Dashboard / Future Integrations ---
    @GetMapping("/{groupId}/summary")
    public ApiResponse<GroupSummaryResponse> getGroupSummary(
            Authentication authentication,
            @PathVariable UUID groupId) {
        String email = authentication.getName();
        return ApiResponse.<GroupSummaryResponse>builder()
                .data(groupService.getGroupSummary(email, groupId))
                .message("Summary fetched successfully")
                .build();
    }

    @GetMapping("/{groupId}/balances")
    public ApiResponse<GroupBalancesResponse> getGroupBalances(
            Authentication authentication,
            @PathVariable UUID groupId) {
        String email = authentication.getName();
        return ApiResponse.<GroupBalancesResponse>builder()
                .data(groupService.getGroupBalances(email, groupId))
                .message("Balances fetched successfully")
                .build();
    }
}
