package com.yaswanth.Alumni_Bridge.service.email;

import com.yaswanth.Alumni_Bridge.entity.User;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

@Service
public class EmailServiceImpl implements EmailService {

    private static final Logger log = LoggerFactory.getLogger(EmailServiceImpl.class);

    @Autowired(required = false)
    private JavaMailSender mailSender;

    @Value("${spring.mail.host:}")
    private String mailHost;

    @Value("${spring.mail.username:}")
    private String mailFrom;

    @Value("${SESSION_COOKIE_SECURE:false}")
    private boolean isSecureProduction;

    @Override
    public void sendVerificationEmail(User user, String token, String baseUrl) {
        String verificationUrl = baseUrl + "/verify-email?token=" + token;

        if (isSmtpConfigured()) {
            try {
                SimpleMailMessage message = new SimpleMailMessage();
                String sender = (mailFrom != null && !mailFrom.isBlank()) ? mailFrom : "noreply@alumnibridge.com";
                message.setFrom(sender);
                message.setTo(user.getEmail());
                message.setSubject("Verify Your AlumniBridge Account");
                message.setText("Hello " + user.getName() + ",\n\n"
                        + "Welcome to AlumniBridge! Please click the link below to verify your email address:\n"
                        + verificationUrl + "\n\n"
                        + "Best regards,\nAlumniBridge Team");
                mailSender.send(message);
                log.info("[EMAIL SERVICE] Verification email successfully sent to {}", user.getEmail());
                return;
            } catch (Exception e) {
                log.error("[EMAIL SERVICE] Failed to send verification email to {}: {}", user.getEmail(), e.getMessage());
            }
        }

        // Fallback / SMTP unconfigured handling
        if (isSecureProduction) {
            // NEVER log secret tokens in production!
            log.warn("[EMAIL SERVICE] Production SMTP is not configured. Verification email skipped for user ID: {}", user.getId());
        } else {
            // Development mode only: log link to console for local testing
            log.info("[EMAIL SERVICE - DEV ONLY] To: {} | Verification Link: {}", user.getEmail(), verificationUrl);
        }
    }

    @Override
    public void sendPasswordResetEmail(User user, String token, String baseUrl) {
        String resetUrl = baseUrl + "/reset-password?token=" + token;

        if (isSmtpConfigured()) {
            try {
                SimpleMailMessage message = new SimpleMailMessage();
                String sender = (mailFrom != null && !mailFrom.isBlank()) ? mailFrom : "noreply@alumnibridge.com";
                message.setFrom(sender);
                message.setTo(user.getEmail());
                message.setSubject("Reset Your AlumniBridge Password");
                message.setText("Hello " + user.getName() + ",\n\n"
                        + "We received a request to reset your AlumniBridge password.\n"
                        + "Please click the link below to set a new password (valid for 15 minutes):\n"
                        + resetUrl + "\n\n"
                        + "If you did not request this change, please ignore this email.\n\n"
                        + "Best regards,\nAlumniBridge Team");
                mailSender.send(message);
                log.info("[EMAIL SERVICE] Password reset email successfully sent to {}", user.getEmail());
                return;
            } catch (Exception e) {
                log.error("[EMAIL SERVICE] Failed to send password reset email to {}: {}", user.getEmail(), e.getMessage());
            }
        }

        // Fallback / SMTP unconfigured handling
        if (isSecureProduction) {
            // NEVER log secret tokens in production!
            log.warn("[EMAIL SERVICE] Production SMTP is not configured. Password reset email skipped for user ID: {}", user.getId());
        } else {
            // Development mode only: log link to console for local testing
            log.info("[EMAIL SERVICE - DEV ONLY] To: {} | Password Reset Link: {}", user.getEmail(), resetUrl);
        }
    }

    private boolean isSmtpConfigured() {
        return mailSender != null && mailHost != null && !mailHost.trim().isEmpty();
    }
}
