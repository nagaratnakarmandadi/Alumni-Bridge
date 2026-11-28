package com.yaswanth.Alumni_Bridge.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import com.yaswanth.Alumni_Bridge.entity.EmailVerificationToken;
import com.yaswanth.Alumni_Bridge.entity.PasswordResetToken;
import com.yaswanth.Alumni_Bridge.entity.User;
import com.yaswanth.Alumni_Bridge.repository.EmailVerificationTokenRepository;
import com.yaswanth.Alumni_Bridge.repository.PasswordResetTokenRepository;
import com.yaswanth.Alumni_Bridge.repository.UserRepository;
import com.yaswanth.Alumni_Bridge.service.email.EmailService;

@ExtendWith(MockitoExtension.class)
public class AccountRecoveryServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private PasswordResetTokenRepository resetTokenRepo;

    @Mock
    private EmailVerificationTokenRepository verifyTokenRepo;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private EmailService emailService;

    @InjectMocks
    private AccountRecoveryService recoveryService;

    private User sampleUser;

    @BeforeEach
    void setUp() {
        sampleUser = new User();
        sampleUser.setId(10L);
        sampleUser.setName("Bob Smith");
        sampleUser.setEmail("bob@example.com");
        sampleUser.setPassword("hashedOldPassword");
        sampleUser.setEmailVerified(false);
    }

    @Test
    @DisplayName("initiatePasswordReset sends email when user exists")
    void testInitiatePasswordResetSuccess() {
        when(userRepository.findByEmail("bob@example.com")).thenReturn(sampleUser);

        recoveryService.initiatePasswordReset("bob@example.com", "http://localhost:8127");

        verify(resetTokenRepo, times(1)).deleteByUser(sampleUser);
        verify(resetTokenRepo, times(1)).save(any(PasswordResetToken.class));
        verify(emailService, times(1)).sendPasswordResetEmail(eq(sampleUser), anyString(), eq("http://localhost:8127"));
    }

    @Test
    @DisplayName("initiatePasswordReset does not throw and does not send email if user does not exist")
    void testInitiatePasswordResetUnknownUser() {
        when(userRepository.findByEmail("unknown@example.com")).thenReturn(null);

        assertDoesNotThrow(() -> recoveryService.initiatePasswordReset("unknown@example.com", "http://localhost:8127"));

        verify(resetTokenRepo, never()).save(any(PasswordResetToken.class));
        verify(emailService, never()).sendPasswordResetEmail(any(), any(), any());
    }

    @Test
    @DisplayName("validateResetToken returns null if token expired or used")
    void testValidateResetTokenExpiredOrUsed() {
        PasswordResetToken expiredToken = new PasswordResetToken();
        expiredToken.setToken("expired-token");
        expiredToken.setUser(sampleUser);
        expiredToken.setExpiryDate(Instant.now().minus(10, ChronoUnit.MINUTES));
        expiredToken.setUsed(false);

        when(resetTokenRepo.findByToken("expired-token")).thenReturn(Optional.of(expiredToken));
        assertNull(recoveryService.validateResetToken("expired-token"));

        PasswordResetToken usedToken = new PasswordResetToken();
        usedToken.setToken("used-token");
        usedToken.setUser(sampleUser);
        usedToken.setExpiryDate(Instant.now().plus(10, ChronoUnit.MINUTES));
        usedToken.setUsed(true);

        when(resetTokenRepo.findByToken("used-token")).thenReturn(Optional.of(usedToken));
        assertNull(recoveryService.validateResetToken("used-token"));
    }

    @Test
    @DisplayName("resetPassword successfully updates password and marks token used")
    void testResetPasswordSuccess() {
        PasswordResetToken validToken = new PasswordResetToken();
        validToken.setToken("valid-token");
        validToken.setUser(sampleUser);
        validToken.setExpiryDate(Instant.now().plus(10, ChronoUnit.MINUTES));
        validToken.setUsed(false);

        when(resetTokenRepo.findByToken("valid-token")).thenReturn(Optional.of(validToken));
        when(passwordEncoder.encode("newPassword123")).thenReturn("encodedNewPassword");

        boolean result = recoveryService.resetPassword("valid-token", "newPassword123");

        assertTrue(result);
        assertEquals("encodedNewPassword", sampleUser.getPassword());
        assertTrue(validToken.getUsed());
        verify(userRepository, times(1)).save(sampleUser);
        verify(resetTokenRepo, times(1)).save(validToken);
    }

    @Test
    @DisplayName("verifyEmail successfully marks emailVerified = true")
    void testVerifyEmailSuccess() {
        EmailVerificationToken validToken = new EmailVerificationToken();
        validToken.setToken("verify-token");
        validToken.setUser(sampleUser);
        validToken.setExpiryDate(Instant.now().plus(1, ChronoUnit.DAYS));
        validToken.setUsed(false);

        when(verifyTokenRepo.findByToken("verify-token")).thenReturn(Optional.of(validToken));

        boolean result = recoveryService.verifyEmail("verify-token");

        assertTrue(result);
        assertTrue(sampleUser.getEmailVerified());
        assertTrue(validToken.getUsed());
        verify(userRepository, times(1)).save(sampleUser);
        verify(verifyTokenRepo, times(1)).save(validToken);
    }
}
