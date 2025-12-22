package com.project.friendly_bill.features.user.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class OAuth2LoginRequest {
    @NotBlank(message = "Token is required")
    private String token;
}
