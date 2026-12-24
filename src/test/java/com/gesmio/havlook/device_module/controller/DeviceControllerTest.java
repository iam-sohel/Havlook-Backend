package com.gesmio.havlook.device_module.controller;

import com.gesmio.havlook.auth_module.config.SecurityConfig;
import com.gesmio.havlook.auth_module.repository.RefreshTokenRepository;
import com.gesmio.havlook.auth_module.util.JwtAuthenticationFilter;
import com.gesmio.havlook.auth_module.util.JwtUtil;
import com.gesmio.havlook.auth_module.security.CustomUserDetails;
import com.gesmio.havlook.user_module.entity.Role;
import com.gesmio.havlook.user_module.entity.User;
import com.gesmio.havlook.user_module.repository.UserRepository;
import com.gesmio.havlook.device_module.dto.DeviceRegistrationRequest;
import com.gesmio.havlook.device_module.dto.DeviceRegistrationResponse;
import com.gesmio.havlook.device_module.dto.DeviceUnregisterRequest;
import com.gesmio.havlook.device_module.service.DeviceService;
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
 * Authorization matrix for DeviceController, generated from the controller's mappings and
 * @PreAuthorize rules. Verifies access control per endpoint; business behaviour
 * is covered in separate service/controller tests.
 */
@WebMvcTest(controllers = DeviceController.class)
@Import({SecurityConfig.class, JwtAuthenticationFilter.class})
@ActiveProfiles("test")
@DisplayName("DeviceController authorization matrix")
class DeviceControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private RefreshTokenRepository refreshTokenRepository;

    @MockitoBean
    private JwtUtil jwtUtil;

    @MockitoBean
    private UserRepository userRepository;

    @MockitoBean
    private DeviceService deviceService;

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
    @DisplayName("POST /api/v1/devices/register -> 401/403 for anonymous")
    void e001_post_api_v1_devices_register_anonymous_rejected() throws Exception {
        mockMvc.perform(post("/api/v1/devices/register").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().is(anyOf(is(401), is(403))));
    }

    @Test
    @DisplayName("POST /api/v1/devices/register -> authenticated CUSTOMER not rejected")
    void e001_post_api_v1_devices_register_customer_authenticated() throws Exception {
        mockMvc.perform(post("/api/v1/devices/register").contentType(MediaType.APPLICATION_JSON).content("{}").with(user(customer())))
                .andExpect(status().is(not(anyOf(is(401), is(403)))));
    }

    @Test
    @DisplayName("POST /api/v1/devices/register -> authenticated SELLER not rejected")
    void e001_post_api_v1_devices_register_seller_authenticated() throws Exception {
        mockMvc.perform(post("/api/v1/devices/register").contentType(MediaType.APPLICATION_JSON).content("{}").with(user(seller())))
                .andExpect(status().is(not(anyOf(is(401), is(403)))));
    }

    @Test
    @DisplayName("POST /api/v1/devices/register -> authenticated ADMIN not rejected")
    void e001_post_api_v1_devices_register_admin_authenticated() throws Exception {
        mockMvc.perform(post("/api/v1/devices/register").contentType(MediaType.APPLICATION_JSON).content("{}").with(user(admin())))
                .andExpect(status().is(not(anyOf(is(401), is(403)))));
    }

    @Test
    @DisplayName("GET /api/v1/devices -> 401/403 for anonymous")
    void e002_get_api_v1_devices_anonymous_rejected() throws Exception {
        mockMvc.perform(get("/api/v1/devices"))
                .andExpect(status().is(anyOf(is(401), is(403))));
    }

    @Test
    @DisplayName("GET /api/v1/devices -> authenticated CUSTOMER not rejected")
    void e002_get_api_v1_devices_customer_authenticated() throws Exception {
        mockMvc.perform(get("/api/v1/devices").with(user(customer())))
                .andExpect(status().is(not(anyOf(is(401), is(403)))));
    }

    @Test
    @DisplayName("GET /api/v1/devices -> authenticated SELLER not rejected")
    void e002_get_api_v1_devices_seller_authenticated() throws Exception {
        mockMvc.perform(get("/api/v1/devices").with(user(seller())))
                .andExpect(status().is(not(anyOf(is(401), is(403)))));
    }

    @Test
    @DisplayName("GET /api/v1/devices -> authenticated ADMIN not rejected")
    void e002_get_api_v1_devices_admin_authenticated() throws Exception {
        mockMvc.perform(get("/api/v1/devices").with(user(admin())))
                .andExpect(status().is(not(anyOf(is(401), is(403)))));
    }

    @Test
    @DisplayName("DELETE /api/v1/devices/unregister -> 401/403 for anonymous")
    void e003_delete_api_v1_devices_unregister_anonymous_rejected() throws Exception {
        mockMvc.perform(delete("/api/v1/devices/unregister").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().is(anyOf(is(401), is(403))));
    }

    @Test
    @DisplayName("DELETE /api/v1/devices/unregister -> authenticated CUSTOMER not rejected")
    void e003_delete_api_v1_devices_unregister_customer_authenticated() throws Exception {
        mockMvc.perform(delete("/api/v1/devices/unregister").contentType(MediaType.APPLICATION_JSON).content("{}").with(user(customer())))
                .andExpect(status().is(not(anyOf(is(401), is(403)))));
    }

    @Test
    @DisplayName("DELETE /api/v1/devices/unregister -> authenticated SELLER not rejected")
    void e003_delete_api_v1_devices_unregister_seller_authenticated() throws Exception {
        mockMvc.perform(delete("/api/v1/devices/unregister").contentType(MediaType.APPLICATION_JSON).content("{}").with(user(seller())))
                .andExpect(status().is(not(anyOf(is(401), is(403)))));
    }

    @Test
    @DisplayName("DELETE /api/v1/devices/unregister -> authenticated ADMIN not rejected")
    void e003_delete_api_v1_devices_unregister_admin_authenticated() throws Exception {
        mockMvc.perform(delete("/api/v1/devices/unregister").contentType(MediaType.APPLICATION_JSON).content("{}").with(user(admin())))
                .andExpect(status().is(not(anyOf(is(401), is(403)))));
    }

    @Test
    @DisplayName("DELETE /api/v1/devices/unregister-all -> 401/403 for anonymous")
    void e004_delete_api_v1_devices_unregister_all_anonymous_rejected() throws Exception {
        mockMvc.perform(delete("/api/v1/devices/unregister-all"))
                .andExpect(status().is(anyOf(is(401), is(403))));
    }

    @Test
    @DisplayName("DELETE /api/v1/devices/unregister-all -> authenticated CUSTOMER not rejected")
    void e004_delete_api_v1_devices_unregister_all_customer_authenticated() throws Exception {
        mockMvc.perform(delete("/api/v1/devices/unregister-all").with(user(customer())))
                .andExpect(status().is(not(anyOf(is(401), is(403)))));
    }

    @Test
    @DisplayName("DELETE /api/v1/devices/unregister-all -> authenticated SELLER not rejected")
    void e004_delete_api_v1_devices_unregister_all_seller_authenticated() throws Exception {
        mockMvc.perform(delete("/api/v1/devices/unregister-all").with(user(seller())))
                .andExpect(status().is(not(anyOf(is(401), is(403)))));
    }

    @Test
    @DisplayName("DELETE /api/v1/devices/unregister-all -> authenticated ADMIN not rejected")
    void e004_delete_api_v1_devices_unregister_all_admin_authenticated() throws Exception {
        mockMvc.perform(delete("/api/v1/devices/unregister-all").with(user(admin())))
                .andExpect(status().is(not(anyOf(is(401), is(403)))));
    }
}
