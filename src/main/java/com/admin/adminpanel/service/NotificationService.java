package com.admin.adminpanel.service;

import com.admin.adminpanel.model.Notification;
import com.admin.adminpanel.repository.NotificationRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class NotificationService {

    private final NotificationRepository repo;

    // ✅ ADD NOTIFICATION
    public void addNotification(String username, String message) {
        Notification n = new Notification();
        n.setUsername(username);
        n.setMessage(message);
        n.setTime(LocalDateTime.now());
        n.setSeen(false);
        repo.save(n);
    }

    // ✅ GET ALL NOTIFICATIONS
    public List<Notification> getUserNotifications(String username) {
        return repo.findByUsernameOrderByTimeDesc(username);
    }

    // ✅ MARK ALL AS SEEN
    public void markAllSeen(String username) {
        List<Notification> list = repo.findByUsernameOrderByTimeDesc(username);

        list.forEach(n -> n.setSeen(true));

        repo.saveAll(list);
    }
}
