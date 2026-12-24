package com.gesmio.havlook.admin_module.controller;

import com.gesmio.havlook.auth_module.config.SecurityConfig;
import com.gesmio.havlook.auth_module.repository.RefreshTokenRepository;
import com.gesmio.havlook.auth_module.util.JwtAuthenticationFilter;
import com.gesmio.havlook.auth_module.util.JwtUtil;
import com.gesmio.havlook.auth_module.security.CustomUserDetails;
import com.gesmio.havlook.user_module.entity.Role;
import com.gesmio.havlook.user_module.entity.User;
import com.gesmio.havlook.user_module.repository.UserRepository;
import com.gesmio.havlook.admin_module.service.AdminCustomerService;
import com.gesmio.havlook.common.dto.CommonResponseDto;
import com.gesmio.havlook.customer_module.dto.CustomerResponse;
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
 * Authorization matrix for AdminCustomerController, generated from the controller's mappings and
 * @PreAuthorize rules. Verifies access control per endpoint; business behaviour
 * is covered in separate service/controller tests.
 */
@WebMvcTest(controllers = AdminCustomerController.class)
@Import({SecurityConfig.class, JwtAuthenticationFilter.class})
@ActiveProfiles("test")
@DisplayName("AdminCustomerController authorization matrix")
class AdminCustomerControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private RefreshTokenRepository refreshTokenRepository;

    @MockitoBean
    private JwtUtil jwtUtil;

    @MockitoBean
    private UserRepository userRepository;

    @MockitoBean
    private AdminCustomerService adminCustomerService;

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
    @DisplayName("GET /api/v1/admin/customers -> 401/403 for anonymous")
    void e001_get_api_v1_admin_customers_anonymous_rejected() throws Exception {
        mockMvc.perform(get("/api/v1/admin/customers"))
                .andExpect(status().is(anyOf(is(401), is(403))));
    }

    @Test
    @DisplayName("GET /api/v1/admin/customers -> CUSTOMER role not permitted")
    void e001_get_api_v1_admin_customers_customer_forbidden() throws Exception {
        mockMvc.perform(get("/api/v1/admin/customers").with(user(customer())))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("GET /api/v1/admin/customers -> SELLER role not permitted")
    void e001_get_api_v1_admin_customers_seller_forbidden() throws Exception {
        mockMvc.perform(get("/api/v1/admin/customers").with(user(seller())))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("GET /api/v1/admin/customers -> ADMIN role not rejected by security")
    void e001_get_api_v1_admin_customers_admin_allowed() throws Exception {
        mockMvc.perform(get("/api/v1/admin/customers").with(user(admin())))
                .andExpect(status().is(not(anyOf(is(401), is(403)))));
    }

    @Test
    @DisplayName("GET /api/v1/admin/customers/{customerId} -> 401/403 for anonymous")
    void e002_get_api_v1_admin_customers_customerId_anonymous_rejected() throws Exception {
        mockMvc.perform(get("/api/v1/admin/customers/1"))
                .andExpect(status().is(anyOf(is(401), is(403))));
    }

    @Test
    @DisplayName("GET /api/v1/admin/customers/{customerId} -> CUSTOMER role not permitted")
    void e002_get_api_v1_admin_customers_customerId_customer_forbidden() throws Exception {
        mockMvc.perform(get("/api/v1/admin/customers/1").with(user(customer())))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("GET /api/v1/admin/customers/{customerId} -> SELLER role not permitted")
    void e002_get_api_v1_admin_customers_customerId_seller_forbidden() throws Exception {
        mockMvc.perform(get("/api/v1/admin/customers/1").with(user(seller())))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("GET /api/v1/admin/customers/{customerId} -> ADMIN role not rejected by security")
    void e002_get_api_v1_admin_customers_customerId_admin_allowed() throws Exception {
        mockMvc.perform(get("/api/v1/admin/customers/1").with(user(admin())))
                .andExpect(status().is(not(anyOf(is(401), is(403)))));
    }

    @Test
    @DisplayName("PUT /api/v1/admin/customers/{customerId}/activate -> 401/403 for anonymous")
    void e003_put_api_v1_admin_customers_customerId_activate_anonymous_rejected() throws Exception {
        mockMvc.perform(put("/api/v1/admin/customers/1/activate"))
                .andExpect(status().is(anyOf(is(401), is(403))));
    }

    @Test
    @DisplayName("PUT /api/v1/admin/customers/{customerId}/activate -> CUSTOMER role not permitted")
    void e003_put_api_v1_admin_customers_customerId_activate_customer_forbidden() throws Exception {
        mockMvc.perform(put("/api/v1/admin/customers/1/activate").with(user(customer())))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("PUT /api/v1/admin/customers/{customerId}/activate -> SELLER role not permitted")
    void e003_put_api_v1_admin_customers_customerId_activate_seller_forbidden() throws Exception {
        mockMvc.perform(put("/api/v1/admin/customers/1/activate").with(user(seller())))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("PUT /api/v1/admin/customers/{customerId}/activate -> ADMIN role not rejected by security")
    void e003_put_api_v1_admin_customers_customerId_activate_admin_allowed() throws Exception {
        mockMvc.perform(put("/api/v1/admin/customers/1/activate").with(user(admin())))
                .andExpect(status().is(not(anyOf(is(401), is(403)))));
    }

    @Test
    @DisplayName("PUT /api/v1/admin/customers/{customerId}/deactivate -> 401/403 for anonymous")
    void e004_put_api_v1_admin_customers_customerId_deactivate_anonymous_rejected() throws Exception {
        mockMvc.perform(put("/api/v1/admin/customers/1/deactivate"))
                .andExpect(status().is(anyOf(is(401), is(403))));
    }

    @Test
    @DisplayName("PUT /api/v1/admin/customers/{customerId}/deactivate -> CUSTOMER role not permitted")
    void e004_put_api_v1_admin_customers_customerId_deactivate_customer_forbidden() throws Exception {
        mockMvc.perform(put("/api/v1/admin/customers/1/deactivate").with(user(customer())))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("PUT /api/v1/admin/customers/{customerId}/deactivate -> SELLER role not permitted")
    void e004_put_api_v1_admin_customers_customerId_deactivate_seller_forbidden() throws Exception {
        mockMvc.perform(put("/api/v1/admin/customers/1/deactivate").with(user(seller())))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("PUT /api/v1/admin/customers/{customerId}/deactivate -> ADMIN role not rejected by security")
    void e004_put_api_v1_admin_customers_customerId_deactivate_admin_allowed() throws Exception {
        mockMvc.perform(put("/api/v1/admin/customers/1/deactivate").with(user(admin())))
                .andExpect(status().is(not(anyOf(is(401), is(403)))));
    }
}
