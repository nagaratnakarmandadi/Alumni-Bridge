package com.yaswanth.Alumni_Bridge.service.email;

import com.yaswanth.Alumni_Bridge.entity.User;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Service
public class EmailServiceImpl implements EmailService {

    private static final Logger log = LoggerFactory.getLogger(EmailServiceImpl.class);

    private final BrevoEmailClient brevoEmailClient;
    private final boolean isSecureProduction;

    @Autowired
    public EmailServiceImpl(BrevoEmailClient brevoEmailClient,
                            @Value("${SESSION_COOKIE_SECURE:false}") boolean isSecureProduction) {
        this.brevoEmailClient = brevoEmailClient;
        this.isSecureProduction = isSecureProduction;
    }

    @Override
    public void sendVerificationEmail(User user, String token, String baseUrl) {
        String verificationUrl = baseUrl + "/verify-email?token=" + token;

        if (brevoEmailClient != null && brevoEmailClient.isConfigured()) {
            try {
                brevoEmailClient.sendVerificationEmail(user, verificationUrl);
                log.info("[EMAIL SERVICE] Verification email successfully sent to {}", user.getEmail());
                return;
            } catch (EmailDeliveryException e) {
                log.error("[EMAIL SERVICE] Failed to deliver verification email to {}: {}", user.getEmail(), e.getMessage());
                throw e;
            } catch (Exception e) {
                log.error("[EMAIL SERVICE] Unexpected error sending verification email to {}: {}", user.getEmail(), e.getMessage());
                throw new EmailDeliveryException("Unexpected verification email delivery failure: " + e.getMessage(), e);
            }
        }

        // Brevo API Key not configured
        if (isSecureProduction) {
            // NEVER log secret tokens or reset links in production!
            log.warn("[EMAIL SERVICE] Production Brevo API key is not configured. Verification email skipped for user ID: {}", user.getId());
            throw new EmailDeliveryException("Brevo API key is not configured in production environment.");
        } else {
            // Development mode only: log link to console for local testing
            log.info("[EMAIL SERVICE - DEV ONLY] To: {} | Verification Link: {}", user.getEmail(), verificationUrl);
        }
    }

    @Override
    public void sendPasswordResetEmail(User user, String token, String baseUrl) {
        String resetUrl = baseUrl + "/reset-password?token=" + token;

        if (brevoEmailClient != null && brevoEmailClient.isConfigured()) {
            try {
                brevoEmailClient.sendPasswordResetEmail(user, resetUrl);
                log.info("[EMAIL SERVICE] Password reset email successfully sent to {}", user.getEmail());
                return;
            } catch (EmailDeliveryException e) {
                log.error("[EMAIL SERVICE] Failed to deliver password reset email to {}: {}", user.getEmail(), e.getMessage());
                throw e;
            } catch (Exception e) {
                log.error("[EMAIL SERVICE] Unexpected error sending password reset email to {}: {}", user.getEmail(), e.getMessage());
                throw new EmailDeliveryException("Unexpected password reset email delivery failure: " + e.getMessage(), e);
            }
        }

        // Brevo API Key not configured
        if (isSecureProduction) {
            // NEVER log secret tokens or reset links in production!
            log.warn("[EMAIL SERVICE] Production Brevo API key is not configured. Password reset email skipped for user ID: {}", user.getId());
            throw new EmailDeliveryException("Brevo API key is not configured in production environment.");
        } else {
            // Development mode only: log link to console for local testing
            log.info("[EMAIL SERVICE - DEV ONLY] To: {} | Password Reset Link: {}", user.getEmail(), resetUrl);
        }
    }
}
