package com.project.friendly_bill.features.user.service;

import com.project.friendly_bill.features.user.dto.*;
import com.project.friendly_bill.features.user.entity.Notification;

import java.util.List;
import java.util.UUID;

public interface UserService {
    ProfileResponse getProfile(String email);

    ProfileResponse updateProfile(String email, UpdateProfileRequest request);

    void changePassword(String email, ChangePasswordRequest request);

    List<Notification> getNotifications(String email);

    void readNotification(String email, UUID notificationId);
}
