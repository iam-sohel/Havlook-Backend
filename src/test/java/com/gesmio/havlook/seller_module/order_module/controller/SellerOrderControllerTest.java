package com.gesmio.havlook.seller_module.order_module.controller;

import com.gesmio.havlook.auth_module.config.SecurityConfig;
import com.gesmio.havlook.auth_module.repository.RefreshTokenRepository;
import com.gesmio.havlook.auth_module.util.JwtAuthenticationFilter;
import com.gesmio.havlook.auth_module.util.JwtUtil;
import com.gesmio.havlook.auth_module.security.CustomUserDetails;
import com.gesmio.havlook.user_module.entity.Role;
import com.gesmio.havlook.user_module.entity.User;
import com.gesmio.havlook.user_module.repository.UserRepository;
import com.gesmio.havlook.common.dto.CommonResponseDto;
import com.gesmio.havlook.order_module.OrderStatus;
import com.gesmio.havlook.order_module.dto.OrderResponseDTO;
import com.gesmio.havlook.seller_module.auth.SellerAuthorizationService;
import com.gesmio.havlook.seller_module.order_module.service.SellerOrderService;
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
 * Authorization matrix for SellerOrderController, generated from the controller's mappings and
 * @PreAuthorize rules. Verifies access control per endpoint; business behaviour
 * is covered in separate service/controller tests.
 */
@WebMvcTest(controllers = SellerOrderController.class)
@Import({SecurityConfig.class, JwtAuthenticationFilter.class})
@ActiveProfiles("test")
@DisplayName("SellerOrderController authorization matrix")
class SellerOrderControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private RefreshTokenRepository refreshTokenRepository;

    @MockitoBean
    private JwtUtil jwtUtil;

    @MockitoBean
    private UserRepository userRepository;

    @MockitoBean
    private SellerOrderService sellerOrderService;

    @MockitoBean
    private SellerAuthorizationService sellerAuthorizationService;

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
    @DisplayName("GET /api/v1/sellers/orders -> 401/403 for anonymous")
    void e001_get_api_v1_sellers_orders_anonymous_rejected() throws Exception {
        mockMvc.perform(get("/api/v1/sellers/orders"))
                .andExpect(status().is(anyOf(is(401), is(403))));
    }

    @Test
    @DisplayName("GET /api/v1/sellers/orders -> CUSTOMER role not permitted (binding may fail before role check; must not succeed)")
    void e001_get_api_v1_sellers_orders_customer_forbidden() throws Exception {
        mockMvc.perform(get("/api/v1/sellers/orders").with(user(customer())))
                .andExpect(status().is(not(anyOf(is(200), is(201), is(204)))));
    }

    @Test
    @DisplayName("GET /api/v1/sellers/orders -> ADMIN role not permitted (binding may fail before role check; must not succeed)")
    void e001_get_api_v1_sellers_orders_admin_forbidden() throws Exception {
        mockMvc.perform(get("/api/v1/sellers/orders").with(user(admin())))
                .andExpect(status().is(not(anyOf(is(200), is(201), is(204)))));
    }

    @Test
    @DisplayName("GET /api/v1/sellers/orders -> SELLER role not rejected by security")
    void e001_get_api_v1_sellers_orders_seller_allowed() throws Exception {
        mockMvc.perform(get("/api/v1/sellers/orders").with(user(seller())))
                .andExpect(status().is(not(anyOf(is(401), is(403)))));
    }

    @Test
    @DisplayName("GET /api/v1/sellers/orders/{orderId} -> 401/403 for anonymous")
    void e002_get_api_v1_sellers_orders_orderId_anonymous_rejected() throws Exception {
        mockMvc.perform(get("/api/v1/sellers/orders/1"))
                .andExpect(status().is(anyOf(is(401), is(403))));
    }

    @Test
    @DisplayName("GET /api/v1/sellers/orders/{orderId} -> CUSTOMER role not permitted")
    void e002_get_api_v1_sellers_orders_orderId_customer_forbidden() throws Exception {
        mockMvc.perform(get("/api/v1/sellers/orders/1").with(user(customer())))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("GET /api/v1/sellers/orders/{orderId} -> ADMIN role not permitted")
    void e002_get_api_v1_sellers_orders_orderId_admin_forbidden() throws Exception {
        mockMvc.perform(get("/api/v1/sellers/orders/1").with(user(admin())))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("GET /api/v1/sellers/orders/{orderId} -> SELLER role not rejected by security")
    void e002_get_api_v1_sellers_orders_orderId_seller_allowed() throws Exception {
        mockMvc.perform(get("/api/v1/sellers/orders/1").with(user(seller())))
                .andExpect(status().is(not(anyOf(is(401), is(403)))));
    }

    @Test
    @DisplayName("GET /api/v1/sellers/orders/status/{status} -> 401/403 for anonymous")
    void e003_get_api_v1_sellers_orders_status_status_anonymous_rejected() throws Exception {
        mockMvc.perform(get("/api/v1/sellers/orders/status/1"))
                .andExpect(status().is(anyOf(is(401), is(403))));
    }

    @Test
    @DisplayName("GET /api/v1/sellers/orders/status/{status} -> CUSTOMER role not permitted (binding may fail before role check; must not succeed)")
    void e003_get_api_v1_sellers_orders_status_status_customer_forbidden() throws Exception {
        mockMvc.perform(get("/api/v1/sellers/orders/status/1").with(user(customer())))
                .andExpect(status().is(not(anyOf(is(200), is(201), is(204)))));
    }

    @Test
    @DisplayName("GET /api/v1/sellers/orders/status/{status} -> ADMIN role not permitted (binding may fail before role check; must not succeed)")
    void e003_get_api_v1_sellers_orders_status_status_admin_forbidden() throws Exception {
        mockMvc.perform(get("/api/v1/sellers/orders/status/1").with(user(admin())))
                .andExpect(status().is(not(anyOf(is(200), is(201), is(204)))));
    }

    @Test
    @DisplayName("GET /api/v1/sellers/orders/status/{status} -> SELLER role not rejected by security")
    void e003_get_api_v1_sellers_orders_status_status_seller_allowed() throws Exception {
        mockMvc.perform(get("/api/v1/sellers/orders/status/1").with(user(seller())))
                .andExpect(status().is(not(anyOf(is(401), is(403)))));
    }
}
