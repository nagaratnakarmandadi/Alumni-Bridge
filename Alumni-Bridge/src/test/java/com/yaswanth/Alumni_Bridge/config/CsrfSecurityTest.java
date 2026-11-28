package com.yaswanth.Alumni_Bridge.config;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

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
public class CsrfSecurityTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    @DisplayName("GET requests succeed without CSRF token")
    void testGetRequestsDoNotRequireCsrf() throws Exception {
        mockMvc.perform(get("/"))
                .andExpect(status().isOk());

        mockMvc.perform(get("/login"))
                .andExpect(status().isOk());

        mockMvc.perform(get("/register"))
                .andExpect(status().isOk());
    }

    @Test
    @DisplayName("POST /login without CSRF token is rejected with 403 Forbidden")
    void testPostLoginWithoutCsrfRejected() throws Exception {
        mockMvc.perform(post("/login")
                .param("email", "test@example.com")
                .param("password", "secret"))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("POST /login with valid CSRF token is accepted (not 403)")
    void testPostLoginWithCsrfAccepted() throws Exception {
        mockMvc.perform(post("/login")
                .with(csrf())
                .param("email", "nonexistent@example.com")
                .param("password", "wrongpass"))
                .andExpect(status().is2xxSuccessful()); // Renders login page with error attribute
    }

    @Test
    @DisplayName("POST /register without CSRF token is rejected with 403 Forbidden")
    void testPostRegisterWithoutCsrfRejected() throws Exception {
        mockMvc.perform(post("/register")
                .param("name", "Test User")
                .param("email", "newuser@example.com")
                .param("password", "pass123")
                .param("role", "STUDENT"))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("POST /api/messages/send without CSRF token is rejected with 403 Forbidden")
    void testPostMessageApiWithoutCsrfRejected() throws Exception {
        mockMvc.perform(post("/api/messages/send")
                .param("receiverId", "1")
                .param("content", "Hello without CSRF"))
                .andExpect(status().isForbidden());
    }
}
