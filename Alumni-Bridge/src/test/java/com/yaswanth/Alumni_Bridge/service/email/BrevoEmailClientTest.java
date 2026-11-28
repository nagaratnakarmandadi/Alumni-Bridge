package com.yaswanth.Alumni_Bridge.service.email;

import com.yaswanth.Alumni_Bridge.entity.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.*;
import static org.springframework.test.web.client.response.MockRestResponseCreators.*;

public class BrevoEmailClientTest {

    private static final String BREVO_API_URL = "https://api.brevo.com/v3/smtp/email";
    private static final String API_KEY = "test-api-key-12345";
    private static final String SENDER_EMAIL = "noreply@alumnibridge.com";
    private static final String SENDER_NAME = "AlumniBridge";

    private MockRestServiceServer mockServer;
    private BrevoEmailClient brevoClient;
    private User testUser;

    @BeforeEach
    void setUp() {
        RestClient.Builder restClientBuilder = RestClient.builder();
        this.mockServer = MockRestServiceServer.bindTo(restClientBuilder).build();
        RestClient restClient = restClientBuilder.baseUrl(BREVO_API_URL).build();

        this.brevoClient = new BrevoEmailClient(restClient, API_KEY, SENDER_EMAIL, SENDER_NAME);

        this.testUser = new User();
        this.testUser.setId(1L);
        this.testUser.setName("Alice Johnson");
        this.testUser.setEmail("alice@example.com");
    }

    @Test
    @DisplayName("sendTransactionalEmail succeeds with HTTP 201 Created")
    void testSendEmailSuccess_201Created() {
        mockServer.expect(requestTo(BREVO_API_URL))
                .andExpect(method(HttpMethod.POST))
                .andExpect(header("api-key", API_KEY))
                .andExpect(header("Content-Type", MediaType.APPLICATION_JSON_VALUE))
                .andExpect(header("Accept", MediaType.APPLICATION_JSON_VALUE))
                .andExpect(jsonPath("$.sender.email").value(SENDER_EMAIL))
                .andExpect(jsonPath("$.sender.name").value(SENDER_NAME))
                .andExpect(jsonPath("$.to[0].email").value("alice@example.com"))
                .andExpect(jsonPath("$.to[0].name").value("Alice Johnson"))
                .andExpect(jsonPath("$.subject").value("Test Subject"))
                .andExpect(jsonPath("$.htmlContent").value("<p>Hello</p>"))
                .andExpect(jsonPath("$.textContent").value("Hello"))
                .andRespond(withStatus(HttpStatus.CREATED)
                        .contentType(MediaType.APPLICATION_JSON)
                        .body("{\"messageId\":\"<20261128120000.12345@smtp-relay.brevo.com>\"}"));

        String response = brevoClient.sendTransactionalEmail(
                "alice@example.com", "Alice Johnson", "Test Subject", "<p>Hello</p>", "Hello");

        assertNotNull(response);
        assertTrue(response.contains("messageId"));
        mockServer.verify();
    }

    @Test
    @DisplayName("sendTransactionalEmail handles 401 Unauthorized (Invalid API Key)")
    void testSendEmailUnauthorized_401() {
        mockServer.expect(requestTo(BREVO_API_URL))
                .andExpect(method(HttpMethod.POST))
                .andRespond(withStatus(HttpStatus.UNAUTHORIZED)
                        .contentType(MediaType.APPLICATION_JSON)
                        .body("{\"code\":\"unauthorized\",\"message\":\"Key not found\"}"));

        EmailDeliveryException ex = assertThrows(EmailDeliveryException.class, () ->
                brevoClient.sendTransactionalEmail("alice@example.com", "Alice", "Sub", "<p>Hi</p>", "Hi"));

        assertTrue(ex.getMessage().contains("401 Unauthorized"));
        mockServer.verify();
    }

    @Test
    @DisplayName("sendTransactionalEmail handles 403 Forbidden (Account Suspended or Blocked)")
    void testSendEmailForbidden_403() {
        mockServer.expect(requestTo(BREVO_API_URL))
                .andExpect(method(HttpMethod.POST))
                .andRespond(withStatus(HttpStatus.FORBIDDEN)
                        .contentType(MediaType.APPLICATION_JSON)
                        .body("{\"code\":\"forbidden\",\"message\":\"Account suspended\"}"));

        EmailDeliveryException ex = assertThrows(EmailDeliveryException.class, () ->
                brevoClient.sendTransactionalEmail("alice@example.com", "Alice", "Sub", "<p>Hi</p>", "Hi"));

        assertTrue(ex.getMessage().contains("403 Forbidden"));
        mockServer.verify();
    }

