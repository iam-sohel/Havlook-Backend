package com.gesmio.havlook.customer_module.controller;

import com.gesmio.havlook.auth_module.config.SecurityConfig;
import com.gesmio.havlook.auth_module.repository.RefreshTokenRepository;
import com.gesmio.havlook.auth_module.security.CustomUserDetails;
import com.gesmio.havlook.auth_module.util.JwtAuthenticationFilter;
import com.gesmio.havlook.auth_module.util.JwtUtil;
import com.gesmio.havlook.customer_module.dto.CustomerResponse;
import com.gesmio.havlook.customer_module.dto.CustomerUpdateRequest;
import com.gesmio.havlook.customer_module.service.CustomerService;
import com.gesmio.havlook.user_module.entity.Role;
import com.gesmio.havlook.user_module.entity.User;
import com.gesmio.havlook.user_module.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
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
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = CustomerController.class)
@Import({SecurityConfig.class, JwtAuthenticationFilter.class})
@ActiveProfiles("test")
@DisplayName("CustomerController Tests")
class CustomerControllerTest {

    private static final String BASE = "/api/v1/customers";

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private RefreshTokenRepository refreshTokenRepository;

    @MockitoBean
    private CustomerService customerService;

    @MockitoBean
    private JwtUtil jwtUtil;

    @MockitoBean
    private UserRepository userRepository;

    private CustomUserDetails customerDetails;
    private CustomUserDetails sellerDetails;

    @BeforeEach
    void setUp() {
        Role customerRole = new Role();
        customerRole.setName("CUSTOMER");
        User customer = User.builder()
                .id(1L).email("cust@test.com").password("p")
                .role(customerRole).enabled(true).build();
        customerDetails = new CustomUserDetails(customer);

        Role sellerRole = new Role();
        sellerRole.setName("SELLER");
        User seller = User.builder()
                .id(2L).email("seller@test.com").password("p")
                .role(sellerRole).enabled(true).build();
        sellerDetails = new CustomUserDetails(seller);
    }

    // =========================================================
    // GET /me
    // =========================================================

    @Test
    @DisplayName("GET /me -> 401/403 without auth")
    void getMyProfile_withoutAuth_shouldBeRejected() throws Exception {
        mockMvc.perform(get(BASE + "/me"))
                .andExpect(status().is(anyOf(is(401), is(403))));
    }

    @Test
    @DisplayName("GET /me -> 403 for SELLER (role check)")
    void getMyProfile_asSeller_shouldReturn403() throws Exception {
        mockMvc.perform(get(BASE + "/me").with(user(sellerDetails)))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("GET /me -> 200 with profile for CUSTOMER")
    void getMyProfile_asCustomer_shouldReturn200() throws Exception {
        CustomerResponse response = CustomerResponse.builder()
                .customerId(10L).userId(1L).firstName("Asha").lastName("Rao")
                .email("cust@test.com").phone("9876543210").active(true).build();
        when(customerService.getMyProfile(1L)).thenReturn(response);

        mockMvc.perform(get(BASE + "/me").with(user(customerDetails)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.userId").value(1))
                .andExpect(jsonPath("$.data.firstName").value("Asha"));
    }

    // =========================================================
    // PUT /me
    // =========================================================

    @Test
    @DisplayName("PUT /me -> 401/403 without auth")
    void updateMyProfile_withoutAuth_shouldBeRejected() throws Exception {
        mockMvc.perform(put(BASE + "/me")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validUpdateJson()))
                .andExpect(status().is(anyOf(is(401), is(403))));
    }

    @Test
    @DisplayName("PUT /me -> 200 and passes authenticated userId to service")
    void updateMyProfile_valid_shouldReturn200() throws Exception {
        when(customerService.updateMyProfile(eq(1L), any(CustomerUpdateRequest.class)))
                .thenReturn(CustomerResponse.builder().userId(1L).firstName("Asha").build());

        mockMvc.perform(put(BASE + "/me")
                        .with(user(customerDetails))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validUpdateJson()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.message").value("Customer profile updated successfully"));

        verify(customerService).updateMyProfile(eq(1L), any(CustomerUpdateRequest.class));
    }

    @Test
    @DisplayName("PUT /me -> 400 when firstName is blank")
    void updateMyProfile_blankFirstName_shouldReturn400() throws Exception {
        String body = "{\"firstName\":\" \",\"lastName\":\"Rao\",\"email\":\"a@b.com\",\"phone\":\"9876543210\"}";

        mockMvc.perform(put(BASE + "/me")
                        .with(user(customerDetails))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false));
    }

    @Test
    @DisplayName("PUT /me -> 400 when email is malformed")
    void updateMyProfile_invalidEmail_shouldReturn400() throws Exception {
        String body = "{\"firstName\":\"Asha\",\"lastName\":\"Rao\",\"email\":\"not-an-email\",\"phone\":\"9876543210\"}";

        mockMvc.perform(put(BASE + "/me")
                        .with(user(customerDetails))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false));
    }

    @Test
    @DisplayName("PUT /me -> 400 when phone is not a valid Indian mobile number")
    void updateMyProfile_invalidPhone_shouldReturn400() throws Exception {
        // Indian mobiles must start with 6-9 and have exactly 10 digits
        String body = "{\"firstName\":\"Asha\",\"lastName\":\"Rao\",\"email\":\"a@b.com\",\"phone\":\"1234567890\"}";

        mockMvc.perform(put(BASE + "/me")
                        .with(user(customerDetails))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false));
    }

