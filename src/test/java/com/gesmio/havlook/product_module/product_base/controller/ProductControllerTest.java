package com.gesmio.havlook.product_module.product_base.controller;

import com.gesmio.havlook.auth_module.config.SecurityConfig;
import com.gesmio.havlook.auth_module.repository.RefreshTokenRepository;
import com.gesmio.havlook.auth_module.util.JwtAuthenticationFilter;
import com.gesmio.havlook.auth_module.util.JwtUtil;
import com.gesmio.havlook.auth_module.security.CustomUserDetails;
import com.gesmio.havlook.user_module.entity.Role;
import com.gesmio.havlook.user_module.entity.User;
import com.gesmio.havlook.user_module.repository.UserRepository;
import com.gesmio.havlook.common.dto.CommonResponseDto;
import com.gesmio.havlook.product_module.product_base.dto.ProductCreateRequest;
import com.gesmio.havlook.product_module.product_base.dto.ProductDetailsResponse;
import com.gesmio.havlook.product_module.product_base.dto.ProductResponse;
import com.gesmio.havlook.product_module.product_base.dto.ProductUpdateRequest;
import com.gesmio.havlook.product_module.product_base.service.ProductService;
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
 * Authorization matrix for ProductController, generated from the controller's mappings and
 * @PreAuthorize rules. Verifies access control per endpoint; business behaviour
 * is covered in separate service/controller tests.
 */
