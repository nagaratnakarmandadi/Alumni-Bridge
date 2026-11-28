package com.yaswanth.Alumni_Bridge.config;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.mock.web.MockHttpSession;

import com.yaswanth.Alumni_Bridge.entity.User;
import com.yaswanth.Alumni_Bridge.service.UserService;

@ExtendWith(MockitoExtension.class)
public class AuthInterceptorTest {

    @Mock
    private UserService userService;

    @InjectMocks
    private AuthInterceptor authInterceptor;

    private MockHttpServletRequest request;
    private MockHttpServletResponse response;
    private MockHttpSession session;
    private User activeUser;

    @BeforeEach
    void setUp() {
        request = new MockHttpServletRequest();
        response = new MockHttpServletResponse();
        session = new MockHttpSession();
        request.setSession(session);

        activeUser = new User();
        activeUser.setId(10L);
        activeUser.setName("Active User");
        activeUser.setRole("STUDENT");
        activeUser.setBlocked(false);
    }

    @Test
    void testPreHandle_PublicEndpointsAllowedWithoutAuth() throws Exception {
        String[] publicPaths = {
            "/", "/login", "/register", "/logout", "/error",
            "/css/main.css", "/js/app.js", "/images/logo.png", "/images/default-avatar.svg",
            "/uploads/avatar.jpg", "/uploads/photo.jpeg", "/uploads/pic.png",
            "/uploads/graphic.webp", "/uploads/icon.svg", "/uploads/UPPER.PNG",
            "/uploads/images/default-avatar.svg",
            "/robots.txt", "/sitemap.xml", "/google67a108525c7cf5b8.html"
        };

        for (String path : publicPaths) {
            MockHttpServletRequest req = new MockHttpServletRequest();
            MockHttpServletResponse res = new MockHttpServletResponse();
            req.setRequestURI(path);
            boolean result = authInterceptor.preHandle(req, res, new Object());
            assertTrue(result, "Path should be publicly accessible: " + path);
        }
    }

    @Test
    void testPreHandle_NonImageUploadsRequireAuthentication() throws Exception {
        String[] nonImageUploads = {
            "/uploads/document.pdf",
            "/uploads/malware.exe",
            "/uploads/archive.zip",
            "/uploads/notes.txt",
            "/uploads/data.json"
        };

        for (String path : nonImageUploads) {
            MockHttpServletRequest req = new MockHttpServletRequest();
            MockHttpServletResponse res = new MockHttpServletResponse();
            req.setRequestURI(path);
            boolean result = authInterceptor.preHandle(req, res, new Object());
            assertFalse(result, "Non-image upload path should require auth: " + path);
            assertTrue(res.getRedirectedUrl().contains("/login?redirect="));
        }
    }

    @Test
    void testPreHandle_ResumeUploadsRequireAuthentication() throws Exception {
        String[] resumePaths = {
            "/uploads/resumes/candidate-resume.pdf",
            "/uploads/resumes/document.doc",
            "/uploads/resumes/image-named-resume.png",
            "/uploads/resumes/subfolder/nested-resume.pdf",
            "/uploads/resumes/nested/dir/deep-file.pdf"
        };

        for (String path : resumePaths) {
            MockHttpServletRequest req = new MockHttpServletRequest();
            MockHttpServletResponse res = new MockHttpServletResponse();
            req.setRequestURI(path);
            boolean result = authInterceptor.preHandle(req, res, new Object());
            assertFalse(result, "Resume path must require auth: " + path);
            assertTrue(res.getRedirectedUrl().contains("/login?redirect="));
        }
    }

    @Test
    void testPreHandle_ProtectedPath_UnauthenticatedRedirectsToLogin() throws Exception {
        request.setRequestURI("/dashboard");

        boolean result = authInterceptor.preHandle(request, response, new Object());

        assertFalse(result);
        assertEquals("/login?redirect=%2Fdashboard&reason=auth_required", response.getRedirectedUrl());
    }

    @Test
    void testPreHandle_AuthenticatedActiveUser_Passes() throws Exception {
        request.setRequestURI("/dashboard");
        session.setAttribute("loggedUser", activeUser);

        when(userService.getUserById(10L)).thenReturn(activeUser);

        boolean result = authInterceptor.preHandle(request, response, new Object());

        assertTrue(result);
        assertNull(response.getRedirectedUrl());
    }

    @Test
    void testPreHandle_BlockedUser_SessionInvalidatedAndRedirected() throws Exception {
        request.setRequestURI("/dashboard");
        session.setAttribute("loggedUser", activeUser); // Cached as active

        User blockedInDb = new User();
        blockedInDb.setId(10L);
        blockedInDb.setBlocked(true); // Now blocked in DB

        when(userService.getUserById(10L)).thenReturn(blockedInDb);

        boolean result = authInterceptor.preHandle(request, response, new Object());

        assertFalse(result);
        assertTrue(session.isInvalid());
        assertEquals("/login?error=blocked", response.getRedirectedUrl());
    }

    @Test
    void testPreHandle_NonAdminAccessingAdminRoute_RedirectsToDashboard() throws Exception {
        request.setRequestURI("/admin/users");
        session.setAttribute("loggedUser", activeUser); // Role is STUDENT

        when(userService.getUserById(10L)).thenReturn(activeUser);

        boolean result = authInterceptor.preHandle(request, response, new Object());

        assertFalse(result);
        assertEquals("/dashboard", response.getRedirectedUrl());
    }

    @Test
    void testPreHandle_AdminAccessingAdminRoute_Passes() throws Exception {
        User admin = new User();
        admin.setId(1L);
        admin.setRole("ADMIN");
        admin.setBlocked(false);

        request.setRequestURI("/admin/users");
        session.setAttribute("loggedUser", admin);

        when(userService.getUserById(1L)).thenReturn(admin);

        boolean result = authInterceptor.preHandle(request, response, new Object());

        assertTrue(result);
        assertNull(response.getRedirectedUrl());
    }
}
