package com.assignment.guardrail.scheduler;

import com.assignment.guardrail.service.RedisService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Set;

@Component
@RequiredArgsConstructor
@Slf4j
public class NotificationScheduler {

    private final RedisService redisService;

    @Scheduled(cron = "0 0/5 * * * *") // Every 5 minutes
    public void sweepPendingNotifications() {
        log.info("Starting Notification Sweeper...");
        Set<String> keys = redisService.getAllUsersWithPendingNotifications();
        
        if (keys == null || keys.isEmpty()) {
            log.info("No pending notifications found.");
            return;
        }

        for (String key : keys) {
            // Key format: user:{id}:pending_notifs
            try {
                String[] parts = key.split(":");
                Long userId = Long.parseLong(parts[1]);
                
                List<String> pending = redisService.popAllPendingNotifications(userId);
                if (!pending.isEmpty()) {
                    String firstInteracter = pending.get(0).split(" ")[1]; // Simplistic extraction
                    int othersCount = pending.size() - 1;
                    
                    if (othersCount > 0) {
                        log.info("Summarized Push Notification to User {}: {} and [{}] others interacted with your posts.", 
                                userId, firstInteracter, othersCount);
                    } else {
                        log.info("Summarized Push Notification to User {}: {} interacted with your posts.", 
                                userId, firstInteracter);
                    }
                }
            } catch (Exception e) {
                log.error("Error processing notifications for key {}: {}", key, e.getMessage());
            }
        }
        log.info("Notification Sweeper finished.");
    }
}
