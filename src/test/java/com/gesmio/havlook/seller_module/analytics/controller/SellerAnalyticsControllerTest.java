package com.gesmio.havlook.seller_module.analytics.controller;

import com.gesmio.havlook.auth_module.config.SecurityConfig;
import com.gesmio.havlook.auth_module.repository.RefreshTokenRepository;
import com.gesmio.havlook.auth_module.util.JwtAuthenticationFilter;
import com.gesmio.havlook.auth_module.util.JwtUtil;
import com.gesmio.havlook.auth_module.security.CustomUserDetails;
import com.gesmio.havlook.user_module.entity.Role;
import com.gesmio.havlook.user_module.entity.User;
import com.gesmio.havlook.user_module.repository.UserRepository;
import com.gesmio.havlook.common.dto.CommonResponseDto;
import com.gesmio.havlook.seller_module.analytics.dto.SellerAnalyticsResponse;
import com.gesmio.havlook.seller_module.analytics.service.SellerAnalyticsService;
import com.gesmio.havlook.seller_module.auth.SellerAuthorizationService;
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
 * Authorization matrix for SellerAnalyticsController, generated from the controller's mappings and
 * @PreAuthorize rules. Verifies access control per endpoint; business behaviour
 * is covered in separate service/controller tests.
 */
@WebMvcTest(controllers = SellerAnalyticsController.class)
@Import({SecurityConfig.class, JwtAuthenticationFilter.class})
@ActiveProfiles("test")
@DisplayName("SellerAnalyticsController authorization matrix")
class SellerAnalyticsControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private RefreshTokenRepository refreshTokenRepository;

    @MockitoBean
    private JwtUtil jwtUtil;

    @MockitoBean
    private UserRepository userRepository;

    @MockitoBean
    private SellerAnalyticsService sellerAnalyticsService;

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
    @DisplayName("GET /api/v1/sellers/analytics -> 401/403 for anonymous")
    void e001_get_api_v1_sellers_analytics_anonymous_rejected() throws Exception {
        mockMvc.perform(get("/api/v1/sellers/analytics"))
                .andExpect(status().is(anyOf(is(401), is(403))));
    }

    @Test
    @DisplayName("GET /api/v1/sellers/analytics -> CUSTOMER role not permitted (binding may fail before role check; must not succeed)")
    void e001_get_api_v1_sellers_analytics_customer_forbidden() throws Exception {
        mockMvc.perform(get("/api/v1/sellers/analytics").with(user(customer())))
                .andExpect(status().is(not(anyOf(is(200), is(201), is(204)))));
    }

    @Test
    @DisplayName("GET /api/v1/sellers/analytics -> ADMIN role not permitted (binding may fail before role check; must not succeed)")
    void e001_get_api_v1_sellers_analytics_admin_forbidden() throws Exception {
        mockMvc.perform(get("/api/v1/sellers/analytics").with(user(admin())))
                .andExpect(status().is(not(anyOf(is(200), is(201), is(204)))));
    }

    @Test
    @DisplayName("GET /api/v1/sellers/analytics -> SELLER role not rejected by security")
    void e001_get_api_v1_sellers_analytics_seller_allowed() throws Exception {
        mockMvc.perform(get("/api/v1/sellers/analytics").with(user(seller())))
                .andExpect(status().is(not(anyOf(is(401), is(403)))));
    }
}
