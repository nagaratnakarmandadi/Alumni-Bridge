package com.yaswanth.Alumni_Bridge.service.email;

import com.yaswanth.Alumni_Bridge.entity.User;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;

import java.time.Duration;
import java.util.List;
import java.util.Map;

@Component
public class BrevoEmailClient {

    private static final Logger log = LoggerFactory.getLogger(BrevoEmailClient.class);

    private final RestClient restClient;
    private String apiKey;
    private String senderEmail;
    private String senderName;

    @Autowired
    public BrevoEmailClient(RestClient.Builder restClientBuilder,
                            @Value("${brevo.api.url:https://api.brevo.com/v3/smtp/email}") String apiUrl,
                            @Value("${brevo.api.key:}") String apiKey,
                            @Value("${brevo.sender.email:noreply@alumnibridge.com}") String senderEmail,
                            @Value("${brevo.sender.name:AlumniBridge}") String senderName) {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(Duration.ofSeconds(10));
        factory.setReadTimeout(Duration.ofSeconds(10));

        this.restClient = restClientBuilder
                .baseUrl(apiUrl)
                .requestFactory(factory)
                .build();
        this.apiKey = apiKey;
        this.senderEmail = senderEmail;
        this.senderName = senderName;
    }

    // Constructor for testing with pre-built RestClient
    public BrevoEmailClient(RestClient restClient, String apiKey, String senderEmail, String senderName) {
        this.restClient = restClient;
        this.apiKey = apiKey;
        this.senderEmail = senderEmail;
        this.senderName = senderName;
    }

    public boolean isConfigured() {
        return apiKey != null && !apiKey.trim().isEmpty();
    }

    public String getApiKey() {
        return apiKey;
    }

    public void setApiKey(String apiKey) {
        this.apiKey = apiKey;
    }

    public String getSenderEmail() {
        return senderEmail;
    }

    public void setSenderEmail(String senderEmail) {
        this.senderEmail = senderEmail;
    }

    public String getSenderName() {
        return senderName;
    }

    public void setSenderName(String senderName) {
        this.senderName = senderName;
    }

    public String sendVerificationEmail(User user, String verificationUrl) {
        String subject = "Verify Your AlumniBridge Account";
        String htmlContent = buildVerificationHtml(user.getName(), verificationUrl);
        String textContent = "Hello " + user.getName() + ",\n\n"
                + "Welcome to AlumniBridge! Please click the link below to verify your email address:\n"
                + verificationUrl + "\n\n"
                + "Best regards,\nAlumniBridge Team";

        return sendTransactionalEmail(user.getEmail(), user.getName(), subject, htmlContent, textContent);
    }

    public String sendPasswordResetEmail(User user, String resetUrl) {
        String subject = "Reset Your AlumniBridge Password";
        String htmlContent = buildPasswordResetHtml(user.getName(), resetUrl);
        String textContent = "Hello " + user.getName() + ",\n\n"
                + "We received a request to reset your AlumniBridge password.\n"
                + "Please click the link below to set a new password (valid for 15 minutes):\n"
                + resetUrl + "\n\n"
                + "If you did not request this change, please ignore this email.\n\n"
                + "Best regards,\nAlumniBridge Team";

        return sendTransactionalEmail(user.getEmail(), user.getName(), subject, htmlContent, textContent);
    }

