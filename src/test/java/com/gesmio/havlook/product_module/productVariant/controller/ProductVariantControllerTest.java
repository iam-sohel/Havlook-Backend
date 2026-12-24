package com.gesmio.havlook.product_module.productVariant.controller;

import com.gesmio.havlook.auth_module.config.SecurityConfig;
import com.gesmio.havlook.auth_module.repository.RefreshTokenRepository;
import com.gesmio.havlook.auth_module.util.JwtAuthenticationFilter;
import com.gesmio.havlook.auth_module.util.JwtUtil;
import com.gesmio.havlook.auth_module.security.CustomUserDetails;
import com.gesmio.havlook.user_module.entity.Role;
import com.gesmio.havlook.user_module.entity.User;
import com.gesmio.havlook.user_module.repository.UserRepository;
import com.gesmio.havlook.common.dto.CommonResponseDto;
import com.gesmio.havlook.product_module.productVariant.dto.ProductVariantCreateRequest;
import com.gesmio.havlook.product_module.productVariant.dto.ProductVariantResponse;
import com.gesmio.havlook.product_module.productVariant.dto.ProductVariantUpdateRequest;
import com.gesmio.havlook.product_module.productVariant.service.ProductVariantService;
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
 * Authorization matrix for ProductVariantController, generated from the controller's mappings and
 * @PreAuthorize rules. Verifies access control per endpoint; business behaviour
 * is covered in separate service/controller tests.
 */
