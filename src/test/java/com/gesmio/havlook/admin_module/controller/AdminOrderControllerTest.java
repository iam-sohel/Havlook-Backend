package com.gesmio.havlook.admin_module.controller;

import com.gesmio.havlook.auth_module.config.SecurityConfig;
import com.gesmio.havlook.auth_module.repository.RefreshTokenRepository;
import com.gesmio.havlook.auth_module.util.JwtAuthenticationFilter;
import com.gesmio.havlook.auth_module.util.JwtUtil;
import com.gesmio.havlook.auth_module.security.CustomUserDetails;
import com.gesmio.havlook.user_module.entity.Role;
import com.gesmio.havlook.user_module.entity.User;
import com.gesmio.havlook.user_module.repository.UserRepository;
import com.gesmio.havlook.common.dto.CommonResponseDto;
import com.gesmio.havlook.order_module.OrderService;
import com.gesmio.havlook.order_module.OrderStatus;
import com.gesmio.havlook.order_module.dto.OrderResponseDTO;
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
 * Authorization matrix for AdminOrderController, generated from the controller's mappings and
 * @PreAuthorize rules. Verifies access control per endpoint; business behaviour
 * is covered in separate service/controller tests.
 */
@WebMvcTest(controllers = AdminOrderController.class)
@Import({SecurityConfig.class, JwtAuthenticationFilter.class})
@ActiveProfiles("test")
@DisplayName("AdminOrderController authorization matrix")
class AdminOrderControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private RefreshTokenRepository refreshTokenRepository;

    @MockitoBean
    private JwtUtil jwtUtil;

    @MockitoBean
    private UserRepository userRepository;

    @MockitoBean
    private OrderService orderService;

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
    @DisplayName("GET /api/v1/admin/orders -> 401/403 for anonymous")
    void e001_get_api_v1_admin_orders_anonymous_rejected() throws Exception {
        mockMvc.perform(get("/api/v1/admin/orders"))
                .andExpect(status().is(anyOf(is(401), is(403))));
    }

    @Test
    @DisplayName("GET /api/v1/admin/orders -> CUSTOMER role not permitted")
    void e001_get_api_v1_admin_orders_customer_forbidden() throws Exception {
        mockMvc.perform(get("/api/v1/admin/orders").with(user(customer())))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("GET /api/v1/admin/orders -> SELLER role not permitted")
    void e001_get_api_v1_admin_orders_seller_forbidden() throws Exception {
        mockMvc.perform(get("/api/v1/admin/orders").with(user(seller())))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("GET /api/v1/admin/orders -> ADMIN role not rejected by security")
    void e001_get_api_v1_admin_orders_admin_allowed() throws Exception {
        mockMvc.perform(get("/api/v1/admin/orders").with(user(admin())))
                .andExpect(status().is(not(anyOf(is(401), is(403)))));
    }

    @Test
    @DisplayName("GET /api/v1/admin/orders/{orderId} -> 401/403 for anonymous")
    void e002_get_api_v1_admin_orders_orderId_anonymous_rejected() throws Exception {
        mockMvc.perform(get("/api/v1/admin/orders/1"))
                .andExpect(status().is(anyOf(is(401), is(403))));
    }

    @Test
    @DisplayName("GET /api/v1/admin/orders/{orderId} -> CUSTOMER role not permitted")
    void e002_get_api_v1_admin_orders_orderId_customer_forbidden() throws Exception {
        mockMvc.perform(get("/api/v1/admin/orders/1").with(user(customer())))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("GET /api/v1/admin/orders/{orderId} -> SELLER role not permitted")
    void e002_get_api_v1_admin_orders_orderId_seller_forbidden() throws Exception {
        mockMvc.perform(get("/api/v1/admin/orders/1").with(user(seller())))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("GET /api/v1/admin/orders/{orderId} -> ADMIN role not rejected by security")
    void e002_get_api_v1_admin_orders_orderId_admin_allowed() throws Exception {
        mockMvc.perform(get("/api/v1/admin/orders/1").with(user(admin())))
                .andExpect(status().is(not(anyOf(is(401), is(403)))));
    }

    @Test
    @DisplayName("PUT /api/v1/admin/orders/{orderId}/status -> 401/403 for anonymous")
    void e003_put_api_v1_admin_orders_orderId_status_anonymous_rejected() throws Exception {
        mockMvc.perform(put("/api/v1/admin/orders/1/status"))
                .andExpect(status().is(anyOf(is(401), is(403))));
    }

    @Test
    @DisplayName("PUT /api/v1/admin/orders/{orderId}/status -> CUSTOMER role not permitted")
    void e003_put_api_v1_admin_orders_orderId_status_customer_forbidden() throws Exception {
        mockMvc.perform(put("/api/v1/admin/orders/1/status").with(user(customer())))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("PUT /api/v1/admin/orders/{orderId}/status -> SELLER role not permitted")
    void e003_put_api_v1_admin_orders_orderId_status_seller_forbidden() throws Exception {
        mockMvc.perform(put("/api/v1/admin/orders/1/status").with(user(seller())))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("PUT /api/v1/admin/orders/{orderId}/status -> ADMIN role not rejected by security")
    void e003_put_api_v1_admin_orders_orderId_status_admin_allowed() throws Exception {
        mockMvc.perform(put("/api/v1/admin/orders/1/status").with(user(admin())))
                .andExpect(status().is(not(anyOf(is(401), is(403)))));
    }
}
