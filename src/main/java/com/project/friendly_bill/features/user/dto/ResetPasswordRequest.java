package com.project.friendly_bill.features.user.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class ResetPasswordRequest {
    @NotBlank(message = "Token is required")
    private String token;

    /** RSA-OAEP (SHA-256) ciphertext, Base64 */
    @NotBlank(message = "New password is required")
    @Size(max = 2048, message = "New password payload is invalid")
    private String newPassword;
}
