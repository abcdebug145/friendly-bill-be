package com.project.friendly_bill.features.user.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class LoginRequest {

    @NotBlank(message = "Email is required")
    @Email(message = "Email is invalid")
    private String email;

    /** RSA-OAEP (SHA-256) ciphertext, Base64 */
    @NotBlank(message = "Password is required")
    @Size(max = 2048, message = "Password payload is invalid")
    private String password;
}
