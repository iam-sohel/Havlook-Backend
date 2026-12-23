package com.gesmio.havlook.seller_module.inventory_module.controller;

import com.gesmio.havlook.auth_module.config.SecurityConfig;
import com.gesmio.havlook.auth_module.repository.RefreshTokenRepository;
import com.gesmio.havlook.auth_module.security.CustomUserDetails;
import com.gesmio.havlook.auth_module.util.JwtAuthenticationFilter;
import com.gesmio.havlook.auth_module.util.JwtUtil;
import com.gesmio.havlook.seller_module.inventory_module.exceptions.InventoryNotFoundException;
import com.gesmio.havlook.seller_module.inventory_module.service.InventoryService;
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

@WebMvcTest(controllers = SellerInventoryController.class)
@Import({SecurityConfig.class, JwtAuthenticationFilter.class})
@ActiveProfiles("test")
@DisplayName("SellerInventoryController Tests")
class SellerInventoryControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private RefreshTokenRepository refreshTokenRepository;

    @MockitoBean
    private InventoryService inventoryService;

    @MockitoBean
    private JwtUtil jwtUtil;

    @MockitoBean
    private UserRepository userRepository;

    private CustomUserDetails sellerDetails;

    @BeforeEach
    void setUp() {
        Role sellerRole = new Role();
        sellerRole.setName("SELLER");
        User seller = User.builder().id(3L).email("seller@test.com").password("p").role(sellerRole).enabled(true).build();
        sellerDetails = new CustomUserDetails(seller);
    }

    @Test
    @DisplayName("GET /api/v1/sellers/inventory/warehouse/1 -> 404 JSON when inventory is absent")
    void getWarehouseInventory_notFound_shouldReturn404Json() throws Exception {
        when(inventoryService.getInventoryByWarehouse(3L, 1L, 0, 50))
                .thenThrow(new InventoryNotFoundException("Inventory not found for warehouse"));

        mockMvc.perform(get("/api/v1/sellers/inventory/warehouse/1")
                        .with(user(sellerDetails)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.errorCode").value("INVENTORY_NOT_FOUND"));
    }
}
