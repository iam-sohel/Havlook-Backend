package com.gesmio.havlook.seller_module.payment_module.controller;

import com.gesmio.havlook.auth_module.config.SecurityConfig;
import com.gesmio.havlook.auth_module.repository.RefreshTokenRepository;
import com.gesmio.havlook.auth_module.util.JwtAuthenticationFilter;
import com.gesmio.havlook.auth_module.util.JwtUtil;
import com.gesmio.havlook.auth_module.security.CustomUserDetails;
import com.gesmio.havlook.user_module.entity.Role;
import com.gesmio.havlook.user_module.entity.User;
import com.gesmio.havlook.user_module.repository.UserRepository;
import com.gesmio.havlook.common.dto.CommonResponseDto;
import com.gesmio.havlook.seller_module.payment_module.dto.SellerEarningResponse;
import com.gesmio.havlook.seller_module.payment_module.dto.SellerEarningSummaryResponse;
import com.gesmio.havlook.seller_module.payment_module.service.SellerPaymentService;
import com.gesmio.havlook.seller_module.seller.entity.Seller;
import com.gesmio.havlook.seller_module.seller.repository.SellerRepository;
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
 * Authorization matrix for SellerPaymentController, generated from the controller's mappings and
 * @PreAuthorize rules. Verifies access control per endpoint; business behaviour
 * is covered in separate service/controller tests.
 */
