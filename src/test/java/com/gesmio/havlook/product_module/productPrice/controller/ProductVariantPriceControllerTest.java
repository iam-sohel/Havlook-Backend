package com.gesmio.havlook.product_module.productPrice.controller;

import com.gesmio.havlook.auth_module.config.SecurityConfig;
import com.gesmio.havlook.auth_module.repository.RefreshTokenRepository;
import com.gesmio.havlook.auth_module.util.JwtAuthenticationFilter;
import com.gesmio.havlook.auth_module.util.JwtUtil;
import com.gesmio.havlook.auth_module.security.CustomUserDetails;
import com.gesmio.havlook.user_module.entity.Role;
import com.gesmio.havlook.user_module.entity.User;
import com.gesmio.havlook.user_module.repository.UserRepository;
import com.gesmio.havlook.common.dto.CommonResponseDto;
import com.gesmio.havlook.product_module.productPrice.dto.ProductVariantPriceCreateRequest;
import com.gesmio.havlook.product_module.productPrice.dto.ProductVariantPriceResponse;
import com.gesmio.havlook.product_module.productPrice.dto.ProductVariantPriceUpdateRequest;
import com.gesmio.havlook.product_module.productPrice.service.ProductVariantPriceService;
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
 * Authorization matrix for ProductVariantPriceController, generated from the controller's mappings and
 * @PreAuthorize rules. Verifies access control per endpoint; business behaviour
 * is covered in separate service/controller tests.
 */
