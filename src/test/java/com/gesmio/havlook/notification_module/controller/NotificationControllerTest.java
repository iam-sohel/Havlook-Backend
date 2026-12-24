package com.gesmio.havlook.notification_module.controller;

import com.gesmio.havlook.auth_module.config.SecurityConfig;
import com.gesmio.havlook.auth_module.repository.RefreshTokenRepository;
import com.gesmio.havlook.auth_module.util.JwtAuthenticationFilter;
import com.gesmio.havlook.auth_module.util.JwtUtil;
import com.gesmio.havlook.auth_module.security.CustomUserDetails;
import com.gesmio.havlook.user_module.entity.Role;
import com.gesmio.havlook.user_module.entity.User;
import com.gesmio.havlook.user_module.repository.UserRepository;
import com.gesmio.havlook.common.dto.CommonResponseDto;
import com.gesmio.havlook.notification_module.dto.NotificationResponseDTO;
import com.gesmio.havlook.notification_module.service.NotificationService;
import com.gesmio.havlook.notification_module.service.NotificationStreamService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.anyOf;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.not;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Authorization matrix for NotificationController, generated from the controller's mappings and
 * @PreAuthorize rules. Verifies access control per endpoint; business behaviour
 * is covered in separate service/controller tests.
 */
@WebMvcTest(controllers = NotificationController.class)
@Import({SecurityConfig.class, JwtAuthenticationFilter.class})
@ActiveProfiles("test")
@DisplayName("NotificationController authorization matrix")
class NotificationControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private RefreshTokenRepository refreshTokenRepository;

    @MockitoBean
    private JwtUtil jwtUtil;

    @MockitoBean
    private UserRepository userRepository;

    @MockitoBean
    private NotificationService notificationService;

    @MockitoBean
    private NotificationStreamService notificationStreamService;

    private static CustomUserDetails principal(long id, String roleName) {
        Role role = new Role();
        role.setName(roleName);
        User user = User.builder()
                .id(id)
                .email(roleName.toLowerCase() + id + "@test.com")
                .password("p")
                .role(role)
                .enabled(true)
                .build();
        return new CustomUserDetails(user);
    }

    private static CustomUserDetails customer() {
        return principal(1L, "CUSTOMER");
    }

    private static CustomUserDetails seller() {
        return principal(2L, "SELLER");
    }

    private static CustomUserDetails admin() {
        return principal(3L, "ADMIN");
    }

    @Test
    @DisplayName("GET /api/v1/customer/notifications -> 401/403 for anonymous")
    void e001_get_api_v1_customer_notifications_anonymous_rejected() throws Exception {
        mockMvc.perform(get("/api/v1/customer/notifications"))
                .andExpect(status().is(anyOf(is(401), is(403))));
    }

    @Test
    @DisplayName("GET /api/v1/customer/notifications -> SELLER role not permitted (binding may fail before role check; must not succeed)")
    void e001_get_api_v1_customer_notifications_seller_forbidden() throws Exception {
        mockMvc.perform(get("/api/v1/customer/notifications").with(user(seller())))
                .andExpect(status().is(not(anyOf(is(200), is(201), is(204)))));
    }

    @Test
    @DisplayName("GET /api/v1/customer/notifications -> ADMIN role not permitted (binding may fail before role check; must not succeed)")
    void e001_get_api_v1_customer_notifications_admin_forbidden() throws Exception {
        mockMvc.perform(get("/api/v1/customer/notifications").with(user(admin())))
                .andExpect(status().is(not(anyOf(is(200), is(201), is(204)))));
    }

    @Test
    @DisplayName("GET /api/v1/customer/notifications -> CUSTOMER role not rejected by security")
    void e001_get_api_v1_customer_notifications_customer_allowed() throws Exception {
        mockMvc.perform(get("/api/v1/customer/notifications").with(user(customer())))
                .andExpect(status().is(not(anyOf(is(401), is(403)))));
    }

    @Test
    @DisplayName("GET /api/v1/customer/notifications/stream -> 401/403 for anonymous")
    void e002_get_api_v1_customer_notifications_stream_anonymous_rejected() throws Exception {
        mockMvc.perform(get("/api/v1/customer/notifications/stream"))
                .andExpect(status().is(anyOf(is(401), is(403))));
    }

    @Test
    @DisplayName("GET /api/v1/customer/notifications/stream -> SELLER role not permitted")
    void e002_get_api_v1_customer_notifications_stream_seller_forbidden() throws Exception {
        mockMvc.perform(get("/api/v1/customer/notifications/stream").with(user(seller())))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("GET /api/v1/customer/notifications/stream -> ADMIN role not permitted")
    void e002_get_api_v1_customer_notifications_stream_admin_forbidden() throws Exception {
        mockMvc.perform(get("/api/v1/customer/notifications/stream").with(user(admin())))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("GET /api/v1/customer/notifications/stream -> CUSTOMER role not rejected by security")
    void e002_get_api_v1_customer_notifications_stream_customer_allowed() throws Exception {
        mockMvc.perform(get("/api/v1/customer/notifications/stream").with(user(customer())))
                .andExpect(status().is(not(anyOf(is(401), is(403)))));
    }

    @Test
    @DisplayName("GET /api/v1/customer/notifications/unread-count -> 401/403 for anonymous")
    void e003_get_api_v1_customer_notifications_unread_count_anonymous_rejected() throws Exception {
        mockMvc.perform(get("/api/v1/customer/notifications/unread-count"))
                .andExpect(status().is(anyOf(is(401), is(403))));
    }

    @Test
    @DisplayName("GET /api/v1/customer/notifications/unread-count -> SELLER role not permitted")
    void e003_get_api_v1_customer_notifications_unread_count_seller_forbidden() throws Exception {
        mockMvc.perform(get("/api/v1/customer/notifications/unread-count").with(user(seller())))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("GET /api/v1/customer/notifications/unread-count -> ADMIN role not permitted")
    void e003_get_api_v1_customer_notifications_unread_count_admin_forbidden() throws Exception {
        mockMvc.perform(get("/api/v1/customer/notifications/unread-count").with(user(admin())))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("GET /api/v1/customer/notifications/unread-count -> CUSTOMER role not rejected by security")
    void e003_get_api_v1_customer_notifications_unread_count_customer_allowed() throws Exception {
        mockMvc.perform(get("/api/v1/customer/notifications/unread-count").with(user(customer())))
                .andExpect(status().is(not(anyOf(is(401), is(403)))));
    }

    @Test
    @DisplayName("PATCH /api/v1/customer/notifications/{notificationId}/read -> 401/403 for anonymous")
    void e004_patch_api_v1_customer_notifications_notificationId_read_anonymous_rejected() throws Exception {
        mockMvc.perform(patch("/api/v1/customer/notifications/1/read"))
                .andExpect(status().is(anyOf(is(401), is(403))));
    }

    @Test
    @DisplayName("PATCH /api/v1/customer/notifications/{notificationId}/read -> SELLER role not permitted")
    void e004_patch_api_v1_customer_notifications_notificationId_read_seller_forbidden() throws Exception {
        mockMvc.perform(patch("/api/v1/customer/notifications/1/read").with(user(seller())))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("PATCH /api/v1/customer/notifications/{notificationId}/read -> ADMIN role not permitted")
    void e004_patch_api_v1_customer_notifications_notificationId_read_admin_forbidden() throws Exception {
        mockMvc.perform(patch("/api/v1/customer/notifications/1/read").with(user(admin())))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("PATCH /api/v1/customer/notifications/{notificationId}/read -> CUSTOMER role not rejected by security")
    void e004_patch_api_v1_customer_notifications_notificationId_read_customer_allowed() throws Exception {
        mockMvc.perform(patch("/api/v1/customer/notifications/1/read").with(user(customer())))
                .andExpect(status().is(not(anyOf(is(401), is(403)))));
    }

    @Test
    @DisplayName("PATCH /api/v1/customer/notifications/read-all -> 401/403 for anonymous")
    void e005_patch_api_v1_customer_notifications_read_all_anonymous_rejected() throws Exception {
        mockMvc.perform(patch("/api/v1/customer/notifications/read-all"))
                .andExpect(status().is(anyOf(is(401), is(403))));
    }

    @Test
    @DisplayName("PATCH /api/v1/customer/notifications/read-all -> SELLER role not permitted")
    void e005_patch_api_v1_customer_notifications_read_all_seller_forbidden() throws Exception {
        mockMvc.perform(patch("/api/v1/customer/notifications/read-all").with(user(seller())))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("PATCH /api/v1/customer/notifications/read-all -> ADMIN role not permitted")
    void e005_patch_api_v1_customer_notifications_read_all_admin_forbidden() throws Exception {
        mockMvc.perform(patch("/api/v1/customer/notifications/read-all").with(user(admin())))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("PATCH /api/v1/customer/notifications/read-all -> CUSTOMER role not rejected by security")
    void e005_patch_api_v1_customer_notifications_read_all_customer_allowed() throws Exception {
        mockMvc.perform(patch("/api/v1/customer/notifications/read-all").with(user(customer())))
                .andExpect(status().is(not(anyOf(is(401), is(403)))));
    }

    @Test
    @DisplayName("DELETE /api/v1/customer/notifications/{notificationId} -> 401/403 for anonymous")
    void e006_delete_api_v1_customer_notifications_notificationId_anonymous_rejected() throws Exception {
        mockMvc.perform(delete("/api/v1/customer/notifications/1"))
                .andExpect(status().is(anyOf(is(401), is(403))));
    }

    @Test
    @DisplayName("DELETE /api/v1/customer/notifications/{notificationId} -> SELLER role not permitted")
    void e006_delete_api_v1_customer_notifications_notificationId_seller_forbidden() throws Exception {
        mockMvc.perform(delete("/api/v1/customer/notifications/1").with(user(seller())))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("DELETE /api/v1/customer/notifications/{notificationId} -> ADMIN role not permitted")
    void e006_delete_api_v1_customer_notifications_notificationId_admin_forbidden() throws Exception {
        mockMvc.perform(delete("/api/v1/customer/notifications/1").with(user(admin())))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("DELETE /api/v1/customer/notifications/{notificationId} -> CUSTOMER role not rejected by security")
    void e006_delete_api_v1_customer_notifications_notificationId_customer_allowed() throws Exception {
        mockMvc.perform(delete("/api/v1/customer/notifications/1").with(user(customer())))
                .andExpect(status().is(not(anyOf(is(401), is(403)))));
    }

    @Test
    @DisplayName("DELETE /api/v1/customer/notifications/read -> 401/403 for anonymous")
    void e007_delete_api_v1_customer_notifications_read_anonymous_rejected() throws Exception {
        mockMvc.perform(delete("/api/v1/customer/notifications/read"))
                .andExpect(status().is(anyOf(is(401), is(403))));
    }

    @Test
    @DisplayName("DELETE /api/v1/customer/notifications/read -> SELLER role not permitted")
    void e007_delete_api_v1_customer_notifications_read_seller_forbidden() throws Exception {
        mockMvc.perform(delete("/api/v1/customer/notifications/read").with(user(seller())))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("DELETE /api/v1/customer/notifications/read -> ADMIN role not permitted")
    void e007_delete_api_v1_customer_notifications_read_admin_forbidden() throws Exception {
        mockMvc.perform(delete("/api/v1/customer/notifications/read").with(user(admin())))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("DELETE /api/v1/customer/notifications/read -> CUSTOMER role not rejected by security")
    void e007_delete_api_v1_customer_notifications_read_customer_allowed() throws Exception {
        mockMvc.perform(delete("/api/v1/customer/notifications/read").with(user(customer())))
                .andExpect(status().is(not(anyOf(is(401), is(403)))));
    }
}
