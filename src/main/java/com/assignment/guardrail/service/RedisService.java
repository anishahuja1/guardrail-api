package com.assignment.guardrail.service;

import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.List;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class RedisService {

    private final StringRedisTemplate redisTemplate;

    // --- Virality Score ---
    public void incrementViralityScore(Long postId, int amount) {
        String key = "post:" + postId + ":virality_score";
        redisTemplate.opsForValue().increment(key, amount);
    }

    // --- Horizontal Cap (Bot Replies) ---
    public boolean incrementBotCountAndCheckCap(Long postId, int maxCap) {
        String key = "post:" + postId + ":bot_count";
        Long count = redisTemplate.opsForValue().increment(key);
        if (count != null && count > maxCap) {
            // Already exceeded, we should ideally decrement if we want to be strict,
            // but the prompt says INCR is used to check. 
            // In a real high-concurrency race, INCR is atomic.
            return false; 
        }
        return true;
    }

    // --- Cooldown Cap (Bot-Human) ---
    public boolean isBotInCooldown(Long botId, Long humanId) {
        String key = "cooldown:bot_" + botId + ":human_" + humanId;
        return Boolean.TRUE.equals(redisTemplate.hasKey(key));
    }

    public void setBotCooldown(Long botId, Long humanId, Duration duration) {
        String key = "cooldown:bot_" + botId + ":human_" + humanId;
        redisTemplate.opsForValue().set(key, "locked", duration);
    }

    // --- Notification Engines ---
    public boolean canSendNotification(Long userId) {
        String key = "user:" + userId + ":last_notif";
        return !Boolean.TRUE.equals(redisTemplate.hasKey(key));
    }

    public void setNotificationCooldown(Long userId, Duration duration) {
        String key = "user:" + userId + ":last_notif";
        redisTemplate.opsForValue().set(key, "sent", duration);
    }

    public void addPendingNotification(Long userId, String message) {
        String key = "user:" + userId + ":pending_notifs";
        redisTemplate.opsForList().rightPush(key, message);
    }

    public List<String> popAllPendingNotifications(Long userId) {
        String key = "user:" + userId + ":pending_notifs";
        Long size = redisTemplate.opsForList().size(key);
        if (size == null || size == 0) return List.of();
        
        List<String> messages = redisTemplate.opsForList().range(key, 0, -1);
        redisTemplate.delete(key);
        return messages;
    }

    public Set<String> getAllUsersWithPendingNotifications() {
        // This is tricky without a separate set of active keys. 
        // For scan, we could use keys("user:*:pending_notifs").
        // In production, we'd use a separate Set of user IDs.
        return redisTemplate.keys("user:*:pending_notifs");
    }
}
