package com.project.friendly_bill.features.user.controller;

import com.project.friendly_bill.features.notification.dto.NotificationResponse;
import com.project.friendly_bill.features.notification.service.NotificationService;
import com.project.friendly_bill.features.user.dto.ChangePasswordRequest;
import com.project.friendly_bill.features.user.dto.ProfileResponse;
import com.project.friendly_bill.features.user.dto.UpdateProfileRequest;
import com.project.friendly_bill.features.user.service.UserService;
import com.project.friendly_bill.shared.common.api.ApiResponse;
import com.project.friendly_bill.shared.exception.ErrorCode;
import com.project.friendly_bill.shared.exception.FBException;
import com.project.friendly_bill.shared.service.CloudinaryUploadService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/users")
@RequiredArgsConstructor
public class UserController {

    private final UserService userService;
    private final CloudinaryUploadService cloudinaryUploadService;
    private final NotificationService notificationService;

    @GetMapping("/profile")
    public ApiResponse<ProfileResponse> getProfile(Authentication authentication) {
        String email = authentication.getName();
        return ApiResponse.<ProfileResponse>builder()
                .data(userService.getProfile(email))
                .message("Profile fetched successfully")
                .build();
    }

    @GetMapping("/me")
    public ApiResponse<ProfileResponse> getMe(Authentication authentication) {
        return getProfile(authentication);
    }

    @PutMapping("/profile")
    public ApiResponse<ProfileResponse> updateProfile(
            Authentication authentication,
            @RequestBody @Valid UpdateProfileRequest request) {
        String email = authentication.getName();
        return ApiResponse.<ProfileResponse>builder()
                .data(userService.updateProfile(email, request))
                .message("Profile updated successfully")
                .build();
    }

    @PutMapping("/me")
    public ApiResponse<ProfileResponse> updateMe(
            Authentication authentication,
            @RequestBody @Valid UpdateProfileRequest request) {
        return updateProfile(authentication, request);
    }

    @PutMapping("/change-password")
    public ApiResponse<Void> changePassword(
            Authentication authentication,
            @RequestBody @Valid ChangePasswordRequest request) {
        String email = authentication.getName();
        userService.changePassword(email, request);
        return ApiResponse.<Void>builder()
                .message("Password changed successfully")
                .build();
    }

    @PostMapping("/me/password")
    public ApiResponse<Void> changeMyPassword(
            Authentication authentication,
            @RequestBody @Valid ChangePasswordRequest request) {
        return changePassword(authentication, request);
    }

    @PostMapping(value = "/me/avatar", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ApiResponse<Map<String, String>> uploadAvatar(
            Authentication authentication,
            @RequestParam("file") MultipartFile file) {
        try {
            String url = cloudinaryUploadService.upload(file, "friendly-bill/avatars");
            UpdateProfileRequest request = new UpdateProfileRequest();
            request.setFullName(userService.getProfile(authentication.getName()).getFullName());
            request.setAvatarUrl(url);
            userService.updateProfile(authentication.getName(), request);
            return ApiResponse.<Map<String, String>>builder()
                    .data(Map.of("url", url))
                    .message("Avatar uploaded successfully")
                    .build();
        } catch (IllegalArgumentException ex) {
            throw new FBException(ErrorCode.BAD_REQUEST);
        } catch (Exception ex) {
            throw new FBException(ErrorCode.UNCATEGORIZED_EXCEPTION);
        }
    }

    @GetMapping("/notifications")
    public ApiResponse<List<NotificationResponse>> getNotifications(Authentication authentication) {
        String email = authentication.getName();
        return ApiResponse.<List<NotificationResponse>>builder()
                .data(notificationService.list(email))
                .message("Notifications fetched successfully")
                .build();
    }

    @PutMapping("/notifications/{id}/read")
    public ApiResponse<Void> readNotification(
            Authentication authentication,
            @PathVariable UUID id) {
        String email = authentication.getName();
        notificationService.markRead(email, id);
        return ApiResponse.<Void>builder()
                .message("Notification marked as read")
                .build();
    }
}
