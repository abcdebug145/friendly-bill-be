package com.project.friendly_bill.features.user.service.impl;

import com.project.friendly_bill.features.user.dto.*;
import com.project.friendly_bill.features.user.entity.User;
import com.project.friendly_bill.features.user.repository.UserRepository;
import com.project.friendly_bill.features.user.service.AuthService;
import com.project.friendly_bill.shared.exception.ErrorCode;
import com.project.friendly_bill.shared.exception.FBException;
import com.project.friendly_bill.shared.service.EmailService;
import com.project.friendly_bill.shared.security.RsaPasswordEncryptionService;
import com.project.friendly_bill.shared.utils.CacheUtils;
import com.project.friendly_bill.shared.utils.TokenUtils;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.beans.factory.annotation.Value;

import java.time.ZonedDateTime;
import java.io.ByteArrayInputStream;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.security.cert.CertificateFactory;
import java.security.cert.X509Certificate;
import java.security.PublicKey;
import java.security.interfaces.RSAPublicKey;
import java.util.Base64;
import java.util.Locale;
import java.util.Objects;
import java.util.UUID;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;

@Slf4j
@Service
@RequiredArgsConstructor
public class AuthServiceImpl implements AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final TokenUtils tokenUtils;
    private final CacheUtils cacheUtils;
    private final ObjectMapper objectMapper;
    private final RsaPasswordEncryptionService rsaPasswordEncryptionService;
    private final EmailService emailService;

    @Value("${spring.security.oauth2.client.registration.google.client-id:}")
    private String googleClientId;

    @Override
    @Transactional
    public void register(RegisterRequest request) {
        if (userRepository.existsByEmail(request.getEmail())) {
            throw new FBException(ErrorCode.EMAIL_ALREADY_IN_USE);
        }
        if (userRepository.existsByUsernameIgnoreCase(request.getUsername())) {
            throw new FBException(ErrorCode.USERNAME_ALREADY_TAKEN);
        }

        String plainPassword = rsaPasswordEncryptionService.decryptPasswordField(request.getPassword());
        if (plainPassword.length() < 6) {
            throw new FBException(ErrorCode.WEAK_PASSWORD);
        }

        User user = User.builder()
                .email(request.getEmail())
                .username(request.getUsername().trim())
                .password(passwordEncoder.encode(plainPassword))
                .fullName(request.getFullName())
                .build();

        userRepository.save(user);

        String verifyToken = UUID.randomUUID().toString();
        cacheUtils.putToCache("verify_email:" + verifyToken, user.getEmail(), java.time.Duration.ofHours(24));
        emailService.sendRegisterVerificationEmail(user.getEmail(), verifyToken);
    }

    @Override
    @Transactional
    public TokenResponse login(LoginRequest request) {
        String plainPassword = rsaPasswordEncryptionService.decryptPasswordField(request.getPassword());

        User user = userRepository
                .findByEmail(request.getEmail())
                .orElseThrow(() -> new FBException(ErrorCode.INVALID_CREDENTIALS));

        String storedPassword = user.getPassword();
        if (storedPassword == null || storedPassword.isBlank()) {
            throw new FBException(ErrorCode.INVALID_CREDENTIALS);
        }

        if (!passwordEncoder.matches(plainPassword, storedPassword)) {
            throw new FBException(ErrorCode.INVALID_CREDENTIALS);
        }

        if (!user.getIsActive()) {
            throw new FBException(ErrorCode.INVALID_CREDENTIALS);
        }
        if (!Boolean.TRUE.equals(user.getEmailVerified())) {
            throw new FBException(ErrorCode.INVALID_CREDENTIALS);
        }

        user.setLastLoginAt(ZonedDateTime.now());
        userRepository.save(user);

        try {
            return TokenResponse.builder()
                    .accessToken(tokenUtils.generateAccessToken(user))
                    .refreshToken(tokenUtils.generateRefreshToken(user))
                    .build();
        } catch (Exception e) {
            log.error("Error generating tokens", e);
            throw new FBException(ErrorCode.UNCATEGORIZED_EXCEPTION);
        }
    }

    @Override
    public TokenResponse refreshToken(String token) {
        if (token == null || token.isBlank()) {
            throw new FBException(ErrorCode.INVALID_TOKEN);
        }

        if (!tokenUtils.verifyToken(token)) {
            throw new FBException(ErrorCode.INVALID_TOKEN);
        }

        String email = tokenUtils.extractUsername(token);
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new FBException(ErrorCode.USER_NOT_FOUND));

        try {
            return TokenResponse.builder()
                    .accessToken(tokenUtils.generateAccessToken(user))
                    .refreshToken(tokenUtils.generateRefreshToken(user)) // Or return original token based on preference
                    .build();
        } catch (Exception e) {
            log.error("Error generating refresh token", e);
            throw new FBException(ErrorCode.UNCATEGORIZED_EXCEPTION);
        }
    }

    @Override
    public void logout(String accessToken, String refreshToken) {
        if (accessToken != null && accessToken.startsWith("Bearer ")) {
            accessToken = accessToken.substring(7);
        }

        try {
            if (accessToken != null && tokenUtils.verifyToken(accessToken)) {
                tokenUtils.blacklistToken(accessToken);
            }
        } catch (Exception e) {
            log.warn("Cannot blacklist access token on logout", e);
        }

        try {
            if (refreshToken != null && tokenUtils.verifyToken(refreshToken)) {
                tokenUtils.blacklistToken(refreshToken);
            }
        } catch (Exception e) {
            log.warn("Cannot blacklist refresh token on logout", e);
        }
    }

    @Override
    public void forgotPassword(ForgotPasswordRequest request) {
        User user = userRepository.findByEmail(request.getEmail())
                .orElseThrow(() -> new FBException(ErrorCode.USER_NOT_FOUND));

        String resetToken = UUID.randomUUID().toString();
        cacheUtils.putToCache("reset_pw:" + resetToken, user.getEmail(), java.time.Duration.ofMinutes(15));
        emailService.sendResetPasswordEmail(user.getEmail(), resetToken);
    }

    @Override
    @Transactional
    public void resetPassword(ResetPasswordRequest request) {
        String token = request.getToken();
        String email = (String) cacheUtils.getFromCache("reset_pw:" + token);

        if (email == null) {
            throw new FBException(ErrorCode.INVALID_TOKEN);
        }

        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new FBException(ErrorCode.USER_NOT_FOUND));

        String newPlain = rsaPasswordEncryptionService.decryptPasswordField(request.getNewPassword());
        if (newPlain.length() < 6) {
            throw new FBException(ErrorCode.WEAK_PASSWORD);
        }

        user.setPassword(passwordEncoder.encode(newPlain));
        userRepository.save(user);

        cacheUtils.removeFromCache("reset_pw:" + token);
    }

    @Override
    @Transactional
    public void verifyEmail(String token) {
        String email = (String) cacheUtils.getFromCache("verify_email:" + token);

        if (email == null) {
            throw new FBException(ErrorCode.INVALID_TOKEN);
        }

        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new FBException(ErrorCode.USER_NOT_FOUND));

        user.setEmailVerified(true);
        userRepository.save(user);

        cacheUtils.removeFromCache("verify_email:" + token);
    }

    @Override
    @Transactional
    public TokenResponse oauth2Login(String provider, OAuth2LoginRequest request) {
        String normalizedProvider = provider == null ? "" : provider.toLowerCase(Locale.ROOT);
        if (!normalizedProvider.equals("google") && !normalizedProvider.equals("facebook")) {
            throw new FBException(ErrorCode.INVALID_PROVIDER);
        }

        String token = request.getToken();
        if (token == null || token.isBlank()) {
            throw new FBException(ErrorCode.INVALID_PROVIDER);
        }

        try {
            OAuth2UserInfo oauth2UserInfo =
                    normalizedProvider.equals("google")
                            ? fetchGoogleUserInfo(token)
                            : fetchFacebookUserInfo(token);

            if (oauth2UserInfo.email == null || oauth2UserInfo.email.isBlank()) {
                throw new FBException(ErrorCode.OAUTH2_USER_INFO_NOT_FOUND);
            }

            User user = userRepository.findByEmail(oauth2UserInfo.email)
                    .orElseGet(() -> User.builder()
                            .email(oauth2UserInfo.email)
                            .username(generateUniqueUsername(oauth2UserInfo))
                            .password(null) // OAuth2 user: no local password
                            .fullName(oauth2UserInfo.fullName)
                            .oauth2Provider(normalizedProvider)
                            .oauth2Id(oauth2UserInfo.providerId)
                            .avatarUrl(oauth2UserInfo.avatarUrl)
                            .emailVerified(true)
                            .isActive(true)
                            .build());

            // Update existing user to the latest provider info
            user.setFullName(oauth2UserInfo.fullName);
            if (user.getUsername() == null || user.getUsername().isBlank()) {
                user.setUsername(generateUniqueUsername(oauth2UserInfo));
            }
            user.setOauth2Provider(normalizedProvider);
            user.setOauth2Id(oauth2UserInfo.providerId);
            user.setAvatarUrl(oauth2UserInfo.avatarUrl);
            user.setEmailVerified(true);
            user.setIsActive(true);

            userRepository.save(user);

            return TokenResponse.builder()
                    .accessToken(tokenUtils.generateAccessToken(user))
                    .refreshToken(tokenUtils.generateRefreshToken(user))
                    .build();
        } catch (FBException ex) {
            throw ex;
        } catch (Exception ex) {
            log.error("OAuth2 login failed for provider={}", normalizedProvider, ex);
            throw new FBException(ErrorCode.UNCATEGORIZED_EXCEPTION);
        }
    }

    private record OAuth2UserInfo(String providerId, String email, String fullName, String avatarUrl) {}

    private OAuth2UserInfo fetchGoogleUserInfo(String token) throws Exception {
        // id_token is JWT (3 parts), access_token is opaque.
        if (token.split("\\.").length >= 3) {
            return verifyGoogleIdToken(token);
        }

        HttpClient client = HttpClient.newHttpClient();
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create("https://www.googleapis.com/oauth2/v3/userinfo"))
                .header("Authorization", "Bearer " + token)
                .GET()
                .build();

        HttpResponse<String> response =
                client.send(request, HttpResponse.BodyHandlers.ofString());

        JsonNode node = objectMapper.readTree(response.body());
        if (node.has("error")) {
            throw new FBException(ErrorCode.INVALID_PROVIDER);
        }

        String providerId = node.path("sub").asText(null);
        String email = node.path("email").asText(null);
        String name = node.path("name").asText(null);
        String avatarUrl = node.path("picture").asText(null);

        if (email == null || email.isBlank()) {
            throw new FBException(ErrorCode.OAUTH2_USER_INFO_NOT_FOUND);
        }

        return new OAuth2UserInfo(providerId, email, name, avatarUrl);
    }

    private OAuth2UserInfo verifyGoogleIdToken(String idToken) throws Exception {
        // Header is base64url encoded JSON: {"kid": "...", ...}
        String[] parts = idToken.split("\\.");
        if (parts.length < 2) {
            throw new FBException(ErrorCode.INVALID_PROVIDER);
        }

        String headerJson = new String(Base64.getUrlDecoder().decode(parts[0]), StandardCharsets.UTF_8);
        JsonNode header = objectMapper.readTree(headerJson);
        String kid = header.path("kid").asText(null);
        if (kid == null) {
            throw new FBException(ErrorCode.INVALID_PROVIDER);
        }

        HttpClient client = HttpClient.newHttpClient();
        HttpRequest certRequest = HttpRequest.newBuilder()
                .uri(URI.create("https://www.googleapis.com/oauth2/v3/certs"))
                .GET()
                .build();
        HttpResponse<String> certResponse =
                client.send(certRequest, HttpResponse.BodyHandlers.ofString());

        JsonNode jwks = objectMapper.readTree(certResponse.body());
        JsonNode keys = jwks.get("keys");
        if (keys == null || !keys.isArray()) {
            throw new FBException(ErrorCode.INVALID_PROVIDER);
        }

        RSAPublicKey publicKey = null;
        for (JsonNode key : keys) {
            String keyKid = key.path("kid").asText(null);
            if (!Objects.equals(kid, keyKid)) {
                continue;
            }

            JsonNode x5c = key.get("x5c");
            if (x5c == null || !x5c.isArray() || x5c.size() == 0) {
                throw new FBException(ErrorCode.INVALID_PROVIDER);
            }

            String x5c0 = x5c.get(0).asText();
            byte[] certBytes = Base64.getDecoder().decode(x5c0);

            CertificateFactory certFactory = CertificateFactory.getInstance("X.509");
            X509Certificate cert = (X509Certificate) certFactory.generateCertificate(new ByteArrayInputStream(certBytes));
            PublicKey pk = cert.getPublicKey();
            if (!(pk instanceof RSAPublicKey)) {
                throw new FBException(ErrorCode.INVALID_PROVIDER);
            }

            publicKey = (RSAPublicKey) pk;
            break;
        }

        if (publicKey == null) {
            throw new FBException(ErrorCode.INVALID_PROVIDER);
        }

        Claims claims = Jwts.parser()
                .verifyWith(publicKey)
                .build()
                .parseSignedClaims(idToken)
                .getPayload();

        String issuer = claims.getIssuer();
        if (issuer == null || (!issuer.contains("accounts.google.com"))) {
            throw new FBException(ErrorCode.INVALID_PROVIDER);
        }

        // Audience check only when client-id is not placeholder
        if (googleClientId != null
                && !googleClientId.isBlank()
                && !googleClientId.contains("replace-with")) {
            // In jjwt, audience is represented as a Set
            var audiences = claims.getAudience();
            if (audiences == null || !audiences.contains(googleClientId)) {
                throw new FBException(ErrorCode.INVALID_PROVIDER);
            }
        }

        String email = claims.get("email", String.class);
        if (email == null || email.isBlank()) {
            throw new FBException(ErrorCode.OAUTH2_USER_INFO_NOT_FOUND);
        }

        String fullName = claims.get("name", String.class);
        if (fullName == null || fullName.isBlank()) {
            String given = claims.get("given_name", String.class);
            String family = claims.get("family_name", String.class);
            fullName = (given == null ? "" : given) + " " + (family == null ? "" : family);
            fullName = fullName.trim();
        }

        String avatarUrl = claims.get("picture", String.class);
        String providerId = claims.getSubject();

        return new OAuth2UserInfo(providerId, email, fullName, avatarUrl);
    }

    private OAuth2UserInfo fetchFacebookUserInfo(String accessToken) throws Exception {
        HttpClient client = HttpClient.newHttpClient();

        String url = "https://graph.facebook.com/me?fields=id,name,email&access_token="
                + URLEncoder.encode(accessToken, StandardCharsets.UTF_8);

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(url))
                .GET()
                .build();

        HttpResponse<String> response =
                client.send(request, HttpResponse.BodyHandlers.ofString());

        JsonNode node = objectMapper.readTree(response.body());
        if (node.has("error")) {
            throw new FBException(ErrorCode.INVALID_PROVIDER);
        }

        String id = node.path("id").asText(null);
        String email = node.path("email").asText(null);
        String name = node.path("name").asText(null);

        if (email == null || email.isBlank()) {
            throw new FBException(ErrorCode.OAUTH2_USER_INFO_NOT_FOUND);
        }

        return new OAuth2UserInfo(id, email, name, null);
    }

    private String generateUniqueUsername(OAuth2UserInfo info) {
        String seed = info.email;
        if (seed == null || seed.isBlank()) {
            seed = info.fullName;
        }
        if (seed == null || seed.isBlank()) {
            seed = "user";
        }

        String base = seed.toLowerCase(Locale.ROOT)
                .replace("@", "_")
                .replaceAll("[^a-z0-9_\\.]", "_");
        if (base.length() < 3) {
            base = "user_" + base;
        }
        if (base.length() > 80) {
            base = base.substring(0, 80);
        }

        String candidate = base;
        int i = 1;
        while (userRepository.existsByUsernameIgnoreCase(candidate)) {
            candidate = base + "_" + i++;
        }
        return candidate;
    }
}
