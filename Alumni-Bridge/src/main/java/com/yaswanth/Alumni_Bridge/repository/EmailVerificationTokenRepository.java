package com.yaswanth.Alumni_Bridge.repository;

import com.yaswanth.Alumni_Bridge.entity.EmailVerificationToken;
import com.yaswanth.Alumni_Bridge.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface EmailVerificationTokenRepository extends JpaRepository<EmailVerificationToken, Long> {
    Optional<EmailVerificationToken> findByToken(String token);
    void deleteByUser(User user);
}
