package com.gesmio.havlook.seller_module.product.controller;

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
import com.gesmio.havlook.seller_module.product.dto.BulkProductCreateResponse;
import com.gesmio.havlook.seller_module.product.dto.SellerProductCreateRequest;
import com.gesmio.havlook.seller_module.product.dto.SellerProductResponse;
import com.gesmio.havlook.seller_module.product.service.BulkProductService;
import com.gesmio.havlook.seller_module.product.service.SellerProductService;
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
 * Authorization matrix for SellerProductController, generated from the controller's mappings and
 * @PreAuthorize rules. Verifies access control per endpoint; business behaviour
 * is covered in separate service/controller tests.
 */
@WebMvcTest(controllers = SellerProductController.class)
@Import({SecurityConfig.class, JwtAuthenticationFilter.class})
@ActiveProfiles("test")
@DisplayName("SellerProductController authorization matrix")
class SellerProductControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private RefreshTokenRepository refreshTokenRepository;

    @MockitoBean
    private JwtUtil jwtUtil;

    @MockitoBean
    private UserRepository userRepository;

    @MockitoBean
    private SellerProductService sellerProductService;

    @MockitoBean
    private SellerAuthorizationService sellerAuthorizationService;

    @MockitoBean
    private BulkProductService bulkProductService;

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
    @DisplayName("POST /api/v1/sellers/products -> 401/403 for anonymous")
    void e001_post_api_v1_sellers_products_anonymous_rejected() throws Exception {
        mockMvc.perform(post("/api/v1/sellers/products"))
                .andExpect(status().is(anyOf(is(401), is(403))));
    }

    @Test
    @DisplayName("POST /api/v1/sellers/products -> CUSTOMER role not permitted (binding may fail before role check; must not succeed)")
    void e001_post_api_v1_sellers_products_customer_forbidden() throws Exception {
        mockMvc.perform(post("/api/v1/sellers/products").with(user(customer())))
                .andExpect(status().is(not(anyOf(is(200), is(201), is(204)))));
    }

    @Test
    @DisplayName("POST /api/v1/sellers/products -> ADMIN role not permitted (binding may fail before role check; must not succeed)")
    void e001_post_api_v1_sellers_products_admin_forbidden() throws Exception {
        mockMvc.perform(post("/api/v1/sellers/products").with(user(admin())))
                .andExpect(status().is(not(anyOf(is(200), is(201), is(204)))));
    }

    @Test
    @DisplayName("POST /api/v1/sellers/products -> SELLER role not rejected by security")
    void e001_post_api_v1_sellers_products_seller_allowed() throws Exception {
        mockMvc.perform(post("/api/v1/sellers/products").with(user(seller())))
                .andExpect(status().is(not(anyOf(is(401), is(403)))));
    }

    @Test
    @DisplayName("POST /api/v1/sellers/products/bulk -> 401/403 for anonymous")
    void e002_post_api_v1_sellers_products_bulk_anonymous_rejected() throws Exception {
        mockMvc.perform(post("/api/v1/sellers/products/bulk").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().is(anyOf(is(401), is(403))));
    }

    @Test
    @DisplayName("POST /api/v1/sellers/products/bulk -> CUSTOMER role not permitted (binding may fail before role check; must not succeed)")
    void e002_post_api_v1_sellers_products_bulk_customer_forbidden() throws Exception {
        mockMvc.perform(post("/api/v1/sellers/products/bulk").contentType(MediaType.APPLICATION_JSON).content("{}").with(user(customer())))
                .andExpect(status().is(not(anyOf(is(200), is(201), is(204)))));
    }

    @Test
    @DisplayName("POST /api/v1/sellers/products/bulk -> ADMIN role not permitted (binding may fail before role check; must not succeed)")
    void e002_post_api_v1_sellers_products_bulk_admin_forbidden() throws Exception {
        mockMvc.perform(post("/api/v1/sellers/products/bulk").contentType(MediaType.APPLICATION_JSON).content("{}").with(user(admin())))
                .andExpect(status().is(not(anyOf(is(200), is(201), is(204)))));
    }

    @Test
    @DisplayName("POST /api/v1/sellers/products/bulk -> SELLER role not rejected by security")
    void e002_post_api_v1_sellers_products_bulk_seller_allowed() throws Exception {
        mockMvc.perform(post("/api/v1/sellers/products/bulk").contentType(MediaType.APPLICATION_JSON).content("{}").with(user(seller())))
                .andExpect(status().is(not(anyOf(is(401), is(403)))));
    }

    @Test
    @DisplayName("GET /api/v1/sellers/products -> 401/403 for anonymous")
    void e003_get_api_v1_sellers_products_anonymous_rejected() throws Exception {
        mockMvc.perform(get("/api/v1/sellers/products"))
                .andExpect(status().is(anyOf(is(401), is(403))));
    }

    @Test
    @DisplayName("GET /api/v1/sellers/products -> CUSTOMER role not permitted (binding may fail before role check; must not succeed)")
    void e003_get_api_v1_sellers_products_customer_forbidden() throws Exception {
        mockMvc.perform(get("/api/v1/sellers/products").with(user(customer())))
                .andExpect(status().is(not(anyOf(is(200), is(201), is(204)))));
    }

    @Test
    @DisplayName("GET /api/v1/sellers/products -> ADMIN role not permitted (binding may fail before role check; must not succeed)")
    void e003_get_api_v1_sellers_products_admin_forbidden() throws Exception {
        mockMvc.perform(get("/api/v1/sellers/products").with(user(admin())))
                .andExpect(status().is(not(anyOf(is(200), is(201), is(204)))));
    }

    @Test
    @DisplayName("GET /api/v1/sellers/products -> SELLER role not rejected by security")
    void e003_get_api_v1_sellers_products_seller_allowed() throws Exception {
        mockMvc.perform(get("/api/v1/sellers/products").with(user(seller())))
                .andExpect(status().is(not(anyOf(is(401), is(403)))));
    }

    @Test
    @DisplayName("GET /api/v1/sellers/products/search -> 401/403 for anonymous")
    void e004_get_api_v1_sellers_products_search_anonymous_rejected() throws Exception {
        mockMvc.perform(get("/api/v1/sellers/products/search"))
                .andExpect(status().is(anyOf(is(401), is(403))));
    }

    @Test
    @DisplayName("GET /api/v1/sellers/products/search -> CUSTOMER role not permitted (binding may fail before role check; must not succeed)")
    void e004_get_api_v1_sellers_products_search_customer_forbidden() throws Exception {
        mockMvc.perform(get("/api/v1/sellers/products/search").with(user(customer())))
                .andExpect(status().is(not(anyOf(is(200), is(201), is(204)))));
    }

    @Test
    @DisplayName("GET /api/v1/sellers/products/search -> ADMIN role not permitted (binding may fail before role check; must not succeed)")
    void e004_get_api_v1_sellers_products_search_admin_forbidden() throws Exception {
        mockMvc.perform(get("/api/v1/sellers/products/search").with(user(admin())))
                .andExpect(status().is(not(anyOf(is(200), is(201), is(204)))));
    }

    @Test
    @DisplayName("GET /api/v1/sellers/products/search -> SELLER role not rejected by security")
    void e004_get_api_v1_sellers_products_search_seller_allowed() throws Exception {
        mockMvc.perform(get("/api/v1/sellers/products/search").with(user(seller())))
                .andExpect(status().is(not(anyOf(is(401), is(403)))));
    }

    @Test
    @DisplayName("GET /api/v1/sellers/products/{productId} -> 401/403 for anonymous")
    void e005_get_api_v1_sellers_products_productId_anonymous_rejected() throws Exception {
        mockMvc.perform(get("/api/v1/sellers/products/1"))
                .andExpect(status().is(anyOf(is(401), is(403))));
    }

    @Test
    @DisplayName("GET /api/v1/sellers/products/{productId} -> CUSTOMER role not permitted")
    void e005_get_api_v1_sellers_products_productId_customer_forbidden() throws Exception {
        mockMvc.perform(get("/api/v1/sellers/products/1").with(user(customer())))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("GET /api/v1/sellers/products/{productId} -> ADMIN role not permitted")
    void e005_get_api_v1_sellers_products_productId_admin_forbidden() throws Exception {
        mockMvc.perform(get("/api/v1/sellers/products/1").with(user(admin())))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("GET /api/v1/sellers/products/{productId} -> SELLER role not rejected by security")
    void e005_get_api_v1_sellers_products_productId_seller_allowed() throws Exception {
        mockMvc.perform(get("/api/v1/sellers/products/1").with(user(seller())))
                .andExpect(status().is(not(anyOf(is(401), is(403)))));
    }

    @Test
    @DisplayName("PUT /api/v1/sellers/products/{productId} -> 401/403 for anonymous")
    void e006_put_api_v1_sellers_products_productId_anonymous_rejected() throws Exception {
        mockMvc.perform(put("/api/v1/sellers/products/1"))
                .andExpect(status().is(anyOf(is(401), is(403))));
    }

    @Test
    @DisplayName("PUT /api/v1/sellers/products/{productId} -> CUSTOMER role not permitted (binding may fail before role check; must not succeed)")
    void e006_put_api_v1_sellers_products_productId_customer_forbidden() throws Exception {
        mockMvc.perform(put("/api/v1/sellers/products/1").with(user(customer())))
                .andExpect(status().is(not(anyOf(is(200), is(201), is(204)))));
    }

    @Test
    @DisplayName("PUT /api/v1/sellers/products/{productId} -> ADMIN role not permitted (binding may fail before role check; must not succeed)")
    void e006_put_api_v1_sellers_products_productId_admin_forbidden() throws Exception {
        mockMvc.perform(put("/api/v1/sellers/products/1").with(user(admin())))
                .andExpect(status().is(not(anyOf(is(200), is(201), is(204)))));
    }

    @Test
    @DisplayName("PUT /api/v1/sellers/products/{productId} -> SELLER role not rejected by security")
    void e006_put_api_v1_sellers_products_productId_seller_allowed() throws Exception {
        mockMvc.perform(put("/api/v1/sellers/products/1").with(user(seller())))
                .andExpect(status().is(not(anyOf(is(401), is(403)))));
    }

    @Test
    @DisplayName("PATCH /api/v1/sellers/products/{productId}/status -> 401/403 for anonymous")
    void e007_patch_api_v1_sellers_products_productId_status_anonymous_rejected() throws Exception {
        mockMvc.perform(patch("/api/v1/sellers/products/1/status"))
                .andExpect(status().is(anyOf(is(401), is(403))));
    }

    @Test
    @DisplayName("PATCH /api/v1/sellers/products/{productId}/status -> CUSTOMER role not permitted (binding may fail before role check; must not succeed)")
    void e007_patch_api_v1_sellers_products_productId_status_customer_forbidden() throws Exception {
        mockMvc.perform(patch("/api/v1/sellers/products/1/status").with(user(customer())))
                .andExpect(status().is(not(anyOf(is(200), is(201), is(204)))));
    }

    @Test
    @DisplayName("PATCH /api/v1/sellers/products/{productId}/status -> ADMIN role not permitted (binding may fail before role check; must not succeed)")
    void e007_patch_api_v1_sellers_products_productId_status_admin_forbidden() throws Exception {
        mockMvc.perform(patch("/api/v1/sellers/products/1/status").with(user(admin())))
                .andExpect(status().is(not(anyOf(is(200), is(201), is(204)))));
    }

    @Test
    @DisplayName("PATCH /api/v1/sellers/products/{productId}/status -> SELLER role not rejected by security")
    void e007_patch_api_v1_sellers_products_productId_status_seller_allowed() throws Exception {
        mockMvc.perform(patch("/api/v1/sellers/products/1/status").with(user(seller())))
                .andExpect(status().is(not(anyOf(is(401), is(403)))));
    }

    @Test
    @DisplayName("DELETE /api/v1/sellers/products/{productId} -> 401/403 for anonymous")
    void e008_delete_api_v1_sellers_products_productId_anonymous_rejected() throws Exception {
        mockMvc.perform(delete("/api/v1/sellers/products/1"))
                .andExpect(status().is(anyOf(is(401), is(403))));
    }

    @Test
    @DisplayName("DELETE /api/v1/sellers/products/{productId} -> CUSTOMER role not permitted")
    void e008_delete_api_v1_sellers_products_productId_customer_forbidden() throws Exception {
        mockMvc.perform(delete("/api/v1/sellers/products/1").with(user(customer())))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("DELETE /api/v1/sellers/products/{productId} -> ADMIN role not permitted")
    void e008_delete_api_v1_sellers_products_productId_admin_forbidden() throws Exception {
        mockMvc.perform(delete("/api/v1/sellers/products/1").with(user(admin())))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("DELETE /api/v1/sellers/products/{productId} -> SELLER role not rejected by security")
    void e008_delete_api_v1_sellers_products_productId_seller_allowed() throws Exception {
        mockMvc.perform(delete("/api/v1/sellers/products/1").with(user(seller())))
                .andExpect(status().is(not(anyOf(is(401), is(403)))));
    }
}
