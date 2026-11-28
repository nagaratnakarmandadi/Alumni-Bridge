package com.yaswanth.Alumni_Bridge.repository;

import com.yaswanth.Alumni_Bridge.entity.PasswordResetToken;
import com.yaswanth.Alumni_Bridge.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface PasswordResetTokenRepository extends JpaRepository<PasswordResetToken, Long> {
    Optional<PasswordResetToken> findByToken(String token);
    void deleteByUser(User user);
}
