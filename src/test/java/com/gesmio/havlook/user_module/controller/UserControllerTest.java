package com.gesmio.havlook.user_module.controller;

import com.gesmio.havlook.auth_module.config.SecurityConfig;
import com.gesmio.havlook.auth_module.repository.RefreshTokenRepository;
import com.gesmio.havlook.auth_module.util.JwtAuthenticationFilter;
import com.gesmio.havlook.auth_module.util.JwtUtil;
import com.gesmio.havlook.auth_module.security.CustomUserDetails;
import com.gesmio.havlook.user_module.entity.Role;
import com.gesmio.havlook.user_module.entity.User;
import com.gesmio.havlook.user_module.repository.UserRepository;
import com.gesmio.havlook.common.dto.CommonResponseDto;
import com.gesmio.havlook.user_module.dto.ChangePasswordRequest;
import com.gesmio.havlook.user_module.dto.UserResponse;
import com.gesmio.havlook.user_module.dto.UserUpdateRequest;
import com.gesmio.havlook.user_module.service.UserService;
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
 * Authorization matrix for UserController, generated from the controller's mappings and
 * @PreAuthorize rules. Verifies access control per endpoint; business behaviour
 * is covered in separate service/controller tests.
 */
@WebMvcTest(controllers = UserController.class)
@Import({SecurityConfig.class, JwtAuthenticationFilter.class})
@ActiveProfiles("test")
@DisplayName("UserController authorization matrix")
class UserControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private RefreshTokenRepository refreshTokenRepository;

    @MockitoBean
    private JwtUtil jwtUtil;

    @MockitoBean
    private UserRepository userRepository;

    @MockitoBean
    private UserService userService;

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
    @DisplayName("GET /api/v1/users/me -> 401/403 for anonymous")
    void e001_get_api_v1_users_me_anonymous_rejected() throws Exception {
        mockMvc.perform(get("/api/v1/users/me"))
                .andExpect(status().is(anyOf(is(401), is(403))));
    }

    @Test
    @DisplayName("GET /api/v1/users/me -> authenticated CUSTOMER not rejected")
    void e001_get_api_v1_users_me_customer_authenticated() throws Exception {
        mockMvc.perform(get("/api/v1/users/me").with(user(customer())))
                .andExpect(status().is(not(anyOf(is(401), is(403)))));
    }

    @Test
    @DisplayName("GET /api/v1/users/me -> authenticated SELLER not rejected")
    void e001_get_api_v1_users_me_seller_authenticated() throws Exception {
        mockMvc.perform(get("/api/v1/users/me").with(user(seller())))
                .andExpect(status().is(not(anyOf(is(401), is(403)))));
    }

    @Test
    @DisplayName("GET /api/v1/users/me -> authenticated ADMIN not rejected")
    void e001_get_api_v1_users_me_admin_authenticated() throws Exception {
        mockMvc.perform(get("/api/v1/users/me").with(user(admin())))
                .andExpect(status().is(not(anyOf(is(401), is(403)))));
    }

    @Test
    @DisplayName("PUT /api/v1/users/me -> 401/403 for anonymous")
    void e002_put_api_v1_users_me_anonymous_rejected() throws Exception {
        mockMvc.perform(put("/api/v1/users/me").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().is(anyOf(is(401), is(403))));
    }

    @Test
    @DisplayName("PUT /api/v1/users/me -> authenticated CUSTOMER not rejected")
    void e002_put_api_v1_users_me_customer_authenticated() throws Exception {
        mockMvc.perform(put("/api/v1/users/me").contentType(MediaType.APPLICATION_JSON).content("{}").with(user(customer())))
                .andExpect(status().is(not(anyOf(is(401), is(403)))));
    }

    @Test
    @DisplayName("PUT /api/v1/users/me -> authenticated SELLER not rejected")
    void e002_put_api_v1_users_me_seller_authenticated() throws Exception {
        mockMvc.perform(put("/api/v1/users/me").contentType(MediaType.APPLICATION_JSON).content("{}").with(user(seller())))
                .andExpect(status().is(not(anyOf(is(401), is(403)))));
    }

    @Test
    @DisplayName("PUT /api/v1/users/me -> authenticated ADMIN not rejected")
    void e002_put_api_v1_users_me_admin_authenticated() throws Exception {
        mockMvc.perform(put("/api/v1/users/me").contentType(MediaType.APPLICATION_JSON).content("{}").with(user(admin())))
                .andExpect(status().is(not(anyOf(is(401), is(403)))));
    }

    @Test
    @DisplayName("PATCH /api/v1/users/me/password -> 401/403 for anonymous")
    void e003_patch_api_v1_users_me_password_anonymous_rejected() throws Exception {
        mockMvc.perform(patch("/api/v1/users/me/password").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().is(anyOf(is(401), is(403))));
    }

    @Test
    @DisplayName("PATCH /api/v1/users/me/password -> authenticated CUSTOMER not rejected")
    void e003_patch_api_v1_users_me_password_customer_authenticated() throws Exception {
        mockMvc.perform(patch("/api/v1/users/me/password").contentType(MediaType.APPLICATION_JSON).content("{}").with(user(customer())))
                .andExpect(status().is(not(anyOf(is(401), is(403)))));
    }

    @Test
    @DisplayName("PATCH /api/v1/users/me/password -> authenticated SELLER not rejected")
    void e003_patch_api_v1_users_me_password_seller_authenticated() throws Exception {
        mockMvc.perform(patch("/api/v1/users/me/password").contentType(MediaType.APPLICATION_JSON).content("{}").with(user(seller())))
                .andExpect(status().is(not(anyOf(is(401), is(403)))));
    }

    @Test
    @DisplayName("PATCH /api/v1/users/me/password -> authenticated ADMIN not rejected")
    void e003_patch_api_v1_users_me_password_admin_authenticated() throws Exception {
        mockMvc.perform(patch("/api/v1/users/me/password").contentType(MediaType.APPLICATION_JSON).content("{}").with(user(admin())))
                .andExpect(status().is(not(anyOf(is(401), is(403)))));
    }

    @Test
    @DisplayName("PATCH /api/v1/users/me/deactivate -> 401/403 for anonymous")
    void e004_patch_api_v1_users_me_deactivate_anonymous_rejected() throws Exception {
        mockMvc.perform(patch("/api/v1/users/me/deactivate"))
                .andExpect(status().is(anyOf(is(401), is(403))));
    }

    @Test
    @DisplayName("PATCH /api/v1/users/me/deactivate -> authenticated CUSTOMER not rejected")
    void e004_patch_api_v1_users_me_deactivate_customer_authenticated() throws Exception {
        mockMvc.perform(patch("/api/v1/users/me/deactivate").with(user(customer())))
                .andExpect(status().is(not(anyOf(is(401), is(403)))));
    }

    @Test
    @DisplayName("PATCH /api/v1/users/me/deactivate -> authenticated SELLER not rejected")
    void e004_patch_api_v1_users_me_deactivate_seller_authenticated() throws Exception {
        mockMvc.perform(patch("/api/v1/users/me/deactivate").with(user(seller())))
                .andExpect(status().is(not(anyOf(is(401), is(403)))));
    }

    @Test
    @DisplayName("PATCH /api/v1/users/me/deactivate -> authenticated ADMIN not rejected")
    void e004_patch_api_v1_users_me_deactivate_admin_authenticated() throws Exception {
        mockMvc.perform(patch("/api/v1/users/me/deactivate").with(user(admin())))
                .andExpect(status().is(not(anyOf(is(401), is(403)))));
    }
}
