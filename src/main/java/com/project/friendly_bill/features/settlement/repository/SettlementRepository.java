package com.project.friendly_bill.features.settlement.repository;

import com.project.friendly_bill.features.settlement.entity.Settlement;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface SettlementRepository extends JpaRepository<Settlement, UUID> {
    List<Settlement> findByGroupIdOrderByCreatedAtDesc(UUID groupId);

    List<Settlement> findByFromUserIdOrToUserIdOrderByCreatedAtDesc(UUID fromUserId, UUID toUserId);

    List<Settlement> findByGroupIdAndStatus(UUID groupId, String status);
}
