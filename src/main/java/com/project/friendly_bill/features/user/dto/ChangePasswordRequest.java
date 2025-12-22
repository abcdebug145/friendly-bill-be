package com.project.friendly_bill.features.user.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class ChangePasswordRequest {
    /** RSA-OAEP (SHA-256) ciphertext, Base64 */
    @NotBlank(message = "Old password is required")
    @Size(max = 2048, message = "Old password payload is invalid")
    private String oldPassword;

    @NotBlank(message = "New password is required")
    @Size(max = 2048, message = "New password payload is invalid")
    private String newPassword;
}
