package com.project.friendly_bill.features.user.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class RegisterRequest {

    @NotBlank(message = "Email is required")
    @Email(message = "Email is invalid")
    private String email;

    @NotBlank(message = "Username is required")
    @Size(min = 3, max = 100, message = "Username must be between 3 and 100 characters")
    private String username;

    /** RSA-OAEP (SHA-256) ciphertext, Base64; độ dài thật kiểm tra sau giải mã */
    @NotBlank(message = "Password is required")
    @Size(max = 2048, message = "Password payload is invalid")
    private String password;

    @NotBlank(message = "Full name is required")
    private String fullName;
}