@WebMvcTest(controllers = ProductVariantController.class)
@Import({SecurityConfig.class, JwtAuthenticationFilter.class})
@ActiveProfiles("test")
@DisplayName("ProductVariantController authorization matrix")
class ProductVariantControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private RefreshTokenRepository refreshTokenRepository;

    @MockitoBean
    private JwtUtil jwtUtil;

    @MockitoBean
    private UserRepository userRepository;

    @MockitoBean
    private ProductVariantService productVariantService;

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
    @DisplayName("POST /api/v1/product-variants -> 401/403 for anonymous")
    void e001_post_api_v1_product_variants_anonymous_rejected() throws Exception {
        mockMvc.perform(post("/api/v1/product-variants").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().is(anyOf(is(401), is(403))));
    }

    @Test
    @DisplayName("POST /api/v1/product-variants -> CUSTOMER role not permitted (binding may fail before role check; must not succeed)")
    void e001_post_api_v1_product_variants_customer_forbidden() throws Exception {
        mockMvc.perform(post("/api/v1/product-variants").contentType(MediaType.APPLICATION_JSON).content("{}").with(user(customer())))
                .andExpect(status().is(not(anyOf(is(200), is(201), is(204)))));
    }

    @Test
    @DisplayName("POST /api/v1/product-variants -> SELLER role not rejected by security")
    void e001_post_api_v1_product_variants_seller_allowed() throws Exception {
        mockMvc.perform(post("/api/v1/product-variants").contentType(MediaType.APPLICATION_JSON).content("{}").with(user(seller())))
                .andExpect(status().is(not(anyOf(is(401), is(403)))));
    }

    @Test
    @DisplayName("POST /api/v1/product-variants -> ADMIN role not rejected by security")
    void e001_post_api_v1_product_variants_admin_allowed() throws Exception {
        mockMvc.perform(post("/api/v1/product-variants").contentType(MediaType.APPLICATION_JSON).content("{}").with(user(admin())))
                .andExpect(status().is(not(anyOf(is(401), is(403)))));
    }

    @Test
    @DisplayName("GET /api/v1/product-variants/{id} -> 401/403 for anonymous")
    void e002_get_api_v1_product_variants_id_anonymous_rejected() throws Exception {
        mockMvc.perform(get("/api/v1/product-variants/1"))
                .andExpect(status().is(anyOf(is(401), is(403))));
    }

    @Test
    @DisplayName("GET /api/v1/product-variants/{id} -> authenticated CUSTOMER not rejected")
    void e002_get_api_v1_product_variants_id_customer_authenticated() throws Exception {
        mockMvc.perform(get("/api/v1/product-variants/1").with(user(customer())))
                .andExpect(status().is(not(anyOf(is(401), is(403)))));
    }

    @Test
    @DisplayName("GET /api/v1/product-variants/{id} -> authenticated SELLER not rejected")
    void e002_get_api_v1_product_variants_id_seller_authenticated() throws Exception {
        mockMvc.perform(get("/api/v1/product-variants/1").with(user(seller())))
                .andExpect(status().is(not(anyOf(is(401), is(403)))));
    }

    @Test
    @DisplayName("GET /api/v1/product-variants/{id} -> authenticated ADMIN not rejected")
    void e002_get_api_v1_product_variants_id_admin_authenticated() throws Exception {
        mockMvc.perform(get("/api/v1/product-variants/1").with(user(admin())))
                .andExpect(status().is(not(anyOf(is(401), is(403)))));
    }

    @Test
    @DisplayName("GET /api/v1/product-variants/sku/{sku} -> 401/403 for anonymous")
    void e003_get_api_v1_product_variants_sku_sku_anonymous_rejected() throws Exception {
        mockMvc.perform(get("/api/v1/product-variants/sku/1"))
                .andExpect(status().is(anyOf(is(401), is(403))));
    }

    @Test
    @DisplayName("GET /api/v1/product-variants/sku/{sku} -> authenticated CUSTOMER not rejected")
    void e003_get_api_v1_product_variants_sku_sku_customer_authenticated() throws Exception {
        mockMvc.perform(get("/api/v1/product-variants/sku/1").with(user(customer())))
                .andExpect(status().is(not(anyOf(is(401), is(403)))));
    }

    @Test
    @DisplayName("GET /api/v1/product-variants/sku/{sku} -> authenticated SELLER not rejected")
    void e003_get_api_v1_product_variants_sku_sku_seller_authenticated() throws Exception {
        mockMvc.perform(get("/api/v1/product-variants/sku/1").with(user(seller())))
                .andExpect(status().is(not(anyOf(is(401), is(403)))));
    }

    @Test
    @DisplayName("GET /api/v1/product-variants/sku/{sku} -> authenticated ADMIN not rejected")
    void e003_get_api_v1_product_variants_sku_sku_admin_authenticated() throws Exception {
        mockMvc.perform(get("/api/v1/product-variants/sku/1").with(user(admin())))
                .andExpect(status().is(not(anyOf(is(401), is(403)))));
    }

    @Test
    @DisplayName("GET /api/v1/product-variants/product/{productId} -> 401/403 for anonymous")
    void e004_get_api_v1_product_variants_product_productId_anonymous_rejected() throws Exception {
        mockMvc.perform(get("/api/v1/product-variants/product/1"))
                .andExpect(status().is(anyOf(is(401), is(403))));
    }

    @Test
    @DisplayName("GET /api/v1/product-variants/product/{productId} -> CUSTOMER role not permitted")
    void e004_get_api_v1_product_variants_product_productId_customer_forbidden() throws Exception {
        mockMvc.perform(get("/api/v1/product-variants/product/1").with(user(customer())))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("GET /api/v1/product-variants/product/{productId} -> SELLER role not rejected by security")
    void e004_get_api_v1_product_variants_product_productId_seller_allowed() throws Exception {
        mockMvc.perform(get("/api/v1/product-variants/product/1").with(user(seller())))
                .andExpect(status().is(not(anyOf(is(401), is(403)))));
    }

    @Test
    @DisplayName("GET /api/v1/product-variants/product/{productId} -> ADMIN role not rejected by security")
    void e004_get_api_v1_product_variants_product_productId_admin_allowed() throws Exception {
        mockMvc.perform(get("/api/v1/product-variants/product/1").with(user(admin())))
                .andExpect(status().is(not(anyOf(is(401), is(403)))));
    }

    @Test
    @DisplayName("GET /api/v1/product-variants/product/{productId}/active -> 401/403 for anonymous")
    void e005_get_api_v1_product_variants_product_productId_active_anonymous_rejected() throws Exception {
        mockMvc.perform(get("/api/v1/product-variants/product/1/active"))
                .andExpect(status().is(anyOf(is(401), is(403))));
    }

    @Test
    @DisplayName("GET /api/v1/product-variants/product/{productId}/active -> authenticated CUSTOMER not rejected")
    void e005_get_api_v1_product_variants_product_productId_active_customer_authenticated() throws Exception {
        mockMvc.perform(get("/api/v1/product-variants/product/1/active").with(user(customer())))
                .andExpect(status().is(not(anyOf(is(401), is(403)))));
    }

    @Test
    @DisplayName("GET /api/v1/product-variants/product/{productId}/active -> authenticated SELLER not rejected")
    void e005_get_api_v1_product_variants_product_productId_active_seller_authenticated() throws Exception {
        mockMvc.perform(get("/api/v1/product-variants/product/1/active").with(user(seller())))
                .andExpect(status().is(not(anyOf(is(401), is(403)))));
    }

    @Test
    @DisplayName("GET /api/v1/product-variants/product/{productId}/active -> authenticated ADMIN not rejected")
    void e005_get_api_v1_product_variants_product_productId_active_admin_authenticated() throws Exception {
        mockMvc.perform(get("/api/v1/product-variants/product/1/active").with(user(admin())))
                .andExpect(status().is(not(anyOf(is(401), is(403)))));
    }

    @Test
    @DisplayName("PUT /api/v1/product-variants/{id} -> 401/403 for anonymous")
    void e006_put_api_v1_product_variants_id_anonymous_rejected() throws Exception {
        mockMvc.perform(put("/api/v1/product-variants/1").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().is(anyOf(is(401), is(403))));
    }

    @Test
    @DisplayName("PUT /api/v1/product-variants/{id} -> CUSTOMER role not permitted (binding may fail before role check; must not succeed)")
    void e006_put_api_v1_product_variants_id_customer_forbidden() throws Exception {
        mockMvc.perform(put("/api/v1/product-variants/1").contentType(MediaType.APPLICATION_JSON).content("{}").with(user(customer())))
                .andExpect(status().is(not(anyOf(is(200), is(201), is(204)))));
    }

    @Test
    @DisplayName("PUT /api/v1/product-variants/{id} -> SELLER role not rejected by security")
    void e006_put_api_v1_product_variants_id_seller_allowed() throws Exception {
        mockMvc.perform(put("/api/v1/product-variants/1").contentType(MediaType.APPLICATION_JSON).content("{}").with(user(seller())))
                .andExpect(status().is(not(anyOf(is(401), is(403)))));
    }

    @Test
    @DisplayName("PUT /api/v1/product-variants/{id} -> ADMIN role not rejected by security")
    void e006_put_api_v1_product_variants_id_admin_allowed() throws Exception {
        mockMvc.perform(put("/api/v1/product-variants/1").contentType(MediaType.APPLICATION_JSON).content("{}").with(user(admin())))
                .andExpect(status().is(not(anyOf(is(401), is(403)))));
    }

    @Test
    @DisplayName("PATCH /api/v1/product-variants/{id}/deactivate -> 401/403 for anonymous")
    void e007_patch_api_v1_product_variants_id_deactivate_anonymous_rejected() throws Exception {
        mockMvc.perform(patch("/api/v1/product-variants/1/deactivate"))
                .andExpect(status().is(anyOf(is(401), is(403))));
    }

    @Test
    @DisplayName("PATCH /api/v1/product-variants/{id}/deactivate -> CUSTOMER role not permitted")
    void e007_patch_api_v1_product_variants_id_deactivate_customer_forbidden() throws Exception {
        mockMvc.perform(patch("/api/v1/product-variants/1/deactivate").with(user(customer())))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("PATCH /api/v1/product-variants/{id}/deactivate -> SELLER role not rejected by security")
    void e007_patch_api_v1_product_variants_id_deactivate_seller_allowed() throws Exception {
        mockMvc.perform(patch("/api/v1/product-variants/1/deactivate").with(user(seller())))
                .andExpect(status().is(not(anyOf(is(401), is(403)))));
    }

    @Test
    @DisplayName("PATCH /api/v1/product-variants/{id}/deactivate -> ADMIN role not rejected by security")
    void e007_patch_api_v1_product_variants_id_deactivate_admin_allowed() throws Exception {
        mockMvc.perform(patch("/api/v1/product-variants/1/deactivate").with(user(admin())))
                .andExpect(status().is(not(anyOf(is(401), is(403)))));
    }

    @Test
    @DisplayName("PATCH /api/v1/product-variants/{id}/restore -> 401/403 for anonymous")
    void e008_patch_api_v1_product_variants_id_restore_anonymous_rejected() throws Exception {
        mockMvc.perform(patch("/api/v1/product-variants/1/restore"))
                .andExpect(status().is(anyOf(is(401), is(403))));
    }

    @Test
    @DisplayName("PATCH /api/v1/product-variants/{id}/restore -> CUSTOMER role not permitted")
    void e008_patch_api_v1_product_variants_id_restore_customer_forbidden() throws Exception {
        mockMvc.perform(patch("/api/v1/product-variants/1/restore").with(user(customer())))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("PATCH /api/v1/product-variants/{id}/restore -> SELLER role not rejected by security")
    void e008_patch_api_v1_product_variants_id_restore_seller_allowed() throws Exception {
        mockMvc.perform(patch("/api/v1/product-variants/1/restore").with(user(seller())))
                .andExpect(status().is(not(anyOf(is(401), is(403)))));
    }

    @Test
    @DisplayName("PATCH /api/v1/product-variants/{id}/restore -> ADMIN role not rejected by security")
    void e008_patch_api_v1_product_variants_id_restore_admin_allowed() throws Exception {
        mockMvc.perform(patch("/api/v1/product-variants/1/restore").with(user(admin())))
                .andExpect(status().is(not(anyOf(is(401), is(403)))));
    }
}