    public String sendTransactionalEmail(String recipientEmail, String recipientName, String subject, String htmlContent, String textContent) {
        if (apiKey == null || apiKey.trim().isEmpty()) {
            throw new EmailDeliveryException("Brevo API key is not configured.");
        }

        String effectiveSenderEmail = (senderEmail != null && !senderEmail.isBlank()) ? senderEmail : "noreply@alumnibridge.com";
        String effectiveSenderName = (senderName != null && !senderName.isBlank()) ? senderName : "AlumniBridge";
        String effectiveRecipientName = (recipientName != null && !recipientName.isBlank()) ? recipientName : recipientEmail;

        Map<String, Object> payload = Map.of(
                "sender", Map.of("name", effectiveSenderName, "email", effectiveSenderEmail),
                "to", List.of(Map.of("email", recipientEmail, "name", effectiveRecipientName)),
                "subject", subject,
                "htmlContent", htmlContent,
                "textContent", textContent
        );

        try {
            String response = restClient.post()
                    .header("api-key", apiKey)
                    .header(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE)
                    .header(HttpHeaders.ACCEPT, MediaType.APPLICATION_JSON_VALUE)
                    .body(payload)
                    .retrieve()
                    .onStatus(HttpStatusCode::is4xxClientError, (req, resp) -> {
                        String body = new String(resp.getBody().readAllBytes());
                        int statusCode = resp.getStatusCode().value();
                        if (statusCode == 401) {
                            log.error("[BREVO API] 401 Unauthorized: Invalid or missing Brevo API key.");
                            throw new EmailDeliveryException("Brevo API Authentication failed (401 Unauthorized). Check BREVO_API_KEY.");
                        } else if (statusCode == 403) {
                            log.error("[BREVO API] 403 Forbidden: Account suspended, IP blocked, or feature not authorized.");
                            throw new EmailDeliveryException("Brevo API access forbidden (403 Forbidden).");
                        } else if (statusCode == 429) {
                            log.error("[BREVO API] 429 Rate Limit Exceeded.");
                            throw new EmailDeliveryException("Brevo transactional email rate limit exceeded (429).");
                        } else {
                            log.error("[BREVO API] Client Error {}: {}", statusCode, body);
                            throw new EmailDeliveryException("Brevo rejected email request (" + statusCode + "): " + body);
                        }
                    })
                    .onStatus(HttpStatusCode::is5xxServerError, (req, resp) -> {
                        String body = new String(resp.getBody().readAllBytes());
                        log.error("[BREVO API] Server Error {}: {}", resp.getStatusCode().value(), body);
                        throw new EmailDeliveryException("Brevo server error (" + resp.getStatusCode().value() + "): " + body);
                    })
                    .body(String.class);

            log.info("[BREVO API] Successfully delivered transactional email to {}", recipientEmail);
            return response;
        } catch (EmailDeliveryException e) {
            throw e;
        } catch (ResourceAccessException e) {
            log.error("[BREVO API] Network/Timeout error connecting to Brevo: {}", e.getMessage());
            throw new EmailDeliveryException("Network timeout communicating with Brevo email API.", e);
        } catch (Exception e) {
            log.error("[BREVO API] Unexpected error communicating with Brevo: {}", e.getMessage());
            throw new EmailDeliveryException("Unexpected failure delivering email via Brevo: " + e.getMessage(), e);
        }
    }

    private String buildVerificationHtml(String name, String verificationUrl) {
        return "<!DOCTYPE html>"
                + "<html><head><meta charset='UTF-8'></head>"
                + "<body style='font-family: Arial, sans-serif; background-color: #f8fafc; padding: 20px;'>"
                + "<div style='max-width: 550px; margin: 0 auto; background-color: #ffffff; border-radius: 8px; padding: 30px; border: 1px solid #e2e8f0;'>"
                + "<h2 style='color: #0d6efd; margin-top: 0;'>🎓 AlumniBridge</h2>"
                + "<p>Hello <strong>" + (name != null ? name : "Student/Alumnus") + "</strong>,</p>"
                + "<p>Thank you for joining AlumniBridge! Please confirm your email address by clicking the button below:</p>"
                + "<div style='text-align: center; margin: 30px 0;'>"
                + "<a href='" + verificationUrl + "' style='background-color: #0d6efd; color: #ffffff; padding: 12px 24px; text-decoration: none; border-radius: 6px; font-weight: bold; display: inline-block;'>Verify My Account</a>"
                + "</div>"
                + "<p style='color: #64748b; font-size: 13px;'>If the button doesn't work, copy and paste this link into your browser:<br>"
                + "<a href='" + verificationUrl + "' style='color: #0d6efd;'>" + verificationUrl + "</a></p>"
                + "<hr style='border: none; border-top: 1px solid #e2e8f0; margin: 25px 0;'>"
                + "<p style='color: #94a3b8; font-size: 12px; margin-bottom: 0;'>AlumniBridge — Connecting Students, Alumni & Opportunities</p>"
                + "</div></body></html>";
    }

    private String buildPasswordResetHtml(String name, String resetUrl) {
        return "<!DOCTYPE html>"
                + "<html><head><meta charset='UTF-8'></head>"
                + "<body style='font-family: Arial, sans-serif; background-color: #f8fafc; padding: 20px;'>"
                + "<div style='max-width: 550px; margin: 0 auto; background-color: #ffffff; border-radius: 8px; padding: 30px; border: 1px solid #e2e8f0;'>"
                + "<h2 style='color: #0d6efd; margin-top: 0;'>🎓 AlumniBridge</h2>"
                + "<p>Hello <strong>" + (name != null ? name : "User") + "</strong>,</p>"
                + "<p>We received a request to reset your AlumniBridge password. Click the button below to choose a new password:</p>"
                + "<div style='text-align: center; margin: 30px 0;'>"
                + "<a href='" + resetUrl + "' style='background-color: #dc3545; color: #ffffff; padding: 12px 24px; text-decoration: none; border-radius: 6px; font-weight: bold; display: inline-block;'>Reset Password</a>"
                + "</div>"
                + "<p style='color: #475569; font-size: 13px;'><strong>Note:</strong> This link expires in 15 minutes and can only be used once.</p>"
                + "<p style='color: #64748b; font-size: 13px;'>If you did not request a password reset, you can safely ignore this email.</p>"
                + "<hr style='border: none; border-top: 1px solid #e2e8f0; margin: 25px 0;'>"
                + "<p style='color: #94a3b8; font-size: 12px; margin-bottom: 0;'>AlumniBridge Security Team</p>"
                + "</div></body></html>";
    }
}
