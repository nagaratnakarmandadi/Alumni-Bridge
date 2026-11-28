package com.yaswanth.Alumni_Bridge.service.email;

import com.yaswanth.Alumni_Bridge.entity.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class EmailServiceImplTest {

    @Mock
    private BrevoEmailClient brevoEmailClient;

    private User sampleUser;

    @BeforeEach
    void setUp() {
        sampleUser = new User();
        sampleUser.setId(42L);
        sampleUser.setName("Charlie Brown");
        sampleUser.setEmail("charlie@example.com");
    }

    @Test
    @DisplayName("Development mode: No Brevo API key logs link to console without throwing exception")
    void testSendVerificationEmail_DevMode_NoApiKey_LogsWithoutThrowing() {
        when(brevoEmailClient.isConfigured()).thenReturn(false);

        EmailServiceImpl service = new EmailServiceImpl(brevoEmailClient, false);

        assertDoesNotThrow(() -> service.sendVerificationEmail(sampleUser, "token-abc-123", "http://localhost:8127"));
        verify(brevoEmailClient, never()).sendVerificationEmail(any(), any());
    }

    @Test
    @DisplayName("Production mode: No Brevo API key throws EmailDeliveryException without logging secrets")
    void testSendVerificationEmail_ProdMode_NoApiKey_ThrowsException() {
        when(brevoEmailClient.isConfigured()).thenReturn(false);

        EmailServiceImpl service = new EmailServiceImpl(brevoEmailClient, true);

        EmailDeliveryException ex = assertThrows(EmailDeliveryException.class, () ->
                service.sendVerificationEmail(sampleUser, "token-abc-123", "https://alumnibridge.com"));

        assertTrue(ex.getMessage().contains("Brevo API key is not configured"));
        verify(brevoEmailClient, never()).sendVerificationEmail(any(), any());
    }

    @Test
    @DisplayName("Development mode: Password reset without API key logs link to console without throwing exception")
    void testSendPasswordResetEmail_DevMode_NoApiKey_LogsWithoutThrowing() {
        when(brevoEmailClient.isConfigured()).thenReturn(false);

        EmailServiceImpl service = new EmailServiceImpl(brevoEmailClient, false);

        assertDoesNotThrow(() -> service.sendPasswordResetEmail(sampleUser, "reset-token-456", "http://localhost:8127"));
        verify(brevoEmailClient, never()).sendPasswordResetEmail(any(), any());
    }

    @Test
    @DisplayName("Production mode: Password reset without API key throws EmailDeliveryException")
    void testSendPasswordResetEmail_ProdMode_NoApiKey_ThrowsException() {
        when(brevoEmailClient.isConfigured()).thenReturn(false);

        EmailServiceImpl service = new EmailServiceImpl(brevoEmailClient, true);

        EmailDeliveryException ex = assertThrows(EmailDeliveryException.class, () ->
                service.sendPasswordResetEmail(sampleUser, "reset-token-456", "https://alumnibridge.com"));

        assertTrue(ex.getMessage().contains("Brevo API key is not configured"));
        verify(brevoEmailClient, never()).sendPasswordResetEmail(any(), any());
    }

    @Test
    @DisplayName("Brevo configured: Delegates verification email to BrevoEmailClient")
    void testSendVerificationEmail_BrevoConfigured_DelegatesSuccessfully() {
        when(brevoEmailClient.isConfigured()).thenReturn(true);
        when(brevoEmailClient.sendVerificationEmail(eq(sampleUser), anyString())).thenReturn("{\"messageId\":\"123\"}");

        EmailServiceImpl service = new EmailServiceImpl(brevoEmailClient, true);

        assertDoesNotThrow(() -> service.sendVerificationEmail(sampleUser, "tok-789", "https://alumnibridge.com"));
        verify(brevoEmailClient, times(1)).sendVerificationEmail(sampleUser, "https://alumnibridge.com/verify-email?token=tok-789");
    }

    @Test
    @DisplayName("Brevo configured: Delegates password reset email to BrevoEmailClient")
    void testSendPasswordResetEmail_BrevoConfigured_DelegatesSuccessfully() {
        when(brevoEmailClient.isConfigured()).thenReturn(true);
        when(brevoEmailClient.sendPasswordResetEmail(eq(sampleUser), anyString())).thenReturn("{\"messageId\":\"456\"}");

        EmailServiceImpl service = new EmailServiceImpl(brevoEmailClient, true);

        assertDoesNotThrow(() -> service.sendPasswordResetEmail(sampleUser, "reset-789", "https://alumnibridge.com"));
        verify(brevoEmailClient, times(1)).sendPasswordResetEmail(sampleUser, "https://alumnibridge.com/reset-password?token=reset-789");
    }

    @Test
    @DisplayName("Brevo configured: Rethrows EmailDeliveryException when Brevo API call fails")
    void testSendPasswordResetEmail_BrevoThrows_RethrowsEmailDeliveryException() {
        when(brevoEmailClient.isConfigured()).thenReturn(true);
        doThrow(new EmailDeliveryException("Brevo 401 Unauthorized"))
                .when(brevoEmailClient).sendPasswordResetEmail(any(), any());

        EmailServiceImpl service = new EmailServiceImpl(brevoEmailClient, true);

        EmailDeliveryException ex = assertThrows(EmailDeliveryException.class, () ->
                service.sendPasswordResetEmail(sampleUser, "reset-789", "https://alumnibridge.com"));

        assertTrue(ex.getMessage().contains("Brevo 401 Unauthorized"));
    }
}
