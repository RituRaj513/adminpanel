package com.admin.adminpanel.controller;

import com.admin.adminpanel.service.ActivityLogService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;


import java.util.Map;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
@CrossOrigin(origins = "*")
public class ActivityLogController {

    private final ActivityLogService activityLogService;

    // ✅ GET ALL LOGS
    @GetMapping("/activity-logs")
    public Map<String, Object> getLogs() {
        return Map.of(
                "success", true,
                "logs", activityLogService.getAllLogs()
        );
    }

    // ✅ DELETE LOG (IMPROVED)
    @DeleteMapping("/activity-logs/{id}")
    public ResponseEntity<?> deleteLog(@PathVariable Long id) {

        boolean deleted = activityLogService.deleteLog(id);

        if (deleted) {
            return ResponseEntity.ok(
                    Map.of("success", true, "message", "Log deleted successfully ✅")
            );
        } else {
            return ResponseEntity.status(404).body(
                    Map.of("success", false, "message", "Log not found ❌")
            );
        }
    }

    // ✅ OPTIONAL: DELETE ALL LOGS (useful for admin panel)
    @DeleteMapping("/activity-logs")
    public ResponseEntity<?> deleteAllLogs() {

        activityLogService.deleteAllLogs();

        return ResponseEntity.ok(
                Map.of("success", true, "message", "All logs deleted successfully ✅")
        );
    }
}