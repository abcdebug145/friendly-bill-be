package com.project.friendly_bill.features.user.controller;

import com.project.friendly_bill.features.user.dto.*;
import com.project.friendly_bill.features.user.service.AuthService;
import com.project.friendly_bill.shared.common.api.ApiResponse;
import com.project.friendly_bill.shared.security.RsaPasswordEncryptionService;

import org.springframework.context.MessageSource;
import org.springframework.context.i18n.LocaleContextHolder;
import jakarta.validation.Valid;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/auth")
@RequiredArgsConstructor
public class AuthController {

    private static final String REFRESH_TOKEN_COOKIE_NAME = "refresh_token";
    private static final long REFRESH_TOKEN_MAX_AGE_SECONDS = 7 * 24 * 60 * 60;

    private final AuthService authService;
    private final MessageSource messageSource;
    private final RsaPasswordEncryptionService rsaPasswordEncryptionService;

    @GetMapping("/password-encryption-key")
    public ApiResponse<PasswordEncryptionKeyResponse> passwordEncryptionKey() {
        return ApiResponse.<PasswordEncryptionKeyResponse>builder()
                .data(new PasswordEncryptionKeyResponse(rsaPasswordEncryptionService.getPublicKeyPem()))
                .build();
    }

    @PostMapping("/register")
    public ApiResponse<Void> register(@RequestBody @Valid RegisterRequest request) {
        authService.register(request);
        return ApiResponse.<Void>builder()
                .message(msg("auth.register.success"))
                .build();
    }

    @PostMapping("/login")
    public ApiResponse<TokenResponse> login(
            @RequestBody @Valid LoginRequest request,
            HttpServletResponse response) {
        TokenResponse tokenResponse = authService.login(request);
        attachRefreshTokenCookie(response, tokenResponse.getRefreshToken());

        // Do not expose refresh token to frontend body.
        tokenResponse.setRefreshToken(null);
        return ApiResponse.<TokenResponse>builder()
                .data(tokenResponse)
                .message(msg("auth.login.success"))
                .build();
    }

    @PostMapping("/refresh-token")
    public ApiResponse<TokenResponse> refreshToken(
            @CookieValue(value = REFRESH_TOKEN_COOKIE_NAME, required = false) String refreshToken,
            HttpServletResponse response) {
        TokenResponse tokenResponse = authService.refreshToken(refreshToken);
        attachRefreshTokenCookie(response, tokenResponse.getRefreshToken());
        tokenResponse.setRefreshToken(null);
        return ApiResponse.<TokenResponse>builder()
                .data(tokenResponse)
                .message(msg("auth.refresh.success"))
                .build();
    }

    @PostMapping("/logout")
    public ApiResponse<Void> logout(
            @RequestHeader(value = "Authorization", required = false) String authHeader,
            @CookieValue(value = REFRESH_TOKEN_COOKIE_NAME, required = false) String refreshToken,
            HttpServletResponse response) {
        authService.logout(authHeader, refreshToken);
        clearRefreshTokenCookie(response);
        return ApiResponse.<Void>builder()
                .message(msg("auth.logout.success"))
                .build();
    }

    @PostMapping("/forgot-password")
    public ApiResponse<Void> forgotPassword(@RequestBody @Valid ForgotPasswordRequest request) {
        authService.forgotPassword(request);
        return ApiResponse.<Void>builder()
                .message(msg("auth.forgot-password.success"))
                .build();
    }

    @PostMapping("/reset-password")
    public ApiResponse<Void> resetPassword(@RequestBody @Valid ResetPasswordRequest request) {
        authService.resetPassword(request);
        return ApiResponse.<Void>builder()
                .message(msg("auth.reset-password.success"))
                .build();
    }

    @GetMapping("/verify-email")
    public ApiResponse<Void> verifyEmail(@RequestParam String token) {
        authService.verifyEmail(token);
        return ApiResponse.<Void>builder()
                .message(msg("auth.verify-email.success"))
                .build();
    }

    @PostMapping("/oauth2/{provider}")
    public ApiResponse<TokenResponse> oauth2Login(
            @PathVariable String provider,
            @RequestBody @Valid OAuth2LoginRequest request,
            HttpServletResponse response) {
        TokenResponse tokenResponse = authService.oauth2Login(provider, request);
        attachRefreshTokenCookie(response, tokenResponse.getRefreshToken());
        tokenResponse.setRefreshToken(null);
        return ApiResponse.<TokenResponse>builder()
                .data(tokenResponse)
                .message(msg("auth.oauth2.success"))
                .build();
    }

    private void attachRefreshTokenCookie(HttpServletResponse response, String refreshToken) {
        ResponseCookie cookie = ResponseCookie.from(REFRESH_TOKEN_COOKIE_NAME, refreshToken)
                .httpOnly(true)
                .secure(false)
                .path("/")
                .sameSite("Lax")
                .maxAge(REFRESH_TOKEN_MAX_AGE_SECONDS)
                .build();
        response.addHeader(HttpHeaders.SET_COOKIE, cookie.toString());
    }

    private void clearRefreshTokenCookie(HttpServletResponse response) {
        ResponseCookie cookie = ResponseCookie.from(REFRESH_TOKEN_COOKIE_NAME, "")
                .httpOnly(true)
                .secure(false)
                .path("/")
                .sameSite("Lax")
                .maxAge(0)
                .build();
        response.addHeader(HttpHeaders.SET_COOKIE, cookie.toString());
    }

    private String msg(String key) {
        return messageSource.getMessage(key, null, LocaleContextHolder.getLocale());
    }
}
