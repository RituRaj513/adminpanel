package com.admin.adminpanel.repository;

import com.admin.adminpanel.model.Notification;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface NotificationRepository extends JpaRepository<Notification, Long> {

    List<Notification> findByUsernameOrderByTimeDesc(String username);
}