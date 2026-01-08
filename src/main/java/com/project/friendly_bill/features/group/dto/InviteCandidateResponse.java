package com.project.friendly_bill.features.group.dto;

import lombok.Builder;
import lombok.Data;

import java.util.UUID;

@Data
@Builder
public class InviteCandidateResponse {
    private UUID userId;
    private String username;
    private String email;
    private String fullName;
}