    @Test
    @DisplayName("PUT /me -> 400 for malformed JSON body")
    void updateMyProfile_malformedJson_shouldReturn400() throws Exception {
        mockMvc.perform(put(BASE + "/me")
                        .with(user(customerDetails))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{not-json"))
                .andExpect(status().isBadRequest());
    }

    // =========================================================
    // PATCH /me/deactivate
    // =========================================================

    @Test
    @DisplayName("PATCH /me/deactivate -> 200 for CUSTOMER")
    void deactivateMyAccount_asCustomer_shouldReturn200() throws Exception {
        doNothing().when(customerService).deactivateMyAccount(1L);

        mockMvc.perform(patch(BASE + "/me/deactivate").with(user(customerDetails)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.message").value("Customer account deactivated successfully"));

        verify(customerService).deactivateMyAccount(1L);
    }

    @Test
    @DisplayName("PATCH /me/deactivate -> 403 for SELLER")
    void deactivateMyAccount_asSeller_shouldReturn403() throws Exception {
        mockMvc.perform(patch(BASE + "/me/deactivate").with(user(sellerDetails)))
                .andExpect(status().isForbidden());
    }

    // =========================================================
    // DELETE /me
    // =========================================================

    @Test
    @DisplayName("DELETE /me -> 200 with password, service receives userId and password")
    void deleteMyAccount_withPassword_shouldReturn200() throws Exception {
        doNothing().when(customerService).deleteMyAccount(1L, "Secret@123");

        mockMvc.perform(delete(BASE + "/me")
                        .with(user(customerDetails))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"password\":\"Secret@123\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.message").value("Account deleted successfully"));

        verify(customerService).deleteMyAccount(1L, "Secret@123");
    }

    @Test
    @DisplayName("DELETE /me -> 400 when password is missing")
    void deleteMyAccount_missingPassword_shouldReturn400() throws Exception {
        mockMvc.perform(delete(BASE + "/me")
                        .with(user(customerDetails))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false));
    }

    @Test
    @DisplayName("DELETE /me -> 401/403 without auth")
    void deleteMyAccount_withoutAuth_shouldBeRejected() throws Exception {
        mockMvc.perform(delete(BASE + "/me")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"password\":\"x\"}"))
                .andExpect(status().is(anyOf(is(401), is(403))));
    }

    // =========================================================
    // Helpers
    // =========================================================

    private String validUpdateJson() {
        return "{\"firstName\":\"Asha\",\"lastName\":\"Rao\","
                + "\"email\":\"cust@test.com\",\"phone\":\"9876543210\"}";
    }
}
