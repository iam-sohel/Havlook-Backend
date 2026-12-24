package com.gesmio.havlook.discount_module;

import com.gesmio.havlook.auth_module.config.SecurityConfig;
import com.gesmio.havlook.auth_module.repository.RefreshTokenRepository;
import com.gesmio.havlook.auth_module.util.JwtAuthenticationFilter;
import com.gesmio.havlook.auth_module.util.JwtUtil;
import com.gesmio.havlook.auth_module.security.CustomUserDetails;
import com.gesmio.havlook.user_module.entity.Role;
import com.gesmio.havlook.user_module.entity.User;
import com.gesmio.havlook.user_module.repository.UserRepository;
import com.gesmio.havlook.common.dto.CommonResponseDto;
import com.gesmio.havlook.discount_module.dto.ProductVariantDiscountResponse;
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
 * Authorization matrix for ProductVariantDiscountController, generated from the controller's mappings and
 * @PreAuthorize rules. Verifies access control per endpoint; business behaviour
 * is covered in separate service/controller tests.
 */
@WebMvcTest(controllers = ProductVariantDiscountController.class)
@Import({SecurityConfig.class, JwtAuthenticationFilter.class})
@ActiveProfiles("test")
@DisplayName("ProductVariantDiscountController authorization matrix")
class ProductVariantDiscountControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private RefreshTokenRepository refreshTokenRepository;

    @MockitoBean
    private JwtUtil jwtUtil;

    @MockitoBean
    private UserRepository userRepository;

    @MockitoBean
    private ProductVariantDiscountService productVariantDiscountService;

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
    @DisplayName("GET /api/v1/product-variant-discounts/variant/{productVariantId}/current -> 401/403 for anonymous")
    void e001_get_api_v1_product_variant_discounts_variant_productVariantId_current_anonymous_rejected() throws Exception {
        mockMvc.perform(get("/api/v1/product-variant-discounts/variant/1/current"))
                .andExpect(status().is(anyOf(is(401), is(403))));
    }

    @Test
    @DisplayName("GET /api/v1/product-variant-discounts/variant/{productVariantId}/current -> authenticated CUSTOMER not rejected")
    void e001_get_api_v1_product_variant_discounts_variant_productVariantId_current_customer_authenticated() throws Exception {
        mockMvc.perform(get("/api/v1/product-variant-discounts/variant/1/current").with(user(customer())))
                .andExpect(status().is(not(anyOf(is(401), is(403)))));
    }

    @Test
    @DisplayName("GET /api/v1/product-variant-discounts/variant/{productVariantId}/current -> authenticated SELLER not rejected")
    void e001_get_api_v1_product_variant_discounts_variant_productVariantId_current_seller_authenticated() throws Exception {
        mockMvc.perform(get("/api/v1/product-variant-discounts/variant/1/current").with(user(seller())))
                .andExpect(status().is(not(anyOf(is(401), is(403)))));
    }

    @Test
    @DisplayName("GET /api/v1/product-variant-discounts/variant/{productVariantId}/current -> authenticated ADMIN not rejected")
    void e001_get_api_v1_product_variant_discounts_variant_productVariantId_current_admin_authenticated() throws Exception {
        mockMvc.perform(get("/api/v1/product-variant-discounts/variant/1/current").with(user(admin())))
                .andExpect(status().is(not(anyOf(is(401), is(403)))));
    }
}
