package com.gesmio.havlook.admin_module.controller;

import com.gesmio.havlook.auth_module.config.SecurityConfig;
import com.gesmio.havlook.auth_module.repository.RefreshTokenRepository;
import com.gesmio.havlook.auth_module.util.JwtAuthenticationFilter;
import com.gesmio.havlook.auth_module.util.JwtUtil;
import com.gesmio.havlook.auth_module.security.CustomUserDetails;
import com.gesmio.havlook.user_module.entity.Role;
import com.gesmio.havlook.user_module.entity.User;
import com.gesmio.havlook.user_module.repository.UserRepository;
import com.gesmio.havlook.category_module.dto.CategoryCreateRequest;
import com.gesmio.havlook.category_module.dto.CategoryResponse;
import com.gesmio.havlook.category_module.dto.CategoryUpdateRequest;
import com.gesmio.havlook.category_module.service.CategoryService;
import com.gesmio.havlook.common.dto.CommonResponseDto;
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
 * Authorization matrix for AdminCategoryController, generated from the controller's mappings and
 * @PreAuthorize rules. Verifies access control per endpoint; business behaviour
 * is covered in separate service/controller tests.
 */
@WebMvcTest(controllers = AdminCategoryController.class)
@Import({SecurityConfig.class, JwtAuthenticationFilter.class})
@ActiveProfiles("test")
@DisplayName("AdminCategoryController authorization matrix")
class AdminCategoryControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private RefreshTokenRepository refreshTokenRepository;

    @MockitoBean
    private JwtUtil jwtUtil;

    @MockitoBean
    private UserRepository userRepository;

    @MockitoBean
    private CategoryService categoryService;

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
    @DisplayName("POST /api/v1/admin/categories -> 401/403 for anonymous")
    void e001_post_api_v1_admin_categories_anonymous_rejected() throws Exception {
        mockMvc.perform(post("/api/v1/admin/categories").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().is(anyOf(is(401), is(403))));
    }

    @Test
    @DisplayName("POST /api/v1/admin/categories -> CUSTOMER role not permitted")
    void e001_post_api_v1_admin_categories_customer_forbidden() throws Exception {
        mockMvc.perform(post("/api/v1/admin/categories").contentType(MediaType.APPLICATION_JSON).content("{}").with(user(customer())))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("POST /api/v1/admin/categories -> SELLER role not permitted")
    void e001_post_api_v1_admin_categories_seller_forbidden() throws Exception {
        mockMvc.perform(post("/api/v1/admin/categories").contentType(MediaType.APPLICATION_JSON).content("{}").with(user(seller())))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("POST /api/v1/admin/categories -> ADMIN role not rejected by security")
    void e001_post_api_v1_admin_categories_admin_allowed() throws Exception {
        mockMvc.perform(post("/api/v1/admin/categories").contentType(MediaType.APPLICATION_JSON).content("{}").with(user(admin())))
                .andExpect(status().is(not(anyOf(is(401), is(403)))));
    }

    @Test
    @DisplayName("GET /api/v1/admin/categories/{id} -> 401/403 for anonymous")
    void e002_get_api_v1_admin_categories_id_anonymous_rejected() throws Exception {
        mockMvc.perform(get("/api/v1/admin/categories/1"))
                .andExpect(status().is(anyOf(is(401), is(403))));
    }

    @Test
    @DisplayName("GET /api/v1/admin/categories/{id} -> CUSTOMER role not permitted")
    void e002_get_api_v1_admin_categories_id_customer_forbidden() throws Exception {
        mockMvc.perform(get("/api/v1/admin/categories/1").with(user(customer())))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("GET /api/v1/admin/categories/{id} -> SELLER role not permitted")
    void e002_get_api_v1_admin_categories_id_seller_forbidden() throws Exception {
        mockMvc.perform(get("/api/v1/admin/categories/1").with(user(seller())))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("GET /api/v1/admin/categories/{id} -> ADMIN role not rejected by security")
    void e002_get_api_v1_admin_categories_id_admin_allowed() throws Exception {
        mockMvc.perform(get("/api/v1/admin/categories/1").with(user(admin())))
                .andExpect(status().is(not(anyOf(is(401), is(403)))));
    }

    @Test
    @DisplayName("GET /api/v1/admin/categories -> 401/403 for anonymous")
    void e003_get_api_v1_admin_categories_anonymous_rejected() throws Exception {
        mockMvc.perform(get("/api/v1/admin/categories"))
                .andExpect(status().is(anyOf(is(401), is(403))));
    }

    @Test
    @DisplayName("GET /api/v1/admin/categories -> CUSTOMER role not permitted")
    void e003_get_api_v1_admin_categories_customer_forbidden() throws Exception {
        mockMvc.perform(get("/api/v1/admin/categories").with(user(customer())))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("GET /api/v1/admin/categories -> SELLER role not permitted")
    void e003_get_api_v1_admin_categories_seller_forbidden() throws Exception {
        mockMvc.perform(get("/api/v1/admin/categories").with(user(seller())))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("GET /api/v1/admin/categories -> ADMIN role not rejected by security")
    void e003_get_api_v1_admin_categories_admin_allowed() throws Exception {
        mockMvc.perform(get("/api/v1/admin/categories").with(user(admin())))
                .andExpect(status().is(not(anyOf(is(401), is(403)))));
    }

    @Test
    @DisplayName("PUT /api/v1/admin/categories/{id} -> 401/403 for anonymous")
    void e004_put_api_v1_admin_categories_id_anonymous_rejected() throws Exception {
        mockMvc.perform(put("/api/v1/admin/categories/1").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().is(anyOf(is(401), is(403))));
    }

    @Test
    @DisplayName("PUT /api/v1/admin/categories/{id} -> CUSTOMER role not permitted")
    void e004_put_api_v1_admin_categories_id_customer_forbidden() throws Exception {
        mockMvc.perform(put("/api/v1/admin/categories/1").contentType(MediaType.APPLICATION_JSON).content("{}").with(user(customer())))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("PUT /api/v1/admin/categories/{id} -> SELLER role not permitted")
    void e004_put_api_v1_admin_categories_id_seller_forbidden() throws Exception {
        mockMvc.perform(put("/api/v1/admin/categories/1").contentType(MediaType.APPLICATION_JSON).content("{}").with(user(seller())))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("PUT /api/v1/admin/categories/{id} -> ADMIN role not rejected by security")
    void e004_put_api_v1_admin_categories_id_admin_allowed() throws Exception {
        mockMvc.perform(put("/api/v1/admin/categories/1").contentType(MediaType.APPLICATION_JSON).content("{}").with(user(admin())))
                .andExpect(status().is(not(anyOf(is(401), is(403)))));
    }

    @Test
    @DisplayName("DELETE /api/v1/admin/categories/{id} -> 401/403 for anonymous")
    void e005_delete_api_v1_admin_categories_id_anonymous_rejected() throws Exception {
        mockMvc.perform(delete("/api/v1/admin/categories/1"))
                .andExpect(status().is(anyOf(is(401), is(403))));
    }

    @Test
    @DisplayName("DELETE /api/v1/admin/categories/{id} -> CUSTOMER role not permitted")
    void e005_delete_api_v1_admin_categories_id_customer_forbidden() throws Exception {
        mockMvc.perform(delete("/api/v1/admin/categories/1").with(user(customer())))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("DELETE /api/v1/admin/categories/{id} -> SELLER role not permitted")
    void e005_delete_api_v1_admin_categories_id_seller_forbidden() throws Exception {
        mockMvc.perform(delete("/api/v1/admin/categories/1").with(user(seller())))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("DELETE /api/v1/admin/categories/{id} -> ADMIN role not rejected by security")
    void e005_delete_api_v1_admin_categories_id_admin_allowed() throws Exception {
        mockMvc.perform(delete("/api/v1/admin/categories/1").with(user(admin())))
                .andExpect(status().is(not(anyOf(is(401), is(403)))));
    }

    @Test
    @DisplayName("PATCH /api/v1/admin/categories/{id}/restore -> 401/403 for anonymous")
    void e006_patch_api_v1_admin_categories_id_restore_anonymous_rejected() throws Exception {
        mockMvc.perform(patch("/api/v1/admin/categories/1/restore"))
                .andExpect(status().is(anyOf(is(401), is(403))));
    }

    @Test
    @DisplayName("PATCH /api/v1/admin/categories/{id}/restore -> CUSTOMER role not permitted")
    void e006_patch_api_v1_admin_categories_id_restore_customer_forbidden() throws Exception {
        mockMvc.perform(patch("/api/v1/admin/categories/1/restore").with(user(customer())))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("PATCH /api/v1/admin/categories/{id}/restore -> SELLER role not permitted")
    void e006_patch_api_v1_admin_categories_id_restore_seller_forbidden() throws Exception {
        mockMvc.perform(patch("/api/v1/admin/categories/1/restore").with(user(seller())))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("PATCH /api/v1/admin/categories/{id}/restore -> ADMIN role not rejected by security")
    void e006_patch_api_v1_admin_categories_id_restore_admin_allowed() throws Exception {
        mockMvc.perform(patch("/api/v1/admin/categories/1/restore").with(user(admin())))
                .andExpect(status().is(not(anyOf(is(401), is(403)))));
    }
}
