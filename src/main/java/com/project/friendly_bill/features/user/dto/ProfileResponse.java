package com.project.friendly_bill.features.user.dto;

import java.util.UUID;
import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class ProfileResponse {
    private UUID id;
    private String email;
    private String fullName;
    private String avatarUrl;
    private String phoneNumber;
    private Boolean emailVerified;
    private String oauth2Provider;
}
