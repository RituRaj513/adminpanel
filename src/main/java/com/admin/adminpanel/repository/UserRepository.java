package com.admin.adminpanel.repository;

import com.admin.adminpanel.model.Status;
import com.admin.adminpanel.model.User;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDateTime;
import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long> {

    Optional<User> findByEmail(String email);

    Optional<User> findByUsername(String username);

    boolean existsByEmail(String email);

    boolean existsByUsername(String username);

    // OLD (optional use)
    long countByStatus(Status status);

    // ✅ NEW (🔥 IMPORTANT FOR ONLINE USERS)
    long countByLastActiveAfter(LocalDateTime time);
}