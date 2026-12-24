package com.gesmio.havlook.product_module.product_base.controller;

import com.gesmio.havlook.auth_module.config.SecurityConfig;
import com.gesmio.havlook.auth_module.repository.RefreshTokenRepository;
import com.gesmio.havlook.auth_module.util.JwtAuthenticationFilter;
import com.gesmio.havlook.auth_module.util.JwtUtil;
import com.gesmio.havlook.auth_module.security.CustomUserDetails;
import com.gesmio.havlook.user_module.entity.Role;
import com.gesmio.havlook.user_module.entity.User;
import com.gesmio.havlook.user_module.repository.UserRepository;
import com.gesmio.havlook.cart_module.CartService;
import com.gesmio.havlook.cart_module.dto.CartItemAddRequestDTO;
import com.gesmio.havlook.cart_module.dto.CartResponseDTO;
import com.gesmio.havlook.common.dto.CommonResponseDto;
import com.gesmio.havlook.product_module.product_base.dto.ProductDetailsResponse;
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
 * Authorization matrix for CustomerProductController, generated from the controller's mappings and
 * @PreAuthorize rules. Verifies access control per endpoint; business behaviour
 * is covered in separate service/controller tests.
 */
@WebMvcTest(controllers = CustomerProductController.class)
@Import({SecurityConfig.class, JwtAuthenticationFilter.class})
@ActiveProfiles("test")
@DisplayName("CustomerProductController authorization matrix")
class CustomerProductControllerTest {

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

    @MockitoBean
    private CartService cartService;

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
    @DisplayName("GET /api/v1/customer/products -> 401/403 for anonymous")
    void e001_get_api_v1_customer_products_anonymous_rejected() throws Exception {
        mockMvc.perform(get("/api/v1/customer/products"))
                .andExpect(status().is(anyOf(is(401), is(403))));
    }

    @Test
    @DisplayName("GET /api/v1/customer/products -> SELLER role not permitted (binding may fail before role check; must not succeed)")
    void e001_get_api_v1_customer_products_seller_forbidden() throws Exception {
        mockMvc.perform(get("/api/v1/customer/products").with(user(seller())))
                .andExpect(status().is(not(anyOf(is(200), is(201), is(204)))));
    }

    @Test
    @DisplayName("GET /api/v1/customer/products -> ADMIN role not permitted (binding may fail before role check; must not succeed)")
    void e001_get_api_v1_customer_products_admin_forbidden() throws Exception {
        mockMvc.perform(get("/api/v1/customer/products").with(user(admin())))
                .andExpect(status().is(not(anyOf(is(200), is(201), is(204)))));
    }

    @Test
    @DisplayName("GET /api/v1/customer/products -> CUSTOMER role not rejected by security")
    void e001_get_api_v1_customer_products_customer_allowed() throws Exception {
        mockMvc.perform(get("/api/v1/customer/products").with(user(customer())))
                .andExpect(status().is(not(anyOf(is(401), is(403)))));
    }

    @Test
    @DisplayName("GET /api/v1/customer/products/{productId} -> 401/403 for anonymous")
    void e002_get_api_v1_customer_products_productId_anonymous_rejected() throws Exception {
        mockMvc.perform(get("/api/v1/customer/products/1"))
                .andExpect(status().is(anyOf(is(401), is(403))));
    }

    @Test
    @DisplayName("GET /api/v1/customer/products/{productId} -> SELLER role not permitted")
    void e002_get_api_v1_customer_products_productId_seller_forbidden() throws Exception {
        mockMvc.perform(get("/api/v1/customer/products/1").with(user(seller())))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("GET /api/v1/customer/products/{productId} -> ADMIN role not permitted")
    void e002_get_api_v1_customer_products_productId_admin_forbidden() throws Exception {
        mockMvc.perform(get("/api/v1/customer/products/1").with(user(admin())))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("GET /api/v1/customer/products/{productId} -> CUSTOMER role not rejected by security")
    void e002_get_api_v1_customer_products_productId_customer_allowed() throws Exception {
        mockMvc.perform(get("/api/v1/customer/products/1").with(user(customer())))
                .andExpect(status().is(not(anyOf(is(401), is(403)))));
    }

    @Test
    @DisplayName("POST /api/v1/customer/cart/items -> 401/403 for anonymous")
    void e003_post_api_v1_customer_cart_items_anonymous_rejected() throws Exception {
        mockMvc.perform(post("/api/v1/customer/cart/items").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().is(anyOf(is(401), is(403))));
    }

    @Test
    @DisplayName("POST /api/v1/customer/cart/items -> SELLER role not permitted (binding may fail before role check; must not succeed)")
    void e003_post_api_v1_customer_cart_items_seller_forbidden() throws Exception {
        mockMvc.perform(post("/api/v1/customer/cart/items").contentType(MediaType.APPLICATION_JSON).content("{}").with(user(seller())))
                .andExpect(status().is(not(anyOf(is(200), is(201), is(204)))));
    }

    @Test
    @DisplayName("POST /api/v1/customer/cart/items -> ADMIN role not permitted (binding may fail before role check; must not succeed)")
    void e003_post_api_v1_customer_cart_items_admin_forbidden() throws Exception {
        mockMvc.perform(post("/api/v1/customer/cart/items").contentType(MediaType.APPLICATION_JSON).content("{}").with(user(admin())))
                .andExpect(status().is(not(anyOf(is(200), is(201), is(204)))));
    }

    @Test
    @DisplayName("POST /api/v1/customer/cart/items -> CUSTOMER role not rejected by security")
    void e003_post_api_v1_customer_cart_items_customer_allowed() throws Exception {
        mockMvc.perform(post("/api/v1/customer/cart/items").contentType(MediaType.APPLICATION_JSON).content("{}").with(user(customer())))
                .andExpect(status().is(not(anyOf(is(401), is(403)))));
    }

    @Test
    @DisplayName("GET /api/v1/customer/cart -> 401/403 for anonymous")
    void e004_get_api_v1_customer_cart_anonymous_rejected() throws Exception {
        mockMvc.perform(get("/api/v1/customer/cart"))
                .andExpect(status().is(anyOf(is(401), is(403))));
    }

    @Test
    @DisplayName("GET /api/v1/customer/cart -> SELLER role not permitted")
    void e004_get_api_v1_customer_cart_seller_forbidden() throws Exception {
        mockMvc.perform(get("/api/v1/customer/cart").with(user(seller())))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("GET /api/v1/customer/cart -> ADMIN role not permitted")
    void e004_get_api_v1_customer_cart_admin_forbidden() throws Exception {
        mockMvc.perform(get("/api/v1/customer/cart").with(user(admin())))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("GET /api/v1/customer/cart -> CUSTOMER role not rejected by security")
    void e004_get_api_v1_customer_cart_customer_allowed() throws Exception {
        mockMvc.perform(get("/api/v1/customer/cart").with(user(customer())))
                .andExpect(status().is(not(anyOf(is(401), is(403)))));
    }
}
