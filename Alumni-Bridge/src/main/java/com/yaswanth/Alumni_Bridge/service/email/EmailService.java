package com.yaswanth.Alumni_Bridge.service.email;

import com.yaswanth.Alumni_Bridge.entity.User;

public interface EmailService {

    /**
     * Sends an email verification link to a newly registered user.
     *
     * @param user the recipient user
     * @param token the single-use verification token
     * @param baseUrl the application base URL (e.g. http://localhost:8127 or HTTPS production domain)
     */
    void sendVerificationEmail(User user, String token, String baseUrl);

    /**
     * Sends a password reset link to a user.
     *
     * @param user the recipient user
     * @param token the single-use reset token
     * @param baseUrl the application base URL
     */
    void sendPasswordResetEmail(User user, String token, String baseUrl);
}
