package com.gesmio.havlook.seller_module.seller_coupon.controller;

import com.gesmio.havlook.auth_module.config.SecurityConfig;
import com.gesmio.havlook.auth_module.repository.RefreshTokenRepository;
import com.gesmio.havlook.auth_module.util.JwtAuthenticationFilter;
import com.gesmio.havlook.auth_module.util.JwtUtil;
import com.gesmio.havlook.auth_module.security.CustomUserDetails;
import com.gesmio.havlook.user_module.entity.Role;
import com.gesmio.havlook.user_module.entity.User;
import com.gesmio.havlook.user_module.repository.UserRepository;
import com.gesmio.havlook.common.dto.CommonResponseDto;
import com.gesmio.havlook.seller_module.auth.SellerAuthorizationService;
import com.gesmio.havlook.seller_module.seller_coupon.dto.SellerCouponCreateRequest;
import com.gesmio.havlook.seller_module.seller_coupon.dto.SellerCouponResponse;
import com.gesmio.havlook.seller_module.seller_coupon.dto.SellerCouponUpdateRequest;
import com.gesmio.havlook.seller_module.seller_coupon.service.SellerCouponService;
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
 * Authorization matrix for SellerCouponController, generated from the controller's mappings and
 * @PreAuthorize rules. Verifies access control per endpoint; business behaviour
 * is covered in separate service/controller tests.
 */
