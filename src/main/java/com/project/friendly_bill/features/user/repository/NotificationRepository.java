package com.project.friendly_bill.features.user.repository;

import com.project.friendly_bill.features.user.entity.Notification;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface NotificationRepository extends JpaRepository<Notification, UUID> {
    List<Notification> findByUserIdOrderByCreatedAtDesc(UUID userId);

    int countByUserIdAndIsReadFalse(UUID userId);
}
