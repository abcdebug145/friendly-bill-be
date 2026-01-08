package com.project.friendly_bill.features.group.dto;

import java.time.ZonedDateTime;
import java.util.UUID;
import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class GroupMemberResponse {
    private UUID id;
    private UUID groupId;

    // User info
    private UUID userId;
    private String userEmail;
    private String userFullName;
    private String userAvatarUrl;

    private String role;
    private ZonedDateTime joinedAt;

    // Invitation info for pending members
    private UUID invitedBy;
    private String invitationStatus;
    private String inviteEmail;
    private ZonedDateTime inviteExpiresAt;
}
