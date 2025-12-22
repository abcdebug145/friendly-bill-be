package com.project.friendly_bill.features.user.service;

import com.project.friendly_bill.features.user.dto.*;

public interface AuthService {
    void register(RegisterRequest request);

    TokenResponse login(LoginRequest request);

    TokenResponse refreshToken(String refreshToken);

    void logout(String accessToken, String refreshToken);

    void forgotPassword(ForgotPasswordRequest request);

    void resetPassword(ResetPasswordRequest request);

    void verifyEmail(String token);

    TokenResponse oauth2Login(String provider, OAuth2LoginRequest request);
}
