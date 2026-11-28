package com.yaswanth.Alumni_Bridge.service;

import com.yaswanth.Alumni_Bridge.entity.EmailVerificationToken;
import com.yaswanth.Alumni_Bridge.entity.PasswordResetToken;
import com.yaswanth.Alumni_Bridge.entity.User;
import com.yaswanth.Alumni_Bridge.repository.EmailVerificationTokenRepository;
import com.yaswanth.Alumni_Bridge.repository.PasswordResetTokenRepository;
import com.yaswanth.Alumni_Bridge.repository.UserRepository;
import com.yaswanth.Alumni_Bridge.service.email.EmailService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Optional;
import java.util.UUID;

@Service
public class AccountRecoveryService {

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordResetTokenRepository resetTokenRepo;

    @Autowired
    private EmailVerificationTokenRepository verifyTokenRepo;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private EmailService emailService;

    @Transactional
    public void initiatePasswordReset(String email, String baseUrl) {
        if (email == null || email.trim().isEmpty()) {
            return;
        }

        User user = userRepository.findByEmail(email.trim().toLowerCase());
        if (user == null) {
            // Neutral response to avoid email enumeration
            return;
        }

        resetTokenRepo.deleteByUser(user);

        PasswordResetToken resetToken = new PasswordResetToken();
        resetToken.setToken(UUID.randomUUID().toString());
        resetToken.setUser(user);
        resetToken.setExpiryDate(Instant.now().plus(15, ChronoUnit.MINUTES));
        resetToken.setUsed(false);
        resetTokenRepo.save(resetToken);

        emailService.sendPasswordResetEmail(user, resetToken.getToken(), baseUrl);
    }

    public PasswordResetToken validateResetToken(String token) {
        if (token == null || token.isBlank()) {
            return null;
        }

        Optional<PasswordResetToken> opt = resetTokenRepo.findByToken(token);
        if (opt.isEmpty()) {
            return null;
        }

        PasswordResetToken resetToken = opt.get();
        if (Boolean.TRUE.equals(resetToken.getUsed()) || resetToken.isExpired()) {
            return null;
        }

        return resetToken;
    }

    @Transactional
    public boolean resetPassword(String token, String newRawPassword) {
        PasswordResetToken resetToken = validateResetToken(token);
        if (resetToken == null) {
            return false;
        }

        if (newRawPassword == null || newRawPassword.trim().length() < 4) {
            return false;
        }

        User user = resetToken.getUser();
        user.setPassword(passwordEncoder.encode(newRawPassword));
        userRepository.save(user);

        resetToken.setUsed(true);
        resetTokenRepo.save(resetToken);

        return true;
    }

    @Transactional
    public void initiateEmailVerification(User user, String baseUrl) {
        verifyTokenRepo.deleteByUser(user);

        EmailVerificationToken token = new EmailVerificationToken();
        token.setToken(UUID.randomUUID().toString());
        token.setUser(user);
        token.setExpiryDate(Instant.now().plus(24, ChronoUnit.HOURS));
        token.setUsed(false);
        verifyTokenRepo.save(token);

        emailService.sendVerificationEmail(user, token.getToken(), baseUrl);
    }

    @Transactional
    public boolean verifyEmail(String token) {
        if (token == null || token.isBlank()) {
            return false;
        }

        Optional<EmailVerificationToken> opt = verifyTokenRepo.findByToken(token);
        if (opt.isEmpty()) {
            return false;
        }

        EmailVerificationToken verifyToken = opt.get();
        if (Boolean.TRUE.equals(verifyToken.getUsed()) || verifyToken.isExpired()) {
            return false;
        }

        User user = verifyToken.getUser();
        user.setEmailVerified(true);
        userRepository.save(user);

        verifyToken.setUsed(true);
        verifyTokenRepo.save(verifyToken);

        return true;
    }
}
