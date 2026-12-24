package com.gesmio.havlook.wishlist_module.controller;

import com.gesmio.havlook.auth_module.config.SecurityConfig;
import com.gesmio.havlook.auth_module.repository.RefreshTokenRepository;
import com.gesmio.havlook.auth_module.util.JwtAuthenticationFilter;
import com.gesmio.havlook.auth_module.util.JwtUtil;
import com.gesmio.havlook.auth_module.security.CustomUserDetails;
import com.gesmio.havlook.user_module.entity.Role;
import com.gesmio.havlook.user_module.entity.User;
import com.gesmio.havlook.user_module.repository.UserRepository;
import com.gesmio.havlook.common.dto.CommonResponseDto;
import com.gesmio.havlook.wishlist_module.dto.WishlistResponseDTO;
import com.gesmio.havlook.wishlist_module.service.WishlistService;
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
 * Authorization matrix for WishlistController, generated from the controller's mappings and
 * @PreAuthorize rules. Verifies access control per endpoint; business behaviour
 * is covered in separate service/controller tests.
 */
@WebMvcTest(controllers = WishlistController.class)
@Import({SecurityConfig.class, JwtAuthenticationFilter.class})
@ActiveProfiles("test")
@DisplayName("WishlistController authorization matrix")
class WishlistControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private RefreshTokenRepository refreshTokenRepository;

    @MockitoBean
    private JwtUtil jwtUtil;

    @MockitoBean
    private UserRepository userRepository;

    @MockitoBean
    private WishlistService wishlistService;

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
    @DisplayName("POST /api/v1/wishlist/add/{productId} -> 401/403 for anonymous")
    void e001_post_api_v1_wishlist_add_productId_anonymous_rejected() throws Exception {
        mockMvc.perform(post("/api/v1/wishlist/add/1"))
                .andExpect(status().is(anyOf(is(401), is(403))));
    }

    @Test
    @DisplayName("POST /api/v1/wishlist/add/{productId} -> SELLER role not permitted")
    void e001_post_api_v1_wishlist_add_productId_seller_forbidden() throws Exception {
        mockMvc.perform(post("/api/v1/wishlist/add/1").with(user(seller())))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("POST /api/v1/wishlist/add/{productId} -> ADMIN role not permitted")
    void e001_post_api_v1_wishlist_add_productId_admin_forbidden() throws Exception {
        mockMvc.perform(post("/api/v1/wishlist/add/1").with(user(admin())))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("POST /api/v1/wishlist/add/{productId} -> CUSTOMER role not rejected by security")
    void e001_post_api_v1_wishlist_add_productId_customer_allowed() throws Exception {
        mockMvc.perform(post("/api/v1/wishlist/add/1").with(user(customer())))
                .andExpect(status().is(not(anyOf(is(401), is(403)))));
    }

    @Test
    @DisplayName("GET /api/v1/wishlist -> 401/403 for anonymous")
    void e002_get_api_v1_wishlist_anonymous_rejected() throws Exception {
        mockMvc.perform(get("/api/v1/wishlist"))
                .andExpect(status().is(anyOf(is(401), is(403))));
    }

    @Test
    @DisplayName("GET /api/v1/wishlist -> SELLER role not permitted")
    void e002_get_api_v1_wishlist_seller_forbidden() throws Exception {
        mockMvc.perform(get("/api/v1/wishlist").with(user(seller())))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("GET /api/v1/wishlist -> ADMIN role not permitted")
    void e002_get_api_v1_wishlist_admin_forbidden() throws Exception {
        mockMvc.perform(get("/api/v1/wishlist").with(user(admin())))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("GET /api/v1/wishlist -> CUSTOMER role not rejected by security")
    void e002_get_api_v1_wishlist_customer_allowed() throws Exception {
        mockMvc.perform(get("/api/v1/wishlist").with(user(customer())))
                .andExpect(status().is(not(anyOf(is(401), is(403)))));
    }

    @Test
    @DisplayName("DELETE /api/v1/wishlist/remove/{productId} -> 401/403 for anonymous")
    void e003_delete_api_v1_wishlist_remove_productId_anonymous_rejected() throws Exception {
        mockMvc.perform(delete("/api/v1/wishlist/remove/1"))
                .andExpect(status().is(anyOf(is(401), is(403))));
    }

    @Test
    @DisplayName("DELETE /api/v1/wishlist/remove/{productId} -> SELLER role not permitted")
    void e003_delete_api_v1_wishlist_remove_productId_seller_forbidden() throws Exception {
        mockMvc.perform(delete("/api/v1/wishlist/remove/1").with(user(seller())))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("DELETE /api/v1/wishlist/remove/{productId} -> ADMIN role not permitted")
    void e003_delete_api_v1_wishlist_remove_productId_admin_forbidden() throws Exception {
        mockMvc.perform(delete("/api/v1/wishlist/remove/1").with(user(admin())))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("DELETE /api/v1/wishlist/remove/{productId} -> CUSTOMER role not rejected by security")
    void e003_delete_api_v1_wishlist_remove_productId_customer_allowed() throws Exception {
        mockMvc.perform(delete("/api/v1/wishlist/remove/1").with(user(customer())))
                .andExpect(status().is(not(anyOf(is(401), is(403)))));
    }

    @Test
    @DisplayName("DELETE /api/v1/wishlist/clear -> 401/403 for anonymous")
    void e004_delete_api_v1_wishlist_clear_anonymous_rejected() throws Exception {
        mockMvc.perform(delete("/api/v1/wishlist/clear"))
                .andExpect(status().is(anyOf(is(401), is(403))));
    }

    @Test
    @DisplayName("DELETE /api/v1/wishlist/clear -> SELLER role not permitted")
    void e004_delete_api_v1_wishlist_clear_seller_forbidden() throws Exception {
        mockMvc.perform(delete("/api/v1/wishlist/clear").with(user(seller())))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("DELETE /api/v1/wishlist/clear -> ADMIN role not permitted")
    void e004_delete_api_v1_wishlist_clear_admin_forbidden() throws Exception {
        mockMvc.perform(delete("/api/v1/wishlist/clear").with(user(admin())))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("DELETE /api/v1/wishlist/clear -> CUSTOMER role not rejected by security")
    void e004_delete_api_v1_wishlist_clear_customer_allowed() throws Exception {
        mockMvc.perform(delete("/api/v1/wishlist/clear").with(user(customer())))
                .andExpect(status().is(not(anyOf(is(401), is(403)))));
    }
}
