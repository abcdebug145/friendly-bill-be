package com.project.friendly_bill.features.user.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class PasswordEncryptionKeyResponse {
    /** PEM X.509 SubjectPublicKeyInfo (dùng với Web Crypto RSA-OAEP SHA-256) */
    private String publicKeyPem;
}
