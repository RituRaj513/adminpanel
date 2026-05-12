package com.admin.adminpanel.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

@Entity
@Getter
@Setter
public class Chat {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String user;     // sender
    private String toUser;   // receiver
    private String message;

    private LocalDateTime time = LocalDateTime.now();

    // ✅ ADD THESE FIELDS (VERY IMPORTANT)
    private boolean seen = false;
    private boolean deletedForSender = false;
    private boolean deletedForReceiver = false;
}