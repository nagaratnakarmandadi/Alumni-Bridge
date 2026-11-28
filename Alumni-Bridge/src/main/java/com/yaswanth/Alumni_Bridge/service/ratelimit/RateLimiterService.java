package com.yaswanth.Alumni_Bridge.service.ratelimit;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class RateLimiterService {

    @Value("${ratelimit.login.max-attempts:5}")
    private int loginMaxAttempts = 5;

    @Value("${ratelimit.login.window-seconds:900}") // 15 mins
    private long loginWindowSeconds = 900;

    @Value("${ratelimit.register.max-attempts:10}")
    private int registerMaxAttempts = 10;

    @Value("${ratelimit.register.window-seconds:3600}") // 1 hour
    private long registerWindowSeconds = 3600;

    @Value("${ratelimit.message.max-messages:30}")
    private int messageMaxMessages = 30;

    @Value("${ratelimit.message.window-seconds:60}") // 1 min
    private long messageWindowSeconds = 60;

    private static class AttemptWindow {
        int count;
        Instant resetTime;

        AttemptWindow(Instant resetTime) {
            this.count = 1;
            this.resetTime = resetTime;
        }
    }

    private final Map<String, AttemptWindow> loginAttempts = new ConcurrentHashMap<>();
    private final Map<String, AttemptWindow> registerAttempts = new ConcurrentHashMap<>();
    private final Map<String, AttemptWindow> messageAttempts = new ConcurrentHashMap<>();

    private boolean isRateLimited(Map<String, AttemptWindow> tracker, String key, int maxAllowed, long windowSeconds) {
        if (key == null || key.isBlank()) {
            return false;
        }
        Instant now = Instant.now();
        AttemptWindow window = tracker.compute(key, (k, existing) -> {
            if (existing == null || now.isAfter(existing.resetTime)) {
                return new AttemptWindow(now.plusSeconds(windowSeconds));
            }
            existing.count++;
            return existing;
        });

        // Periodic cleanup of expired entries if map grows
        if (tracker.size() > 5000) {
            tracker.entrySet().removeIf(e -> now.isAfter(e.getValue().resetTime));
        }

        return window.count > maxAllowed;
    }

    public boolean isLoginRateLimited(String clientIp, String email) {
        String key = (clientIp != null ? clientIp : "") + ":" + (email != null ? email.trim().toLowerCase() : "");
        return isRateLimited(loginAttempts, key, loginMaxAttempts, loginWindowSeconds);
    }

    public void recordSuccessfulLogin(String clientIp, String email) {
        String key = (clientIp != null ? clientIp : "") + ":" + (email != null ? email.trim().toLowerCase() : "");
        loginAttempts.remove(key);
    }

    public boolean isRegisterRateLimited(String clientIp) {
        return isRateLimited(registerAttempts, clientIp != null ? clientIp : "unknown", registerMaxAttempts, registerWindowSeconds);
    }

    public boolean isMessageRateLimited(Long senderId, String clientIp) {
        String key = (senderId != null ? senderId.toString() : "") + ":" + (clientIp != null ? clientIp : "unknown");
        return isRateLimited(messageAttempts, key, messageMaxMessages, messageWindowSeconds);
    }

    public void clearAllForTesting() {
        loginAttempts.clear();
        registerAttempts.clear();
        messageAttempts.clear();
    }
}
