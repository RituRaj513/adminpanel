package com.admin.adminpanel.service;

import com.admin.adminpanel.model.ActivityLog;
import com.admin.adminpanel.repository.ActivityLogRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class ActivityLogService {

    private final ActivityLogRepository repo;

    // ✅ ADD LOG
    public void addLog(String user, String action) {
        ActivityLog log = new ActivityLog();
        log.setUser(user);
        log.setAction(action);
        log.setTime(LocalDateTime.now());

        repo.save(log);
    }

    // ✅ GET ALL LOGS
    public List<ActivityLog> getAllLogs() {
        return repo.findAll();
    }

    // ✅ DELETE SINGLE LOG (FIXED)
    public boolean deleteLog(Long id) {

        if (repo.existsById(id)) {
            repo.deleteById(id);
            return true;
        }

        return false;
    }


    // ✅ DELETE ALL LOGS (NEW)
    public void deleteAllLogs() {
        repo.deleteAll();
    }
}