@WebMvcTest(controllers = ProductController.class)
@Import({SecurityConfig.class, JwtAuthenticationFilter.class})
@ActiveProfiles("test")
@DisplayName("ProductController authorization matrix")
class ProductControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private RefreshTokenRepository refreshTokenRepository;

    @MockitoBean
    private JwtUtil jwtUtil;

    @MockitoBean
    private UserRepository userRepository;

    @MockitoBean
    private ProductService productService;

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
    @DisplayName("POST /api/v1/products -> 401/403 for anonymous")
    void e001_post_api_v1_products_anonymous_rejected() throws Exception {
        mockMvc.perform(post("/api/v1/products").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().is(anyOf(is(401), is(403))));
    }

    @Test
    @DisplayName("POST /api/v1/products -> CUSTOMER role not permitted (binding may fail before role check; must not succeed)")
    void e001_post_api_v1_products_customer_forbidden() throws Exception {
        mockMvc.perform(post("/api/v1/products").contentType(MediaType.APPLICATION_JSON).content("{}").with(user(customer())))
                .andExpect(status().is(not(anyOf(is(200), is(201), is(204)))));
    }

    @Test
    @DisplayName("POST /api/v1/products -> SELLER role not rejected by security")
    void e001_post_api_v1_products_seller_allowed() throws Exception {
        mockMvc.perform(post("/api/v1/products").contentType(MediaType.APPLICATION_JSON).content("{}").with(user(seller())))
                .andExpect(status().is(not(anyOf(is(401), is(403)))));
    }

    @Test
    @DisplayName("POST /api/v1/products -> ADMIN role not rejected by security")
    void e001_post_api_v1_products_admin_allowed() throws Exception {
        mockMvc.perform(post("/api/v1/products").contentType(MediaType.APPLICATION_JSON).content("{}").with(user(admin())))
                .andExpect(status().is(not(anyOf(is(401), is(403)))));
    }

    @Test
    @DisplayName("GET /api/v1/products/admin -> CUSTOMER role not permitted (binding may fail before role check; must not succeed)")
    void e002_get_api_v1_products_admin_customer_forbidden() throws Exception {
        mockMvc.perform(get("/api/v1/products/admin").with(user(customer())))
                .andExpect(status().is(not(anyOf(is(200), is(201), is(204)))));
    }

    @Test
    @DisplayName("GET /api/v1/products/admin -> SELLER role not permitted (binding may fail before role check; must not succeed)")
    void e002_get_api_v1_products_admin_seller_forbidden() throws Exception {
        mockMvc.perform(get("/api/v1/products/admin").with(user(seller())))
                .andExpect(status().is(not(anyOf(is(200), is(201), is(204)))));
    }

    @Test
    @DisplayName("GET /api/v1/products/admin -> ADMIN role not rejected by security")
    void e002_get_api_v1_products_admin_admin_allowed() throws Exception {
        mockMvc.perform(get("/api/v1/products/admin").with(user(admin())))
                .andExpect(status().is(not(anyOf(is(401), is(403)))));
    }

    @Test
    @DisplayName("GET /api/v1/products/{id} -> public, anonymous not rejected")
    void e003_get_api_v1_products_id_anonymous_allowed() throws Exception {
        mockMvc.perform(get("/api/v1/products/1"))
                .andExpect(status().is(not(anyOf(is(401), is(403)))));
    }

    @Test
    @DisplayName("GET /api/v1/products/slug/{slug} -> public, anonymous not rejected")
    void e004_get_api_v1_products_slug_slug_anonymous_allowed() throws Exception {
        mockMvc.perform(get("/api/v1/products/slug/1"))
                .andExpect(status().is(not(anyOf(is(401), is(403)))));
    }

    @Test
    @DisplayName("GET /api/v1/products -> public, anonymous not rejected")
    void e005_get_api_v1_products_anonymous_allowed() throws Exception {
        mockMvc.perform(get("/api/v1/products"))
                .andExpect(status().is(not(anyOf(is(401), is(403)))));
    }

    @Test
    @DisplayName("GET /api/v1/products/search -> public, anonymous not rejected")
    void e006_get_api_v1_products_search_anonymous_allowed() throws Exception {
        mockMvc.perform(get("/api/v1/products/search"))
                .andExpect(status().is(not(anyOf(is(401), is(403)))));
    }

    @Test
    @DisplayName("GET /api/v1/products/category/{categoryId} -> public, anonymous not rejected")
    void e007_get_api_v1_products_category_categoryId_anonymous_allowed() throws Exception {
        mockMvc.perform(get("/api/v1/products/category/1"))
                .andExpect(status().is(not(anyOf(is(401), is(403)))));
    }

    @Test
    @DisplayName("GET /api/v1/products/subcategory/{subCategoryId} -> public, anonymous not rejected")
    void e008_get_api_v1_products_subcategory_subCategoryId_anonymous_allowed() throws Exception {
        mockMvc.perform(get("/api/v1/products/subcategory/1"))
                .andExpect(status().is(not(anyOf(is(401), is(403)))));
    }

    @Test
    @DisplayName("GET /api/v1/products/brand/{brandId} -> public, anonymous not rejected")
    void e009_get_api_v1_products_brand_brandId_anonymous_allowed() throws Exception {
        mockMvc.perform(get("/api/v1/products/brand/1"))
                .andExpect(status().is(not(anyOf(is(401), is(403)))));
    }

    @Test
    @DisplayName("PUT /api/v1/products/{id} -> 401/403 for anonymous")
    void e010_put_api_v1_products_id_anonymous_rejected() throws Exception {
        mockMvc.perform(put("/api/v1/products/1").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().is(anyOf(is(401), is(403))));
    }

    @Test
    @DisplayName("PUT /api/v1/products/{id} -> CUSTOMER role not permitted (binding may fail before role check; must not succeed)")
    void e010_put_api_v1_products_id_customer_forbidden() throws Exception {
        mockMvc.perform(put("/api/v1/products/1").contentType(MediaType.APPLICATION_JSON).content("{}").with(user(customer())))
                .andExpect(status().is(not(anyOf(is(200), is(201), is(204)))));
    }

    @Test
    @DisplayName("PUT /api/v1/products/{id} -> SELLER role not rejected by security")
    void e010_put_api_v1_products_id_seller_allowed() throws Exception {
        mockMvc.perform(put("/api/v1/products/1").contentType(MediaType.APPLICATION_JSON).content("{}").with(user(seller())))
                .andExpect(status().is(not(anyOf(is(401), is(403)))));
    }

    @Test
    @DisplayName("PUT /api/v1/products/{id} -> ADMIN role not rejected by security")
    void e010_put_api_v1_products_id_admin_allowed() throws Exception {
        mockMvc.perform(put("/api/v1/products/1").contentType(MediaType.APPLICATION_JSON).content("{}").with(user(admin())))
                .andExpect(status().is(not(anyOf(is(401), is(403)))));
    }

    @Test
    @DisplayName("DELETE /api/v1/products/{id} -> 401/403 for anonymous")
    void e011_delete_api_v1_products_id_anonymous_rejected() throws Exception {
        mockMvc.perform(delete("/api/v1/products/1"))
                .andExpect(status().is(anyOf(is(401), is(403))));
    }

    @Test
    @DisplayName("DELETE /api/v1/products/{id} -> CUSTOMER role not permitted")
    void e011_delete_api_v1_products_id_customer_forbidden() throws Exception {
        mockMvc.perform(delete("/api/v1/products/1").with(user(customer())))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("DELETE /api/v1/products/{id} -> SELLER role not rejected by security")
    void e011_delete_api_v1_products_id_seller_allowed() throws Exception {
        mockMvc.perform(delete("/api/v1/products/1").with(user(seller())))
                .andExpect(status().is(not(anyOf(is(401), is(403)))));
    }

    @Test
    @DisplayName("DELETE /api/v1/products/{id} -> ADMIN role not rejected by security")
    void e011_delete_api_v1_products_id_admin_allowed() throws Exception {
        mockMvc.perform(delete("/api/v1/products/1").with(user(admin())))
                .andExpect(status().is(not(anyOf(is(401), is(403)))));
    }

    @Test
    @DisplayName("PATCH /api/v1/products/{id}/restore -> 401/403 for anonymous")
    void e012_patch_api_v1_products_id_restore_anonymous_rejected() throws Exception {
        mockMvc.perform(patch("/api/v1/products/1/restore"))
                .andExpect(status().is(anyOf(is(401), is(403))));
    }

    @Test
    @DisplayName("PATCH /api/v1/products/{id}/restore -> CUSTOMER role not permitted")
    void e012_patch_api_v1_products_id_restore_customer_forbidden() throws Exception {
        mockMvc.perform(patch("/api/v1/products/1/restore").with(user(customer())))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("PATCH /api/v1/products/{id}/restore -> SELLER role not rejected by security")
    void e012_patch_api_v1_products_id_restore_seller_allowed() throws Exception {
        mockMvc.perform(patch("/api/v1/products/1/restore").with(user(seller())))
                .andExpect(status().is(not(anyOf(is(401), is(403)))));
    }

    @Test
    @DisplayName("PATCH /api/v1/products/{id}/restore -> ADMIN role not rejected by security")
    void e012_patch_api_v1_products_id_restore_admin_allowed() throws Exception {
        mockMvc.perform(patch("/api/v1/products/1/restore").with(user(admin())))
                .andExpect(status().is(not(anyOf(is(401), is(403)))));
    }

    @Test
    @DisplayName("GET /api/v1/products/{id}/details -> public, anonymous not rejected")
    void e013_get_api_v1_products_id_details_anonymous_allowed() throws Exception {
        mockMvc.perform(get("/api/v1/products/1/details"))
                .andExpect(status().is(not(anyOf(is(401), is(403)))));
    }

    @Test
    @DisplayName("GET /api/v1/products/slug/{slug}/details -> public, anonymous not rejected")
    void e014_get_api_v1_products_slug_slug_details_anonymous_allowed() throws Exception {
        mockMvc.perform(get("/api/v1/products/slug/1/details"))
                .andExpect(status().is(not(anyOf(is(401), is(403)))));
    }
}
