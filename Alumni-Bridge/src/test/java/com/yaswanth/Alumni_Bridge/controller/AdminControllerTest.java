package com.yaswanth.Alumni_Bridge.controller;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import java.util.Collections;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.ui.ConcurrentModel;
import org.springframework.ui.Model;

import com.yaswanth.Alumni_Bridge.entity.User;
import com.yaswanth.Alumni_Bridge.service.ApplicationService;
import com.yaswanth.Alumni_Bridge.service.EventService;
import com.yaswanth.Alumni_Bridge.service.JobService;
import com.yaswanth.Alumni_Bridge.service.UserService;

@ExtendWith(MockitoExtension.class)
public class AdminControllerTest {

    @Mock
    private UserService userService;

    @Mock
    private JobService jobService;

    @Mock
    private EventService eventService;

    @Mock
    private ApplicationService appService;

    @InjectMocks
    private AdminController adminController;

    private User adminUser;
    private User regularUser;

    @BeforeEach
    void setUp() {
        adminUser = new User();
        adminUser.setId(1L);
        adminUser.setName("Super Admin");
        adminUser.setRole("ADMIN");

        regularUser = new User();
        regularUser.setId(2L);
        regularUser.setName("Alice Student");
        regularUser.setRole("STUDENT");
    }

    @Test
    @DisplayName("Admin dashboard renders successfully for admin user")
    void testAdminDashboardAsAdmin() {
        MockHttpSession session = new MockHttpSession();
        session.setAttribute("loggedUser", adminUser);
        Model model = new ConcurrentModel();

        when(userService.getAllUsers()).thenReturn(List.of(adminUser, regularUser));
        when(userService.countAlumni()).thenReturn(0L);
        when(jobService.getAllJobs()).thenReturn(Collections.emptyList());
        when(eventService.getAllEvents()).thenReturn(Collections.emptyList());
        when(appService.getAllApplications()).thenReturn(Collections.emptyList());

        String view = adminController.adminDashboard(model, session);

        assertEquals("admin-dashboard", view);
        assertEquals(2, model.getAttribute("totalUsers"));
    }

    @Test
    @DisplayName("Admin dashboard redirects non-admin user to /dashboard")
    void testAdminDashboardAsNonAdmin() {
        MockHttpSession session = new MockHttpSession();
        session.setAttribute("loggedUser", regularUser);
        Model model = new ConcurrentModel();

        String view = adminController.adminDashboard(model, session);
        assertEquals("redirect:/dashboard", view);
    }

    @Test
    @DisplayName("Delete user succeeds for another user when requested by admin")
    void testDeleteUserSuccess() {
        MockHttpSession session = new MockHttpSession();
        session.setAttribute("loggedUser", adminUser);

        String view = adminController.deleteUser(2L, session);

        assertEquals("redirect:/admin/users", view);
        verify(userService, times(1)).deleteUser(2L);
    }

    @Test
    @DisplayName("Admin self-deletion is prevented with self_action error")
    void testDeleteSelfPrevented() {
        MockHttpSession session = new MockHttpSession();
        session.setAttribute("loggedUser", adminUser);

        String view = adminController.deleteUser(1L, session);

        assertEquals("redirect:/admin/users?error=self_action", view);
        verify(userService, never()).deleteUser(1L);
    }

    @Test
    @DisplayName("Toggle block user succeeds for another user when requested by admin")
    void testToggleBlockSuccess() {
        MockHttpSession session = new MockHttpSession();
        session.setAttribute("loggedUser", adminUser);

        String view = adminController.blockUser(2L, session);

        assertEquals("redirect:/admin/users", view);
        verify(userService, times(1)).toggleBlockUser(2L);
    }

    @Test
    @DisplayName("Admin self-blocking is prevented with self_action error")
    void testBlockSelfPrevented() {
        MockHttpSession session = new MockHttpSession();
        session.setAttribute("loggedUser", adminUser);

        String view = adminController.blockUser(1L, session);

        assertEquals("redirect:/admin/users?error=self_action", view);
        verify(userService, never()).toggleBlockUser(1L);
    }

    @Test
    @DisplayName("Admin job deletion succeeds when requested by admin")
    void testDeleteJobSuccess() {
        MockHttpSession session = new MockHttpSession();
        session.setAttribute("loggedUser", adminUser);

        String view = adminController.deleteJob(10L, session);

        assertEquals("redirect:/admin/jobs", view);
        verify(jobService, times(1)).deleteJob(10L);
    }

    @Test
    @DisplayName("Admin event deletion succeeds when requested by admin")
    void testDeleteEventSuccess() {
        MockHttpSession session = new MockHttpSession();
        session.setAttribute("loggedUser", adminUser);

        String view = adminController.deleteEvent(20L, session);

        assertEquals("redirect:/admin/events", view);
        verify(eventService, times(1)).deleteEvent(20L);
    }
}
