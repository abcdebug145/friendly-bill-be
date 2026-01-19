package com.project.friendly_bill.shared.security;

import com.project.friendly_bill.shared.exception.ErrorCode;
import com.project.friendly_bill.shared.exception.FBException;

import jakarta.annotation.PostConstruct;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.io.Resource;
import org.springframework.core.io.ResourceLoader;
import org.springframework.stereotype.Service;

import javax.crypto.Cipher;
import javax.crypto.spec.OAEPParameterSpec;
import javax.crypto.spec.PSource;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.KeyFactory;
import java.security.PrivateKey;
import java.security.spec.MGF1ParameterSpec;
import java.security.spec.PKCS8EncodedKeySpec;
import java.util.Base64;

/**
 * FE mã hóa mật khẩu bằng RSA-OAEP (SHA-256), BE giải mã bằng private key rồi mới BCrypt.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class RsaPasswordEncryptionService {

    private static final String CIPHER = "RSA/ECB/OAEPPadding";

    /**
     * Web Crypto API dùng SHA-256 cho cả OAEP hash lẫn MGF1.
     * Java "OAEPWithSHA-256AndMGF1Padding" mặc định MGF1 = SHA-1 → mismatch.
     * Phải truyền OAEPParameterSpec tường minh để khớp.
     */
    private static final OAEPParameterSpec OAEP_PARAMS = new OAEPParameterSpec(
            "SHA-256", "MGF1", new MGF1ParameterSpec("SHA-256"), PSource.PSpecified.DEFAULT);

    private final ResourceLoader resourceLoader;

    private PrivateKey privateKey;

    @Getter
    private String publicKeyPem;

    @PostConstruct
    void loadKeys() {
        try {
            Resource pubRes = resourceLoader.getResource("classpath:rsa/public.pem");
            Resource privRes = resourceLoader.getResource("classpath:rsa/private.pem");
            this.publicKeyPem = new String(pubRes.getInputStream().readAllBytes(), StandardCharsets.UTF_8)
                    .trim();
            byte[] privDer = pemToDer(new String(privRes.getInputStream().readAllBytes(), StandardCharsets.UTF_8),
                    "PRIVATE KEY");
            KeyFactory kf = KeyFactory.getInstance("RSA");
            this.privateKey = kf.generatePrivate(new PKCS8EncodedKeySpec(privDer));
        } catch (Exception e) {
            log.error("Failed to load RSA keys from classpath:rsa/*.pem", e);
            throw new IllegalStateException("RSA password encryption keys not available", e);
        }
    }

    /**
     * @param base64Cipher ciphertext RSA-OAEP SHA-256, Base64 (URL-safe hoặc chuẩn đều được)
     */
    public String decryptPasswordField(String base64Cipher) {
        if (base64Cipher == null || base64Cipher.isBlank()) {
            throw new FBException(ErrorCode.BAD_REQUEST);
        }
        try {
            byte[] encrypted = base64DecodeFlexible(base64Cipher);
            Cipher cipher = Cipher.getInstance(CIPHER);
            cipher.init(Cipher.DECRYPT_MODE, privateKey, OAEP_PARAMS);
            byte[] plain = cipher.doFinal(encrypted);
            return new String(plain, StandardCharsets.UTF_8);
        } catch (IllegalArgumentException | GeneralSecurityException e) {
            log.debug("RSA decrypt failed: {}", e.getMessage());
            throw new FBException(ErrorCode.BAD_REQUEST);
        }
    }

    private static byte[] base64DecodeFlexible(String s) {
        String t = s.trim().replace('-', '+').replace('_', '/');
        return Base64.getDecoder().decode(t);
    }

    private static byte[] pemToDer(String pem, String type) {
        String begin = "-----BEGIN " + type + "-----";
        String end = "-----END " + type + "-----";
        int i = pem.indexOf(begin);
        int j = pem.indexOf(end);
        if (i < 0 || j < 0) {
            throw new IllegalArgumentException("Invalid PEM");
        }
        String b64 = pem.substring(i + begin.length(), j).replaceAll("\\s", "");
        return Base64.getDecoder().decode(b64);
    }
}
