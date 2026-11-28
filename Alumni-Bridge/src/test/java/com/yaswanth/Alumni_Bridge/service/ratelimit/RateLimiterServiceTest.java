package com.yaswanth.Alumni_Bridge.service.ratelimit;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

public class RateLimiterServiceTest {

    private RateLimiterService rateLimiterService;

    @BeforeEach
    void setUp() {
        rateLimiterService = new RateLimiterService();
        rateLimiterService.clearAllForTesting();
    }

    @Test
    @DisplayName("Login allows up to 5 attempts then blocks 6th")
    void testLoginRateLimiting() {
        String ip = "192.168.1.100";
        String email = "victim@example.com";

        // First 5 attempts allowed
        for (int i = 1; i <= 5; i++) {
            assertFalse(rateLimiterService.isLoginRateLimited(ip, email), "Attempt " + i + " should not be limited");
        }

        // 6th attempt is blocked
        assertTrue(rateLimiterService.isLoginRateLimited(ip, email), "6th attempt should be blocked");

        // Successful login resets tracker
        rateLimiterService.recordSuccessfulLogin(ip, email);
        assertFalse(rateLimiterService.isLoginRateLimited(ip, email), "Should be unblocked after successful login");
    }

    @Test
    @DisplayName("Registration allows up to 10 attempts then blocks 11th")
    void testRegisterRateLimiting() {
        String ip = "10.0.0.50";

        for (int i = 1; i <= 10; i++) {
            assertFalse(rateLimiterService.isRegisterRateLimited(ip), "Registration attempt " + i + " should not be limited");
        }

        assertTrue(rateLimiterService.isRegisterRateLimited(ip), "11th registration attempt should be blocked");
    }

    @Test
    @DisplayName("Messaging allows up to 30 messages per minute then throttles")
    void testMessageRateLimiting() {
        Long userId = 42L;
        String ip = "172.16.0.1";

        for (int i = 1; i <= 30; i++) {
            assertFalse(rateLimiterService.isMessageRateLimited(userId, ip), "Message " + i + " should not be throttled");
        }

        assertTrue(rateLimiterService.isMessageRateLimited(userId, ip), "31st message within 1 minute should be throttled");
    }
}