    @Test
    @DisplayName("sendTransactionalEmail handles 429 Rate Limit Exceeded")
    void testSendEmailRateLimit_429() {
        mockServer.expect(requestTo(BREVO_API_URL))
                .andExpect(method(HttpMethod.POST))
                .andRespond(withStatus(HttpStatus.TOO_MANY_REQUESTS)
                        .contentType(MediaType.APPLICATION_JSON)
                        .body("{\"code\":\"rate_limit_exceeded\",\"message\":\"Too many calls\"}"));

        EmailDeliveryException ex = assertThrows(EmailDeliveryException.class, () ->
                brevoClient.sendTransactionalEmail("alice@example.com", "Alice", "Sub", "<p>Hi</p>", "Hi"));

        assertTrue(ex.getMessage().contains("429"));
        mockServer.verify();
    }

    @Test
    @DisplayName("sendTransactionalEmail handles 400 Bad Request")
    void testSendEmailBadRequest_400() {
        mockServer.expect(requestTo(BREVO_API_URL))
                .andExpect(method(HttpMethod.POST))
                .andRespond(withStatus(HttpStatus.BAD_REQUEST)
                        .contentType(MediaType.APPLICATION_JSON)
                        .body("{\"code\":\"invalid_parameter\",\"message\":\"Invalid email address\"}"));

        EmailDeliveryException ex = assertThrows(EmailDeliveryException.class, () ->
                brevoClient.sendTransactionalEmail("invalid-email", "Alice", "Sub", "<p>Hi</p>", "Hi"));

        assertTrue(ex.getMessage().contains("400"));
        mockServer.verify();
    }

    @Test
    @DisplayName("sendTransactionalEmail handles 500 Internal Server Error")
    void testSendEmailServerError_500() {
        mockServer.expect(requestTo(BREVO_API_URL))
                .andExpect(method(HttpMethod.POST))
                .andRespond(withServerError()
                        .contentType(MediaType.APPLICATION_JSON)
                        .body("{\"code\":\"server_error\",\"message\":\"Internal server error\"}"));

        EmailDeliveryException ex = assertThrows(EmailDeliveryException.class, () ->
                brevoClient.sendTransactionalEmail("alice@example.com", "Alice", "Sub", "<p>Hi</p>", "Hi"));

        assertTrue(ex.getMessage().contains("500"));
        mockServer.verify();
    }

    @Test
    @DisplayName("sendTransactionalEmail throws immediately when API key is blank or null")
    void testSendEmailWithoutApiKey_ThrowsException() {
        brevoClient.setApiKey("");

        EmailDeliveryException ex = assertThrows(EmailDeliveryException.class, () ->
                brevoClient.sendTransactionalEmail("alice@example.com", "Alice", "Sub", "<p>Hi</p>", "Hi"));

        assertTrue(ex.getMessage().contains("Brevo API key is not configured"));
        assertFalse(brevoClient.isConfigured());
    }

    @Test
    @DisplayName("sendVerificationEmail creates appropriate HTML and plain text template")
    void testSendVerificationEmail_Format() {
        mockServer.expect(requestTo(BREVO_API_URL))
                .andExpect(method(HttpMethod.POST))
                .andExpect(jsonPath("$.subject").value("Verify Your AlumniBridge Account"))
                .andExpect(jsonPath("$.to[0].email").value("alice@example.com"))
                .andExpect(jsonPath("$.htmlContent").value(org.hamcrest.Matchers.containsString("https://alumnibridge.com/verify-email?token=xyz789")))
                .andExpect(jsonPath("$.textContent").value(org.hamcrest.Matchers.containsString("https://alumnibridge.com/verify-email?token=xyz789")))
                .andRespond(withStatus(HttpStatus.CREATED)
                        .contentType(MediaType.APPLICATION_JSON)
                        .body("{\"messageId\":\"<verify.msg.1@brevo.com>\"}"));

        String response = brevoClient.sendVerificationEmail(testUser, "https://alumnibridge.com/verify-email?token=xyz789");

        assertNotNull(response);
        mockServer.verify();
    }

    @Test
    @DisplayName("sendPasswordResetEmail creates appropriate HTML and plain text template")
    void testSendPasswordResetEmail_Format() {
        mockServer.expect(requestTo(BREVO_API_URL))
                .andExpect(method(HttpMethod.POST))
                .andExpect(jsonPath("$.subject").value("Reset Your AlumniBridge Password"))
                .andExpect(jsonPath("$.to[0].email").value("alice@example.com"))
                .andExpect(jsonPath("$.htmlContent").value(org.hamcrest.Matchers.containsString("https://alumnibridge.com/reset-password?token=reset123")))
                .andExpect(jsonPath("$.htmlContent").value(org.hamcrest.Matchers.containsString("15 minutes")))
                .andExpect(jsonPath("$.textContent").value(org.hamcrest.Matchers.containsString("https://alumnibridge.com/reset-password?token=reset123")))
                .andRespond(withStatus(HttpStatus.CREATED)
                        .contentType(MediaType.APPLICATION_JSON)
                        .body("{\"messageId\":\"<reset.msg.1@brevo.com>\"}"));

        String response = brevoClient.sendPasswordResetEmail(testUser, "https://alumnibridge.com/reset-password?token=reset123");

        assertNotNull(response);
        mockServer.verify();
    }
}
