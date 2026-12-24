package com.gesmio.havlook.admin_module.controller;

import com.gesmio.havlook.auth_module.config.SecurityConfig;
import com.gesmio.havlook.auth_module.repository.RefreshTokenRepository;
import com.gesmio.havlook.auth_module.util.JwtAuthenticationFilter;
import com.gesmio.havlook.auth_module.util.JwtUtil;
import com.gesmio.havlook.auth_module.security.CustomUserDetails;
import com.gesmio.havlook.user_module.entity.Role;
import com.gesmio.havlook.user_module.entity.User;
import com.gesmio.havlook.user_module.repository.UserRepository;
import com.gesmio.havlook.admin_module.service.AdminSellerVerificationService;
import com.gesmio.havlook.common.dto.CommonResponseDto;
import com.gesmio.havlook.seller_module.sellerVerification.dto.SellerVerificationResponse;
import com.gesmio.havlook.seller_module.sellerVerification.entity.SellerVerification;
import com.gesmio.havlook.seller_module.sellerVerification.mapper.SellerVerificationMapper;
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
 * Authorization matrix for AdminSellerVerificationController, generated from the controller's mappings and
 * @PreAuthorize rules. Verifies access control per endpoint; business behaviour
 * is covered in separate service/controller tests.
 */
@WebMvcTest(controllers = AdminSellerVerificationController.class)
@Import({SecurityConfig.class, JwtAuthenticationFilter.class})
@ActiveProfiles("test")
@DisplayName("AdminSellerVerificationController authorization matrix")
class AdminSellerVerificationControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private RefreshTokenRepository refreshTokenRepository;

    @MockitoBean
    private JwtUtil jwtUtil;

    @MockitoBean
    private UserRepository userRepository;

    @MockitoBean
    private AdminSellerVerificationService adminSellerVerificationService;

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
    @DisplayName("GET /api/v1/admin/sellers/verification -> 401/403 for anonymous")
    void e001_get_api_v1_admin_sellers_verification_anonymous_rejected() throws Exception {
        mockMvc.perform(get("/api/v1/admin/sellers/verification"))
                .andExpect(status().is(anyOf(is(401), is(403))));
    }

    @Test
    @DisplayName("GET /api/v1/admin/sellers/verification -> CUSTOMER role not permitted")
    void e001_get_api_v1_admin_sellers_verification_customer_forbidden() throws Exception {
        mockMvc.perform(get("/api/v1/admin/sellers/verification").with(user(customer())))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("GET /api/v1/admin/sellers/verification -> SELLER role not permitted")
    void e001_get_api_v1_admin_sellers_verification_seller_forbidden() throws Exception {
        mockMvc.perform(get("/api/v1/admin/sellers/verification").with(user(seller())))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("GET /api/v1/admin/sellers/verification -> ADMIN role not rejected by security")
    void e001_get_api_v1_admin_sellers_verification_admin_allowed() throws Exception {
        mockMvc.perform(get("/api/v1/admin/sellers/verification").with(user(admin())))
                .andExpect(status().is(not(anyOf(is(401), is(403)))));
    }

    @Test
    @DisplayName("GET /api/v1/admin/sellers/verification/pending -> 401/403 for anonymous")
    void e002_get_api_v1_admin_sellers_verification_pending_anonymous_rejected() throws Exception {
        mockMvc.perform(get("/api/v1/admin/sellers/verification/pending"))
                .andExpect(status().is(anyOf(is(401), is(403))));
    }

    @Test
    @DisplayName("GET /api/v1/admin/sellers/verification/pending -> CUSTOMER role not permitted")
    void e002_get_api_v1_admin_sellers_verification_pending_customer_forbidden() throws Exception {
        mockMvc.perform(get("/api/v1/admin/sellers/verification/pending").with(user(customer())))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("GET /api/v1/admin/sellers/verification/pending -> SELLER role not permitted")
    void e002_get_api_v1_admin_sellers_verification_pending_seller_forbidden() throws Exception {
        mockMvc.perform(get("/api/v1/admin/sellers/verification/pending").with(user(seller())))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("GET /api/v1/admin/sellers/verification/pending -> ADMIN role not rejected by security")
    void e002_get_api_v1_admin_sellers_verification_pending_admin_allowed() throws Exception {
        mockMvc.perform(get("/api/v1/admin/sellers/verification/pending").with(user(admin())))
                .andExpect(status().is(not(anyOf(is(401), is(403)))));
    }

    @Test
    @DisplayName("GET /api/v1/admin/sellers/verification/{sellerId} -> 401/403 for anonymous")
    void e003_get_api_v1_admin_sellers_verification_sellerId_anonymous_rejected() throws Exception {
        mockMvc.perform(get("/api/v1/admin/sellers/verification/1"))
                .andExpect(status().is(anyOf(is(401), is(403))));
    }

    @Test
    @DisplayName("GET /api/v1/admin/sellers/verification/{sellerId} -> CUSTOMER role not permitted")
    void e003_get_api_v1_admin_sellers_verification_sellerId_customer_forbidden() throws Exception {
        mockMvc.perform(get("/api/v1/admin/sellers/verification/1").with(user(customer())))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("GET /api/v1/admin/sellers/verification/{sellerId} -> SELLER role not permitted")
    void e003_get_api_v1_admin_sellers_verification_sellerId_seller_forbidden() throws Exception {
        mockMvc.perform(get("/api/v1/admin/sellers/verification/1").with(user(seller())))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("GET /api/v1/admin/sellers/verification/{sellerId} -> ADMIN role not rejected by security")
    void e003_get_api_v1_admin_sellers_verification_sellerId_admin_allowed() throws Exception {
        mockMvc.perform(get("/api/v1/admin/sellers/verification/1").with(user(admin())))
                .andExpect(status().is(not(anyOf(is(401), is(403)))));
    }

    @Test
    @DisplayName("PUT /api/v1/admin/sellers/verification/{sellerId}/approve -> 401/403 for anonymous")
    void e004_put_api_v1_admin_sellers_verification_sellerId_approve_anonymous_rejected() throws Exception {
        mockMvc.perform(put("/api/v1/admin/sellers/verification/1/approve"))
                .andExpect(status().is(anyOf(is(401), is(403))));
    }

    @Test
    @DisplayName("PUT /api/v1/admin/sellers/verification/{sellerId}/approve -> CUSTOMER role not permitted")
    void e004_put_api_v1_admin_sellers_verification_sellerId_approve_customer_forbidden() throws Exception {
        mockMvc.perform(put("/api/v1/admin/sellers/verification/1/approve").with(user(customer())))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("PUT /api/v1/admin/sellers/verification/{sellerId}/approve -> SELLER role not permitted")
    void e004_put_api_v1_admin_sellers_verification_sellerId_approve_seller_forbidden() throws Exception {
        mockMvc.perform(put("/api/v1/admin/sellers/verification/1/approve").with(user(seller())))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("PUT /api/v1/admin/sellers/verification/{sellerId}/approve -> ADMIN role not rejected by security")
    void e004_put_api_v1_admin_sellers_verification_sellerId_approve_admin_allowed() throws Exception {
        mockMvc.perform(put("/api/v1/admin/sellers/verification/1/approve").with(user(admin())))
                .andExpect(status().is(not(anyOf(is(401), is(403)))));
    }

    @Test
    @DisplayName("PUT /api/v1/admin/sellers/verification/{sellerId}/reject -> 401/403 for anonymous")
    void e005_put_api_v1_admin_sellers_verification_sellerId_reject_anonymous_rejected() throws Exception {
        mockMvc.perform(put("/api/v1/admin/sellers/verification/1/reject").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().is(anyOf(is(401), is(403))));
    }

    @Test
    @DisplayName("PUT /api/v1/admin/sellers/verification/{sellerId}/reject -> CUSTOMER role not permitted")
    void e005_put_api_v1_admin_sellers_verification_sellerId_reject_customer_forbidden() throws Exception {
        mockMvc.perform(put("/api/v1/admin/sellers/verification/1/reject").contentType(MediaType.APPLICATION_JSON).content("{}").with(user(customer())))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("PUT /api/v1/admin/sellers/verification/{sellerId}/reject -> SELLER role not permitted")
    void e005_put_api_v1_admin_sellers_verification_sellerId_reject_seller_forbidden() throws Exception {
        mockMvc.perform(put("/api/v1/admin/sellers/verification/1/reject").contentType(MediaType.APPLICATION_JSON).content("{}").with(user(seller())))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("PUT /api/v1/admin/sellers/verification/{sellerId}/reject -> ADMIN role not rejected by security")
    void e005_put_api_v1_admin_sellers_verification_sellerId_reject_admin_allowed() throws Exception {
        mockMvc.perform(put("/api/v1/admin/sellers/verification/1/reject").contentType(MediaType.APPLICATION_JSON).content("{}").with(user(admin())))
                .andExpect(status().is(not(anyOf(is(401), is(403)))));
    }
}
