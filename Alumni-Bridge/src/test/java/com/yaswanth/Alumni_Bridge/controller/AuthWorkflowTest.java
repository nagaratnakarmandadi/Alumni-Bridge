package com.yaswanth.Alumni_Bridge.controller;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
public class AuthWorkflowTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    @DisplayName("GET /forgot-password displays forgot password form")
    void testShowForgotPassword() throws Exception {
        mockMvc.perform(get("/forgot-password"))
                .andExpect(status().isOk())
                .andExpect(view().name("forgot-password"));
    }

    @Test
    @DisplayName("POST /forgot-password with valid email redirects with forgot_sent=true")
    void testSubmitForgotPassword() throws Exception {
        mockMvc.perform(post("/forgot-password")
                .with(csrf())
                .param("email", "anyone@example.com"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login?forgot_sent=true"));
    }

    @Test
    @DisplayName("GET /reset-password with invalid token redirects with invalid_token=true")
    void testResetPasswordInvalidToken() throws Exception {
        mockMvc.perform(get("/reset-password").param("token", "invalid-or-missing"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login?invalid_token=true"));
    }

    @Test
    @DisplayName("GET /verify-email with invalid token redirects with invalid_token=true")
    void testVerifyEmailInvalidToken() throws Exception {
        mockMvc.perform(get("/verify-email").param("token", "fake-token"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login?invalid_token=true"));
    }

    @Test
    @DisplayName("GET /login displays error banner for rate_limited")
    void testLoginDisplaysRateLimitedBanner() throws Exception {
        mockMvc.perform(get("/login").param("error", "rate_limited"))
                .andExpect(status().isOk())
                .andExpect(model().attributeExists("error"));
    }
}
