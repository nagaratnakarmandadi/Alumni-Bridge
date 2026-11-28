package com.yaswanth.Alumni_Bridge.config;

import com.yaswanth.Alumni_Bridge.entity.User;
import com.yaswanth.Alumni_Bridge.service.UserService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.Set;

@Component
public class AuthInterceptor implements HandlerInterceptor {

    private static final Set<String> ALLOWED_IMAGE_EXTENSIONS = Set.of(
            ".jpg", ".jpeg", ".png", ".webp", ".svg"
    );

    @Autowired
    private UserService userService;

    private boolean isPublicImageUpload(String path) {
        if (path == null) {
            return false;
        }
        String lower = path.toLowerCase();
        // Resumes must NEVER bypass authentication
        if (lower.startsWith("/uploads/resumes/")) {
            return false;
        }
        if (lower.startsWith("/uploads/")) {
            for (String ext : ALLOWED_IMAGE_EXTENSIONS) {
                if (lower.endsWith(ext)) {
                    return true;
                }
            }
        }
        return false;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception {
        String path = request.getRequestURI();

        // Allow public static resources and auth endpoints (resumes and non-image uploads require authentication)
        if (path.equals("/") || path.equals("/login") || path.equals("/register") || 
            path.equals("/forgot-password") || path.equals("/reset-password") || path.equals("/verify-email") ||
            path.equals("/logout") || path.equals("/error") || path.startsWith("/actuator/") ||
            path.startsWith("/css/") || path.startsWith("/js/") || path.startsWith("/images/") ||
            path.equals("/robots.txt") || path.equals("/sitemap.xml") ||
            (path.startsWith("/google") && path.endsWith(".html")) ||
            isPublicImageUpload(path)) {
            return true;
        }

        HttpSession session = request.getSession(false);
        User user = (session != null) ? (User) session.getAttribute("loggedUser") : null;

        if (user == null) {
            String query = request.getQueryString();
            String target = (query != null && !query.isBlank()) ? path + "?" + query : path;
            String encodedTarget = URLEncoder.encode(target, StandardCharsets.UTF_8);
            response.sendRedirect("/login?redirect=" + encodedTarget + "&reason=auth_required");
            return false;
        }

        // Check if account has been blocked or removed in real-time
        User dbUser = userService.getUserById(user.getId());
        if (dbUser == null || Boolean.TRUE.equals(dbUser.getBlocked())) {
            session.invalidate();
            response.sendRedirect("/login?error=blocked");
            return false;
        }
        session.setAttribute("loggedUser", dbUser);
        user = dbUser;

        // Protect admin endpoints
        if (path.startsWith("/admin") && !"ADMIN".equals(user.getRole())) {
            response.sendRedirect("/dashboard");
            return false;
        }

        return true;
    }
}
