package com.project.friendly_bill.features.user.repository;

import com.project.friendly_bill.features.user.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface UserRepository extends JpaRepository<User, UUID> {
    Optional<User> findByEmail(String email);

    Optional<User> findByUsernameIgnoreCase(String username);

    boolean existsByEmail(String email);

    boolean existsByUsernameIgnoreCase(String username);

    @Query("""
            SELECT u FROM User u
            WHERE
                LOWER(u.email) LIKE LOWER(CONCAT(:keyword, '%'))
                OR LOWER(u.username) LIKE LOWER(CONCAT(:keyword, '%'))
            ORDER BY u.username ASC
            """)
    List<User> searchByEmailOrUsernamePrefix(@Param("keyword") String keyword);
}
