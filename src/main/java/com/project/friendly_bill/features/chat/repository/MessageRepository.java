package com.project.friendly_bill.features.chat.repository;

import com.project.friendly_bill.features.chat.entity.Message;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.ZonedDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository("chatMessageRepository")
public interface MessageRepository extends JpaRepository<Message, UUID> {

    @Query("""
            SELECT m FROM ChatMessage m
            WHERE m.group.id = :groupId AND m.isDeleted = false
            ORDER BY m.createdAt DESC
            """)
    List<Message> findByGroupIdOrderByCreatedAtDesc(@Param("groupId") UUID groupId, Pageable pageable);

    @Query("""
            SELECT m FROM ChatMessage m
            WHERE m.group.id = :groupId AND m.isDeleted = false
              AND m.createdAt < :before
            ORDER BY m.createdAt DESC
            """)
    List<Message> findByGroupIdAndCreatedAtBeforeOrderByCreatedAtDesc(
            @Param("groupId") UUID groupId,
            @Param("before") ZonedDateTime before,
            Pageable pageable);

    Optional<Message> findByIdAndGroup_Id(UUID id, UUID groupId);
}
