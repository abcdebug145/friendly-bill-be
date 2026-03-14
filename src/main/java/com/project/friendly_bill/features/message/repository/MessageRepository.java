package com.project.friendly_bill.features.message.repository;

import com.project.friendly_bill.features.message.entity.Message;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface MessageRepository extends JpaRepository<Message, UUID> {
    List<Message> findByGroupIdOrderByCreatedAtAsc(UUID groupId);
}
