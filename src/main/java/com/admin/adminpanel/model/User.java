package com.admin.adminpanel.model;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "users")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class User {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // ================= BASIC INFO =================
    @Column(nullable = false, unique = true)
    private String username;

    @Column(nullable = false, unique = true)
    private String email;

    @Column(nullable = false)
    private String password;

    // ================= ROLE =================
    private String role;

    // ================= PERMISSIONS =================
    private boolean addUser = false;
    private boolean deleteUser = false;
    private boolean updateUser = false;

    // 🔥 FIX ADDED HERE (IMPORTANT)
    private boolean chat = false;
    private boolean logs = false;

    // ================= STATUS =================
    @Enumerated(EnumType.STRING)
    private Status status = Status.INACTIVE;

    // ================= ONLINE STATUS =================
    @Column(name = "is_online")
    private boolean online = false;

    // ================= TRACKING =================
    private LocalDateTime lastActive;

    // ================= RESET TOKEN =================
    private String resetToken;

    // ================= PROFILE =================
    @Column(columnDefinition = "LONGTEXT")
    private String photo;

    // ================= TIMESTAMPS =================
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    // ================= AUTO TIMESTAMP =================
    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
        lastActive = LocalDateTime.now();
        status = Status.INACTIVE;
        online = false;
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = LocalDateTime.now();
    }
}
