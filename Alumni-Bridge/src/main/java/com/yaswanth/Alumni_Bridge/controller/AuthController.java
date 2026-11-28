package com.yaswanth.Alumni_Bridge.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import com.yaswanth.Alumni_Bridge.entity.PasswordResetToken;
import com.yaswanth.Alumni_Bridge.entity.User;
import com.yaswanth.Alumni_Bridge.service.AccountRecoveryService;
import com.yaswanth.Alumni_Bridge.service.UserService;
import com.yaswanth.Alumni_Bridge.service.ratelimit.RateLimiterService;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;

@Controller
public class AuthController {

	@Autowired
	private UserService service;

	@Autowired(required = false)
	private RateLimiterService rateLimiterService = new RateLimiterService();

	@Autowired(required = false)
	private AccountRecoveryService accountRecoveryService;

	private String getClientIp(HttpServletRequest request) {
		if (request == null) return "unknown";
		String xff = request.getHeader("X-Forwarded-For");
		if (xff != null && !xff.isBlank()) {
			return xff.split(",")[0].trim();
		}
		return request.getRemoteAddr();
	}

	private String getBaseUrl(HttpServletRequest request) {
		if (request == null) return "http://localhost:8127";
		String scheme = request.getScheme();
		String serverName = request.getServerName();
		int port = request.getServerPort();
		if ((scheme.equals("http") && port == 80) || (scheme.equals("https") && port == 443)) {
			return scheme + "://" + serverName;
		}
		return scheme + "://" + serverName + ":" + port;
	}

	// REGISTER PAGE
	@GetMapping("/register")
	public String showRegister(@RequestParam(required = false) String redirect, Model model) {
		model.addAttribute("user", new User());
		if (redirect != null && redirect.startsWith("/") && !redirect.startsWith("//")) {
			model.addAttribute("redirect", redirect);
		}
		return "register";
	}

	// REGISTER SAVE with privilege escalation protection & duplicate email handling
	@PostMapping("/register")
	public String register(@ModelAttribute User user, 
						   @RequestParam(required = false) String redirect, 
						   HttpServletRequest request,
						   Model model) {
		String clientIp = getClientIp(request);
		if (rateLimiterService != null && rateLimiterService.isRegisterRateLimited(clientIp)) {
			model.addAttribute("error", "Registration rate limit exceeded. Please try again later.");
			return "register";
		}

		try {
			// Restrict registration roles strictly to STUDENT or ALUMNI
			if (!"ALUMNI".equals(user.getRole())) {
				user.setRole("STUDENT");
			}

			if (user.getName() == null || user.getName().trim().isEmpty()) {
				model.addAttribute("error", "Full Name is required.");
				return "register";
			}

			if (user.getEmail() == null || user.getEmail().trim().isEmpty()) {
				model.addAttribute("error", "Email is required.");
				return "register";
			}

			if (user.getPassword() == null || user.getPassword().length() < 4) {
				model.addAttribute("error", "Password must be at least 4 characters long.");
				return "register";
			}

			User registered = service.registerUser(user);

			// Initiate asynchronous verification email (logs link in development)
			if (accountRecoveryService != null && registered != null) {
				try {
					accountRecoveryService.initiateEmailVerification(registered, getBaseUrl(request));
				} catch (Exception ignored) {
				}
			}

			String target = "/login?registered=true";
			if (redirect != null && redirect.startsWith("/") && !redirect.startsWith("//")) {
				target += "&redirect=" + java.net.URLEncoder.encode(redirect, java.nio.charset.StandardCharsets.UTF_8);
			}
			return "redirect:" + target;
		} catch (IllegalArgumentException e) {
			model.addAttribute("error", e.getMessage());
			if (redirect != null && redirect.startsWith("/") && !redirect.startsWith("//")) {
				model.addAttribute("redirect", redirect);
			}
			return "register";
		}
	}

	// LOGIN PAGE
	@GetMapping("/login")
	public String showLogin(@RequestParam(required = false) String registered,
							@RequestParam(required = false) String error,
							@RequestParam(required = false) String reason,
							@RequestParam(required = false) String redirect,
							@RequestParam(required = false) String forgot_sent,
							@RequestParam(required = false) String reset_success,
							@RequestParam(required = false) String verified,
							@RequestParam(required = false) String invalid_token,
							Model model) {
		if ("true".equals(registered)) {
			model.addAttribute("success", "Account created successfully! Please sign in.");
		}
		if ("true".equals(forgot_sent)) {
			model.addAttribute("info", "If an account exists with that email address, a password reset link has been dispatched.");
		}
		if ("true".equals(reset_success)) {
			model.addAttribute("success", "Password successfully updated! Please sign in with your new password.");
		}
		if ("true".equals(verified)) {
			model.addAttribute("success", "Email successfully verified! You may now sign in.");
		}
		if ("true".equals(invalid_token)) {
			model.addAttribute("error", "The verification or reset link is invalid or has expired.");
		}
		if ("blocked".equals(error)) {
			model.addAttribute("error", "Your account is deactivated. Please contact an administrator.");
		}
		if ("rate_limited".equals(error)) {
			model.addAttribute("error", "Too many failed login attempts. Please wait 15 minutes before trying again.");
		}
		if ("auth_required".equals(reason)) {
			model.addAttribute("info", "Please sign in or register to access the Alumni Directory, career jobs, and community events.");
		}
		if (redirect != null && redirect.startsWith("/") && !redirect.startsWith("//")) {
			model.addAttribute("redirect", redirect);
		}
		return "login";
	}