@WebMvcTest(controllers = ProductVariantPriceController.class)
@Import({SecurityConfig.class, JwtAuthenticationFilter.class})
@ActiveProfiles("test")
@DisplayName("ProductVariantPriceController authorization matrix")
class ProductVariantPriceControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private RefreshTokenRepository refreshTokenRepository;

    @MockitoBean
    private JwtUtil jwtUtil;

    @MockitoBean
    private UserRepository userRepository;

    @MockitoBean
    private ProductVariantPriceService productVariantPriceService;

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
    @DisplayName("POST /api/v1/product-variant-prices/variant/{productVariantId} -> 401/403 for anonymous")
    void e001_post_api_v1_product_variant_prices_variant_productVariantId_anonymous_rejected() throws Exception {
        mockMvc.perform(post("/api/v1/product-variant-prices/variant/1").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().is(anyOf(is(401), is(403))));
    }

    @Test
    @DisplayName("POST /api/v1/product-variant-prices/variant/{productVariantId} -> CUSTOMER role not permitted (binding may fail before role check; must not succeed)")
    void e001_post_api_v1_product_variant_prices_variant_productVariantId_customer_forbidden() throws Exception {
        mockMvc.perform(post("/api/v1/product-variant-prices/variant/1").contentType(MediaType.APPLICATION_JSON).content("{}").with(user(customer())))
                .andExpect(status().is(not(anyOf(is(200), is(201), is(204)))));
    }

    @Test
    @DisplayName("POST /api/v1/product-variant-prices/variant/{productVariantId} -> SELLER role not rejected by security")
    void e001_post_api_v1_product_variant_prices_variant_productVariantId_seller_allowed() throws Exception {
        mockMvc.perform(post("/api/v1/product-variant-prices/variant/1").contentType(MediaType.APPLICATION_JSON).content("{}").with(user(seller())))
                .andExpect(status().is(not(anyOf(is(401), is(403)))));
    }

    @Test
    @DisplayName("POST /api/v1/product-variant-prices/variant/{productVariantId} -> ADMIN role not rejected by security")
    void e001_post_api_v1_product_variant_prices_variant_productVariantId_admin_allowed() throws Exception {
        mockMvc.perform(post("/api/v1/product-variant-prices/variant/1").contentType(MediaType.APPLICATION_JSON).content("{}").with(user(admin())))
                .andExpect(status().is(not(anyOf(is(401), is(403)))));
    }

    @Test
    @DisplayName("GET /api/v1/product-variant-prices/{id} -> 401/403 for anonymous")
    void e002_get_api_v1_product_variant_prices_id_anonymous_rejected() throws Exception {
        mockMvc.perform(get("/api/v1/product-variant-prices/1"))
                .andExpect(status().is(anyOf(is(401), is(403))));
    }

    @Test
    @DisplayName("GET /api/v1/product-variant-prices/{id} -> authenticated CUSTOMER not rejected")
    void e002_get_api_v1_product_variant_prices_id_customer_authenticated() throws Exception {
        mockMvc.perform(get("/api/v1/product-variant-prices/1").with(user(customer())))
                .andExpect(status().is(not(anyOf(is(401), is(403)))));
    }

    @Test
    @DisplayName("GET /api/v1/product-variant-prices/{id} -> authenticated SELLER not rejected")
    void e002_get_api_v1_product_variant_prices_id_seller_authenticated() throws Exception {
        mockMvc.perform(get("/api/v1/product-variant-prices/1").with(user(seller())))
                .andExpect(status().is(not(anyOf(is(401), is(403)))));
    }

    @Test
    @DisplayName("GET /api/v1/product-variant-prices/{id} -> authenticated ADMIN not rejected")
    void e002_get_api_v1_product_variant_prices_id_admin_authenticated() throws Exception {
        mockMvc.perform(get("/api/v1/product-variant-prices/1").with(user(admin())))
                .andExpect(status().is(not(anyOf(is(401), is(403)))));
    }

    @Test
    @DisplayName("GET /api/v1/product-variant-prices/variant/{productVariantId} -> 401/403 for anonymous")
    void e003_get_api_v1_product_variant_prices_variant_productVariantId_anonymous_rejected() throws Exception {
        mockMvc.perform(get("/api/v1/product-variant-prices/variant/1"))
                .andExpect(status().is(anyOf(is(401), is(403))));
    }

    @Test
    @DisplayName("GET /api/v1/product-variant-prices/variant/{productVariantId} -> authenticated CUSTOMER not rejected")
    void e003_get_api_v1_product_variant_prices_variant_productVariantId_customer_authenticated() throws Exception {
        mockMvc.perform(get("/api/v1/product-variant-prices/variant/1").with(user(customer())))
                .andExpect(status().is(not(anyOf(is(401), is(403)))));
    }

    @Test
    @DisplayName("GET /api/v1/product-variant-prices/variant/{productVariantId} -> authenticated SELLER not rejected")
    void e003_get_api_v1_product_variant_prices_variant_productVariantId_seller_authenticated() throws Exception {
        mockMvc.perform(get("/api/v1/product-variant-prices/variant/1").with(user(seller())))
                .andExpect(status().is(not(anyOf(is(401), is(403)))));
    }

    @Test
    @DisplayName("GET /api/v1/product-variant-prices/variant/{productVariantId} -> authenticated ADMIN not rejected")
    void e003_get_api_v1_product_variant_prices_variant_productVariantId_admin_authenticated() throws Exception {
        mockMvc.perform(get("/api/v1/product-variant-prices/variant/1").with(user(admin())))
                .andExpect(status().is(not(anyOf(is(401), is(403)))));
    }

    @Test
    @DisplayName("PUT /api/v1/product-variant-prices/{id} -> 401/403 for anonymous")
    void e004_put_api_v1_product_variant_prices_id_anonymous_rejected() throws Exception {
        mockMvc.perform(put("/api/v1/product-variant-prices/1").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().is(anyOf(is(401), is(403))));
    }

    @Test
    @DisplayName("PUT /api/v1/product-variant-prices/{id} -> CUSTOMER role not permitted (binding may fail before role check; must not succeed)")
    void e004_put_api_v1_product_variant_prices_id_customer_forbidden() throws Exception {
        mockMvc.perform(put("/api/v1/product-variant-prices/1").contentType(MediaType.APPLICATION_JSON).content("{}").with(user(customer())))
                .andExpect(status().is(not(anyOf(is(200), is(201), is(204)))));
    }

    @Test
    @DisplayName("PUT /api/v1/product-variant-prices/{id} -> SELLER role not rejected by security")
    void e004_put_api_v1_product_variant_prices_id_seller_allowed() throws Exception {
        mockMvc.perform(put("/api/v1/product-variant-prices/1").contentType(MediaType.APPLICATION_JSON).content("{}").with(user(seller())))
                .andExpect(status().is(not(anyOf(is(401), is(403)))));
    }

    @Test
    @DisplayName("PUT /api/v1/product-variant-prices/{id} -> ADMIN role not rejected by security")
    void e004_put_api_v1_product_variant_prices_id_admin_allowed() throws Exception {
        mockMvc.perform(put("/api/v1/product-variant-prices/1").contentType(MediaType.APPLICATION_JSON).content("{}").with(user(admin())))
                .andExpect(status().is(not(anyOf(is(401), is(403)))));
    }

    @Test
    @DisplayName("DELETE /api/v1/product-variant-prices/{id} -> 401/403 for anonymous")
    void e005_delete_api_v1_product_variant_prices_id_anonymous_rejected() throws Exception {
        mockMvc.perform(delete("/api/v1/product-variant-prices/1"))
                .andExpect(status().is(anyOf(is(401), is(403))));
    }

    @Test
    @DisplayName("DELETE /api/v1/product-variant-prices/{id} -> CUSTOMER role not permitted")
    void e005_delete_api_v1_product_variant_prices_id_customer_forbidden() throws Exception {
        mockMvc.perform(delete("/api/v1/product-variant-prices/1").with(user(customer())))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("DELETE /api/v1/product-variant-prices/{id} -> SELLER role not rejected by security")
    void e005_delete_api_v1_product_variant_prices_id_seller_allowed() throws Exception {
        mockMvc.perform(delete("/api/v1/product-variant-prices/1").with(user(seller())))
                .andExpect(status().is(not(anyOf(is(401), is(403)))));
    }

    @Test
    @DisplayName("DELETE /api/v1/product-variant-prices/{id} -> ADMIN role not rejected by security")
    void e005_delete_api_v1_product_variant_prices_id_admin_allowed() throws Exception {
        mockMvc.perform(delete("/api/v1/product-variant-prices/1").with(user(admin())))
                .andExpect(status().is(not(anyOf(is(401), is(403)))));
    }
}
