package com.grid07.social_api.service;

import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Set;
import java.util.concurrent.TimeUnit;

@Service
@RequiredArgsConstructor
public class NotificationService {

    private final RedisTemplate<String, String> redisTemplate;

    // Called when a bot interacts with a user's post
    public void handleBotNotification(Long userId, String botName) {
        String cooldownKey = "notif_cooldown:user_" + userId;
        String pendingKey = "user:" + userId + ":pending_notifs";

        Boolean hasCooldown = redisTemplate.hasKey(cooldownKey);

        if (Boolean.TRUE.equals(hasCooldown)) {
            // User already got a notification recently — add to pending list
            redisTemplate.opsForList().rightPush(pendingKey, botName + " replied to your post");
            System.out.println("Queued notification for user " + userId);
        } else {
            // Send immediate notification and set 15 min cooldown
            System.out.println("Push Notification Sent to User " + userId + ": " + botName + " replied to your post");
            redisTemplate.opsForValue().set(cooldownKey, "1", 15, TimeUnit.MINUTES);
        }
    }

    // Runs every 5 minutes — sweeps pending notifications
    @Scheduled(fixedRate = 300000)
    public void sweepPendingNotifications() {
        System.out.println("CRON Sweeper running...");
        Set<String> keys = redisTemplate.keys("user:*:pending_notifs");
        if (keys == null || keys.isEmpty()) return;

        for (String key : keys) {
            List<String> notifications = redisTemplate.opsForList().range(key, 0, -1);
            if (notifications == null || notifications.isEmpty()) continue;

            String first = notifications.get(0);
            int others = notifications.size() - 1;
            System.out.println("Summarized Push Notification: " + first +
                    (others > 0 ? " and " + others + " others interacted with your posts." : ""));

            redisTemplate.delete(key);
        }
    }
}