	// LOGIN PROCESS with brute-force rate limiting and blocked check
	@PostMapping("/login")
	public String loginUser(@RequestParam String email, 
							@RequestParam String password,
							@RequestParam(required = false) String redirect,
							HttpServletRequest request,
							HttpSession session,
							Model model) {

		String clientIp = getClientIp(request);
		if (rateLimiterService != null && rateLimiterService.isLoginRateLimited(clientIp, email)) {
			return "redirect:/login?error=rate_limited";
		}

		User existingUser = service.findByEmail(email);
		if (existingUser != null && Boolean.TRUE.equals(existingUser.getBlocked())) {
			model.addAttribute("error", "Your account has been deactivated. Please contact an administrator.");
			return "login";
		}

		User user = service.loginUser(email, password);

		if (user != null) {
			if (rateLimiterService != null) {
				rateLimiterService.recordSuccessfulLogin(clientIp, email);
			}

			session.setAttribute("loggedUser", user);

			if (redirect != null && redirect.startsWith("/") && !redirect.startsWith("//")) {
				return "redirect:" + redirect;
			}

			if ("ADMIN".equals(user.getRole())) {
				return "redirect:/admin/dashboard";
			} else {
				return "redirect:/dashboard";
			}
		}

		model.addAttribute("error", "Invalid credentials");
		if (redirect != null && redirect.startsWith("/") && !redirect.startsWith("//")) {
			model.addAttribute("redirect", redirect);
		}
		return "login";
	}

	// FORGOT PASSWORD PAGE
	@GetMapping("/forgot-password")
	public String showForgotPassword(Model model) {
		return "forgot-password";
	}

	// FORGOT PASSWORD SUBMIT (Neutral response to avoid account enumeration)
	@PostMapping("/forgot-password")
	public String handleForgotPassword(@RequestParam String email, HttpServletRequest request) {
		if (accountRecoveryService != null && email != null && !email.isBlank()) {
			accountRecoveryService.initiatePasswordReset(email, getBaseUrl(request));
		}
		return "redirect:/login?forgot_sent=true";
	}

	// RESET PASSWORD PAGE
	@GetMapping("/reset-password")
	public String showResetPassword(@RequestParam(required = false) String token, Model model) {
		if (accountRecoveryService == null || token == null || token.isBlank()) {
			return "redirect:/login?invalid_token=true";
		}

		PasswordResetToken resetToken = accountRecoveryService.validateResetToken(token);
		if (resetToken == null) {
			return "redirect:/login?invalid_token=true";
		}

		model.addAttribute("token", token);
		return "reset-password";
	}

	// RESET PASSWORD SUBMIT
	@PostMapping("/reset-password")
	public String handleResetPassword(@RequestParam String token,
									  @RequestParam String password,
									  @RequestParam String confirmPassword,
									  Model model) {
		if (accountRecoveryService == null) {
			return "redirect:/login";
		}

		if (password == null || password.length() < 4) {
			model.addAttribute("token", token);
			model.addAttribute("error", "Password must be at least 4 characters long.");
			return "reset-password";
		}

		if (!password.equals(confirmPassword)) {
			model.addAttribute("token", token);
			model.addAttribute("error", "Passwords do not match.");
			return "reset-password";
		}

		boolean success = accountRecoveryService.resetPassword(token, password);
		if (success) {
			return "redirect:/login?reset_success=true";
		} else {
			return "redirect:/login?invalid_token=true";
		}
	}

	// EMAIL VERIFICATION ENDPOINT
	@GetMapping("/verify-email")
	public String verifyEmail(@RequestParam(required = false) String token) {
		if (accountRecoveryService != null && token != null && !token.isBlank()) {
			boolean verified = accountRecoveryService.verifyEmail(token);
			if (verified) {
				return "redirect:/login?verified=true";
			}
		}
		return "redirect:/login?invalid_token=true";
	}

	// LOGOUT (Support GET and POST)
	@RequestMapping(value = "/logout", method = {RequestMethod.GET, RequestMethod.POST})
	public String logout(HttpSession session) {
		if (session != null) {
			session.invalidate();
		}
		return "redirect:/login?logout=true";
	}
}
