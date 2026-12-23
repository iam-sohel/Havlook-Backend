package com.gesmio.havlook.seller_module.sellerVerification.controller;

import com.gesmio.havlook.auth_module.config.SecurityConfig;
import com.gesmio.havlook.auth_module.repository.RefreshTokenRepository;
import com.gesmio.havlook.auth_module.security.CustomUserDetails;
import com.gesmio.havlook.auth_module.util.JwtAuthenticationFilter;
import com.gesmio.havlook.auth_module.util.JwtUtil;
import com.gesmio.havlook.seller_module.sellerVerification.entity.SellerVerification;
import com.gesmio.havlook.seller_module.sellerVerification.entity.SellerVerificationStatus;
import com.gesmio.havlook.seller_module.sellerVerification.exceptions.SellerVerificationNotFoundException;
import com.gesmio.havlook.seller_module.sellerVerification.service.SellerVerificationService;
import com.gesmio.havlook.user_module.entity.Role;
import com.gesmio.havlook.user_module.entity.User;
import com.gesmio.havlook.user_module.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = SellerVerificationController.class)
@Import({SecurityConfig.class, JwtAuthenticationFilter.class})
@ActiveProfiles("test")
@DisplayName("SellerVerificationController Tests")
class SellerVerificationControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private SellerVerificationService sellerVerificationService;

    @MockitoBean
    private RefreshTokenRepository refreshTokenRepository;

    @MockitoBean
    private JwtUtil jwtUtil;

    @MockitoBean
    private UserRepository userRepository;

    private CustomUserDetails sellerDetails;
    private CustomUserDetails customerDetails;

    @BeforeEach
    void setUp() {
        Role sellerRole = new Role();
        sellerRole.setName("SELLER");
        User sellerUser = User.builder().id(3L).email("seller@test.com").password("p").role(sellerRole).enabled(true).build();
        sellerDetails = new CustomUserDetails(sellerUser);

        Role customerRole = new Role();
        customerRole.setName("CUSTOMER");
        User customerUser = User.builder().id(15L).email("cust@test.com").password("p").role(customerRole).enabled(true).build();
        customerDetails = new CustomUserDetails(customerUser);
    }

    @Test
    @DisplayName("GET /api/v1/sellers/verification -> 403 for CUSTOMER")
    void getMyVerification_asCustomer_shouldReturn403() throws Exception {
        mockMvc.perform(get("/api/v1/sellers/verification")
                        .with(user(customerDetails)))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("GET /api/v1/sellers/verification -> 200 resolving by userId")
    void getMyVerification_asSeller_shouldReturn200() throws Exception {
        SellerVerification verification = SellerVerification.builder()
                .id(10L)
                .overallStatus(SellerVerificationStatus.APPROVED)
                .build();
        when(sellerVerificationService.getVerificationByUserId(3L)).thenReturn(verification);

        mockMvc.perform(get("/api/v1/sellers/verification")
                        .with(user(sellerDetails)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));
    }

    @Test
    @DisplayName("GET /api/v1/sellers/verification -> 404 JSON when verification is absent")
    void getMyVerification_missing_shouldReturn404Json() throws Exception {
        when(sellerVerificationService.getVerificationByUserId(3L))
                .thenThrow(new SellerVerificationNotFoundException("Seller verification not found"));

        mockMvc.perform(get("/api/v1/sellers/verification")
                        .with(user(sellerDetails)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.errorCode").value("SELLER_VERIFICATION_NOT_FOUND"));
    }
}