@WebMvcTest(controllers = SellerPaymentController.class)
@Import({SecurityConfig.class, JwtAuthenticationFilter.class})
@ActiveProfiles("test")
@DisplayName("SellerPaymentController authorization matrix")
class SellerPaymentControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private RefreshTokenRepository refreshTokenRepository;

    @MockitoBean
    private JwtUtil jwtUtil;

    @MockitoBean
    private UserRepository userRepository;

    @MockitoBean
    private SellerPaymentService sellerPaymentService;

    @MockitoBean
    private SellerRepository sellerRepository;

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
    @DisplayName("GET /api/v1/sellers/payments -> 401/403 for anonymous")
    void e001_get_api_v1_sellers_payments_anonymous_rejected() throws Exception {
        mockMvc.perform(get("/api/v1/sellers/payments"))
                .andExpect(status().is(anyOf(is(401), is(403))));
    }

    @Test
    @DisplayName("GET /api/v1/sellers/payments -> CUSTOMER role not permitted")
    void e001_get_api_v1_sellers_payments_customer_forbidden() throws Exception {
        mockMvc.perform(get("/api/v1/sellers/payments").with(user(customer())))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("GET /api/v1/sellers/payments -> ADMIN role not permitted")
    void e001_get_api_v1_sellers_payments_admin_forbidden() throws Exception {
        mockMvc.perform(get("/api/v1/sellers/payments").with(user(admin())))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("GET /api/v1/sellers/payments -> SELLER role not rejected by security")
    void e001_get_api_v1_sellers_payments_seller_allowed() throws Exception {
        mockMvc.perform(get("/api/v1/sellers/payments").with(user(seller())))
                .andExpect(status().is(not(anyOf(is(401), is(403)))));
    }

    @Test
    @DisplayName("GET /api/v1/sellers/payments/{earningId} -> 401/403 for anonymous")
    void e002_get_api_v1_sellers_payments_earningId_anonymous_rejected() throws Exception {
        mockMvc.perform(get("/api/v1/sellers/payments/1"))
                .andExpect(status().is(anyOf(is(401), is(403))));
    }

    @Test
    @DisplayName("GET /api/v1/sellers/payments/{earningId} -> CUSTOMER role not permitted")
    void e002_get_api_v1_sellers_payments_earningId_customer_forbidden() throws Exception {
        mockMvc.perform(get("/api/v1/sellers/payments/1").with(user(customer())))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("GET /api/v1/sellers/payments/{earningId} -> ADMIN role not permitted")
    void e002_get_api_v1_sellers_payments_earningId_admin_forbidden() throws Exception {
        mockMvc.perform(get("/api/v1/sellers/payments/1").with(user(admin())))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("GET /api/v1/sellers/payments/{earningId} -> SELLER role not rejected by security")
    void e002_get_api_v1_sellers_payments_earningId_seller_allowed() throws Exception {
        mockMvc.perform(get("/api/v1/sellers/payments/1").with(user(seller())))
                .andExpect(status().is(not(anyOf(is(401), is(403)))));
    }

    @Test
    @DisplayName("GET /api/v1/sellers/payments/order/{orderId} -> 401/403 for anonymous")
    void e003_get_api_v1_sellers_payments_order_orderId_anonymous_rejected() throws Exception {
        mockMvc.perform(get("/api/v1/sellers/payments/order/1"))
                .andExpect(status().is(anyOf(is(401), is(403))));
    }

    @Test
    @DisplayName("GET /api/v1/sellers/payments/order/{orderId} -> CUSTOMER role not permitted")
    void e003_get_api_v1_sellers_payments_order_orderId_customer_forbidden() throws Exception {
        mockMvc.perform(get("/api/v1/sellers/payments/order/1").with(user(customer())))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("GET /api/v1/sellers/payments/order/{orderId} -> ADMIN role not permitted")
    void e003_get_api_v1_sellers_payments_order_orderId_admin_forbidden() throws Exception {
        mockMvc.perform(get("/api/v1/sellers/payments/order/1").with(user(admin())))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("GET /api/v1/sellers/payments/order/{orderId} -> SELLER role not rejected by security")
    void e003_get_api_v1_sellers_payments_order_orderId_seller_allowed() throws Exception {
        mockMvc.perform(get("/api/v1/sellers/payments/order/1").with(user(seller())))
                .andExpect(status().is(not(anyOf(is(401), is(403)))));
    }

    @Test
    @DisplayName("GET /api/v1/sellers/earnings -> 401/403 for anonymous")
    void e004_get_api_v1_sellers_earnings_anonymous_rejected() throws Exception {
        mockMvc.perform(get("/api/v1/sellers/earnings"))
                .andExpect(status().is(anyOf(is(401), is(403))));
    }

    @Test
    @DisplayName("GET /api/v1/sellers/earnings -> CUSTOMER role not permitted")
    void e004_get_api_v1_sellers_earnings_customer_forbidden() throws Exception {
        mockMvc.perform(get("/api/v1/sellers/earnings").with(user(customer())))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("GET /api/v1/sellers/earnings -> ADMIN role not permitted")
    void e004_get_api_v1_sellers_earnings_admin_forbidden() throws Exception {
        mockMvc.perform(get("/api/v1/sellers/earnings").with(user(admin())))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("GET /api/v1/sellers/earnings -> SELLER role not rejected by security")
    void e004_get_api_v1_sellers_earnings_seller_allowed() throws Exception {
        mockMvc.perform(get("/api/v1/sellers/earnings").with(user(seller())))
                .andExpect(status().is(not(anyOf(is(401), is(403)))));
    }

    @Test
    @DisplayName("GET /api/v1/sellers/earnings/summary -> 401/403 for anonymous")
    void e005_get_api_v1_sellers_earnings_summary_anonymous_rejected() throws Exception {
        mockMvc.perform(get("/api/v1/sellers/earnings/summary"))
                .andExpect(status().is(anyOf(is(401), is(403))));
    }

    @Test
    @DisplayName("GET /api/v1/sellers/earnings/summary -> CUSTOMER role not permitted")
    void e005_get_api_v1_sellers_earnings_summary_customer_forbidden() throws Exception {
        mockMvc.perform(get("/api/v1/sellers/earnings/summary").with(user(customer())))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("GET /api/v1/sellers/earnings/summary -> ADMIN role not permitted")
    void e005_get_api_v1_sellers_earnings_summary_admin_forbidden() throws Exception {
        mockMvc.perform(get("/api/v1/sellers/earnings/summary").with(user(admin())))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("GET /api/v1/sellers/earnings/summary -> SELLER role not rejected by security")
    void e005_get_api_v1_sellers_earnings_summary_seller_allowed() throws Exception {
        mockMvc.perform(get("/api/v1/sellers/earnings/summary").with(user(seller())))
                .andExpect(status().is(not(anyOf(is(401), is(403)))));
    }
}