@WebMvcTest(controllers = SellerCouponController.class)
@Import({SecurityConfig.class, JwtAuthenticationFilter.class})
@ActiveProfiles("test")
@DisplayName("SellerCouponController authorization matrix")
class SellerCouponControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private RefreshTokenRepository refreshTokenRepository;

    @MockitoBean
    private JwtUtil jwtUtil;

    @MockitoBean
    private UserRepository userRepository;

    @MockitoBean
    private SellerCouponService sellerCouponService;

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
    @DisplayName("POST /api/v1/sellers/coupons -> 401/403 for anonymous")
    void e001_post_api_v1_sellers_coupons_anonymous_rejected() throws Exception {
        mockMvc.perform(post("/api/v1/sellers/coupons").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().is(anyOf(is(401), is(403))));
    }

    @Test
    @DisplayName("POST /api/v1/sellers/coupons -> CUSTOMER role not permitted (binding may fail before role check; must not succeed)")
    void e001_post_api_v1_sellers_coupons_customer_forbidden() throws Exception {
        mockMvc.perform(post("/api/v1/sellers/coupons").contentType(MediaType.APPLICATION_JSON).content("{}").with(user(customer())))
                .andExpect(status().is(not(anyOf(is(200), is(201), is(204)))));
    }

    @Test
    @DisplayName("POST /api/v1/sellers/coupons -> ADMIN role not permitted (binding may fail before role check; must not succeed)")
    void e001_post_api_v1_sellers_coupons_admin_forbidden() throws Exception {
        mockMvc.perform(post("/api/v1/sellers/coupons").contentType(MediaType.APPLICATION_JSON).content("{}").with(user(admin())))
                .andExpect(status().is(not(anyOf(is(200), is(201), is(204)))));
    }

    @Test
    @DisplayName("POST /api/v1/sellers/coupons -> SELLER role not rejected by security")
    void e001_post_api_v1_sellers_coupons_seller_allowed() throws Exception {
        mockMvc.perform(post("/api/v1/sellers/coupons").contentType(MediaType.APPLICATION_JSON).content("{}").with(user(seller())))
                .andExpect(status().is(not(anyOf(is(401), is(403)))));
    }

    @Test
    @DisplayName("GET /api/v1/sellers/coupons -> 401/403 for anonymous")
    void e002_get_api_v1_sellers_coupons_anonymous_rejected() throws Exception {
        mockMvc.perform(get("/api/v1/sellers/coupons"))
                .andExpect(status().is(anyOf(is(401), is(403))));
    }

    @Test
    @DisplayName("GET /api/v1/sellers/coupons -> CUSTOMER role not permitted")
    void e002_get_api_v1_sellers_coupons_customer_forbidden() throws Exception {
        mockMvc.perform(get("/api/v1/sellers/coupons").with(user(customer())))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("GET /api/v1/sellers/coupons -> ADMIN role not permitted")
    void e002_get_api_v1_sellers_coupons_admin_forbidden() throws Exception {
        mockMvc.perform(get("/api/v1/sellers/coupons").with(user(admin())))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("GET /api/v1/sellers/coupons -> SELLER role not rejected by security")
    void e002_get_api_v1_sellers_coupons_seller_allowed() throws Exception {
        mockMvc.perform(get("/api/v1/sellers/coupons").with(user(seller())))
                .andExpect(status().is(not(anyOf(is(401), is(403)))));
    }

    @Test
    @DisplayName("GET /api/v1/sellers/coupons/{couponId} -> 401/403 for anonymous")
    void e003_get_api_v1_sellers_coupons_couponId_anonymous_rejected() throws Exception {
        mockMvc.perform(get("/api/v1/sellers/coupons/1"))
                .andExpect(status().is(anyOf(is(401), is(403))));
    }

    @Test
    @DisplayName("GET /api/v1/sellers/coupons/{couponId} -> CUSTOMER role not permitted")
    void e003_get_api_v1_sellers_coupons_couponId_customer_forbidden() throws Exception {
        mockMvc.perform(get("/api/v1/sellers/coupons/1").with(user(customer())))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("GET /api/v1/sellers/coupons/{couponId} -> ADMIN role not permitted")
    void e003_get_api_v1_sellers_coupons_couponId_admin_forbidden() throws Exception {
        mockMvc.perform(get("/api/v1/sellers/coupons/1").with(user(admin())))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("GET /api/v1/sellers/coupons/{couponId} -> SELLER role not rejected by security")
    void e003_get_api_v1_sellers_coupons_couponId_seller_allowed() throws Exception {
        mockMvc.perform(get("/api/v1/sellers/coupons/1").with(user(seller())))
                .andExpect(status().is(not(anyOf(is(401), is(403)))));
    }

    @Test
    @DisplayName("PUT /api/v1/sellers/coupons/{couponId} -> 401/403 for anonymous")
    void e004_put_api_v1_sellers_coupons_couponId_anonymous_rejected() throws Exception {
        mockMvc.perform(put("/api/v1/sellers/coupons/1").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().is(anyOf(is(401), is(403))));
    }

    @Test
    @DisplayName("PUT /api/v1/sellers/coupons/{couponId} -> CUSTOMER role not permitted (binding may fail before role check; must not succeed)")
    void e004_put_api_v1_sellers_coupons_couponId_customer_forbidden() throws Exception {
        mockMvc.perform(put("/api/v1/sellers/coupons/1").contentType(MediaType.APPLICATION_JSON).content("{}").with(user(customer())))
                .andExpect(status().is(not(anyOf(is(200), is(201), is(204)))));
    }

    @Test
    @DisplayName("PUT /api/v1/sellers/coupons/{couponId} -> ADMIN role not permitted (binding may fail before role check; must not succeed)")
    void e004_put_api_v1_sellers_coupons_couponId_admin_forbidden() throws Exception {
        mockMvc.perform(put("/api/v1/sellers/coupons/1").contentType(MediaType.APPLICATION_JSON).content("{}").with(user(admin())))
                .andExpect(status().is(not(anyOf(is(200), is(201), is(204)))));
    }

    @Test
    @DisplayName("PUT /api/v1/sellers/coupons/{couponId} -> SELLER role not rejected by security")
    void e004_put_api_v1_sellers_coupons_couponId_seller_allowed() throws Exception {
        mockMvc.perform(put("/api/v1/sellers/coupons/1").contentType(MediaType.APPLICATION_JSON).content("{}").with(user(seller())))
                .andExpect(status().is(not(anyOf(is(401), is(403)))));
    }

    @Test
    @DisplayName("PUT /api/v1/sellers/coupons/{couponId}/activate -> 401/403 for anonymous")
    void e005_put_api_v1_sellers_coupons_couponId_activate_anonymous_rejected() throws Exception {
        mockMvc.perform(put("/api/v1/sellers/coupons/1/activate"))
                .andExpect(status().is(anyOf(is(401), is(403))));
    }

    @Test
    @DisplayName("PUT /api/v1/sellers/coupons/{couponId}/activate -> CUSTOMER role not permitted")
    void e005_put_api_v1_sellers_coupons_couponId_activate_customer_forbidden() throws Exception {
        mockMvc.perform(put("/api/v1/sellers/coupons/1/activate").with(user(customer())))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("PUT /api/v1/sellers/coupons/{couponId}/activate -> ADMIN role not permitted")
    void e005_put_api_v1_sellers_coupons_couponId_activate_admin_forbidden() throws Exception {
        mockMvc.perform(put("/api/v1/sellers/coupons/1/activate").with(user(admin())))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("PUT /api/v1/sellers/coupons/{couponId}/activate -> SELLER role not rejected by security")
    void e005_put_api_v1_sellers_coupons_couponId_activate_seller_allowed() throws Exception {
        mockMvc.perform(put("/api/v1/sellers/coupons/1/activate").with(user(seller())))
                .andExpect(status().is(not(anyOf(is(401), is(403)))));
    }

    @Test
    @DisplayName("PUT /api/v1/sellers/coupons/{couponId}/deactivate -> 401/403 for anonymous")
    void e006_put_api_v1_sellers_coupons_couponId_deactivate_anonymous_rejected() throws Exception {
        mockMvc.perform(put("/api/v1/sellers/coupons/1/deactivate"))
                .andExpect(status().is(anyOf(is(401), is(403))));
    }

    @Test
    @DisplayName("PUT /api/v1/sellers/coupons/{couponId}/deactivate -> CUSTOMER role not permitted")
    void e006_put_api_v1_sellers_coupons_couponId_deactivate_customer_forbidden() throws Exception {
        mockMvc.perform(put("/api/v1/sellers/coupons/1/deactivate").with(user(customer())))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("PUT /api/v1/sellers/coupons/{couponId}/deactivate -> ADMIN role not permitted")
    void e006_put_api_v1_sellers_coupons_couponId_deactivate_admin_forbidden() throws Exception {
        mockMvc.perform(put("/api/v1/sellers/coupons/1/deactivate").with(user(admin())))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("PUT /api/v1/sellers/coupons/{couponId}/deactivate -> SELLER role not rejected by security")
    void e006_put_api_v1_sellers_coupons_couponId_deactivate_seller_allowed() throws Exception {
        mockMvc.perform(put("/api/v1/sellers/coupons/1/deactivate").with(user(seller())))
                .andExpect(status().is(not(anyOf(is(401), is(403)))));
    }

    @Test
    @DisplayName("DELETE /api/v1/sellers/coupons/{couponId} -> 401/403 for anonymous")
    void e007_delete_api_v1_sellers_coupons_couponId_anonymous_rejected() throws Exception {
        mockMvc.perform(delete("/api/v1/sellers/coupons/1"))
                .andExpect(status().is(anyOf(is(401), is(403))));
    }

    @Test
    @DisplayName("DELETE /api/v1/sellers/coupons/{couponId} -> CUSTOMER role not permitted")
    void e007_delete_api_v1_sellers_coupons_couponId_customer_forbidden() throws Exception {
        mockMvc.perform(delete("/api/v1/sellers/coupons/1").with(user(customer())))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("DELETE /api/v1/sellers/coupons/{couponId} -> ADMIN role not permitted")
    void e007_delete_api_v1_sellers_coupons_couponId_admin_forbidden() throws Exception {
        mockMvc.perform(delete("/api/v1/sellers/coupons/1").with(user(admin())))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("DELETE /api/v1/sellers/coupons/{couponId} -> SELLER role not rejected by security")
    void e007_delete_api_v1_sellers_coupons_couponId_seller_allowed() throws Exception {
        mockMvc.perform(delete("/api/v1/sellers/coupons/1").with(user(seller())))
                .andExpect(status().is(not(anyOf(is(401), is(403)))));
    }
}
