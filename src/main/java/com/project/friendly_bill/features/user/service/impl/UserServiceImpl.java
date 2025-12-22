package com.project.friendly_bill.features.user.service.impl;

import com.project.friendly_bill.features.user.dto.ChangePasswordRequest;
import com.project.friendly_bill.features.user.dto.ProfileResponse;
import com.project.friendly_bill.features.user.dto.UpdateProfileRequest;
import com.project.friendly_bill.features.user.entity.Notification;
import com.project.friendly_bill.features.user.entity.User;
import com.project.friendly_bill.features.user.repository.NotificationRepository;
import com.project.friendly_bill.features.user.repository.UserRepository;
import com.project.friendly_bill.features.user.service.UserService;
import com.project.friendly_bill.shared.exception.ErrorCode;
import com.project.friendly_bill.shared.exception.FBException;
import com.project.friendly_bill.shared.security.RsaPasswordEncryptionService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class UserServiceImpl implements UserService {

    private final UserRepository userRepository;
    private final NotificationRepository notificationRepository;
    private final PasswordEncoder passwordEncoder;
    private final RsaPasswordEncryptionService rsaPasswordEncryptionService;

    @Override
    public ProfileResponse getProfile(String email) {
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new FBException(ErrorCode.USER_NOT_FOUND));

        return ProfileResponse.builder()
                .id(user.getId())
                .email(user.getEmail())
                .fullName(user.getFullName())
                .avatarUrl(user.getAvatarUrl())
                .phoneNumber(user.getPhoneNumber())
                .emailVerified(user.getEmailVerified())
                .oauth2Provider(user.getOauth2Provider())
                .build();
    }

    @Override
    @Transactional
    public ProfileResponse updateProfile(String email, UpdateProfileRequest request) {
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new FBException(ErrorCode.USER_NOT_FOUND));

        if (request.getFullName() != null) {
            user.setFullName(request.getFullName());
        }
        if (request.getPhoneNumber() != null) {
            user.setPhoneNumber(request.getPhoneNumber());
        }
        if (request.getAvatarUrl() != null) {
            user.setAvatarUrl(request.getAvatarUrl());
        }

        userRepository.save(user);

        return getProfile(email);
    }

    @Override
    @Transactional
    public void changePassword(String email, ChangePasswordRequest request) {
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new FBException(ErrorCode.USER_NOT_FOUND));

        String oldPlain = rsaPasswordEncryptionService.decryptPasswordField(request.getOldPassword());
        String newPlain = rsaPasswordEncryptionService.decryptPasswordField(request.getNewPassword());
        if (newPlain.length() < 6) {
            throw new FBException(ErrorCode.WEAK_PASSWORD);
        }

        String stored = user.getPassword();
        if (stored == null || stored.isBlank()) {
            throw new FBException(ErrorCode.INVALID_CREDENTIALS);
        }

        if (!passwordEncoder.matches(oldPlain, stored)) {
            throw new FBException(ErrorCode.INVALID_CREDENTIALS);
        }

        user.setPassword(passwordEncoder.encode(newPlain));
        userRepository.save(user);
    }

    @Override
    public List<Notification> getNotifications(String email) {
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new FBException(ErrorCode.USER_NOT_FOUND));

        return notificationRepository.findByUserIdOrderByCreatedAtDesc(user.getId());
    }

    @Override
    @Transactional
    public void readNotification(String email, UUID notificationId) {
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new FBException(ErrorCode.USER_NOT_FOUND));

        Notification notification = notificationRepository.findById(notificationId)
                .orElseThrow(() -> new FBException(ErrorCode.USER_NOT_FOUND)); // should be NOTIFICATION_NOT_FOUND

        if (!notification.getUser().getId().equals(user.getId())) {
            throw new FBException(ErrorCode.UNAUTHORIZED_ACCESS);
        }

        notification.setIsRead(true);
        notificationRepository.save(notification);
    }
}
