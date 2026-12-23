package com.gesmio.havlook.customer_module.service;

import com.gesmio.havlook.address_module.repository.AddressRepository;
import com.gesmio.havlook.auth_module.exceptions.InvalidCredentialsException;
import com.gesmio.havlook.auth_module.service.RefreshTokenService;
import com.gesmio.havlook.cart_module.Cart;
import com.gesmio.havlook.cart_module.CartItemRepository;
import com.gesmio.havlook.cart_module.CartRepository;
import com.gesmio.havlook.customer_module.entity.Customer;
import com.gesmio.havlook.customer_module.repository.CustomerRepository;
import com.gesmio.havlook.device_module.repository.DeviceRegistrationRepository;
import com.gesmio.havlook.user_module.entity.User;
import com.gesmio.havlook.user_module.repository.UserRepository;
import com.gesmio.havlook.wishlist_module.repository.WishlistRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("CustomerServiceImpl - deleteMyAccount")
class CustomerServiceImplTest {

    @InjectMocks private CustomerServiceImpl service;
    @Mock private CustomerRepository customerRepository;
    @Mock private UserRepository userRepository;
    @Mock private RefreshTokenService refreshTokenService;
    @Mock private AddressRepository addressRepository;
    @Mock private CartRepository cartRepository;
    @Mock private CartItemRepository cartItemRepository;
    @Mock private WishlistRepository wishlistRepository;
    @Mock private DeviceRegistrationRepository deviceRegistrationRepository;
    @Mock private PasswordEncoder passwordEncoder;

    private User user;
    private Customer customer;

    @BeforeEach
    void setUp() {
        user = User.builder()
                .id(19L)
                .firstName("Test")
                .lastName("User")
                .email("dummy@test.com")
                .phone("9999999999")
                .password("hashed")
                .enabled(true)
                .build();

        customer = Customer.builder().user(user).active(true).build();
    }

    @Test
    @DisplayName("Wrong password -> rejected, no data deleted")
    void deleteMyAccount_wrongPassword_shouldThrowAndDeleteNothing() {
        when(userRepository.findById(19L)).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("wrong", "hashed")).thenReturn(false);

        assertThatThrownBy(() -> service.deleteMyAccount(19L, "wrong"))
                .isInstanceOf(InvalidCredentialsException.class);

        verify(addressRepository, never()).deleteByCustomer(any());
        verify(refreshTokenService, never()).revokeAllUserTokens(anyLong());
        verify(userRepository, never()).save(any());
    }

    @Test
    @DisplayName("Correct password -> data deleted, sessions revoked, user anonymized")
    void deleteMyAccount_correctPassword_shouldAnonymizeAndCleanup() {
        Cart cart = new Cart();
        cart.setId(5L);

        when(userRepository.findById(19L)).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("Test@12345", "hashed")).thenReturn(true);
        when(customerRepository.findByUserId(19L)).thenReturn(Optional.of(customer));
        when(cartRepository.findByUserId(19L)).thenReturn(Optional.of(cart));
        when(deviceRegistrationRepository.findByUserId(19L)).thenReturn(List.of());
        when(passwordEncoder.encode(any())).thenReturn("random-hash");

        service.deleteMyAccount(19L, "Test@12345");

        assertThat(user.isEnabled()).isFalse();
        assertThat(user.getEmail()).isNull();
        assertThat(user.getPhone()).isNull();
        assertThat(user.getFirstName()).isEqualTo("Deleted");
        assertThat(user.getDeletedAt()).isNotNull();
        assertThat(customer.isActive()).isFalse();

        verify(addressRepository).deleteByCustomer(customer);
        verify(cartItemRepository).deleteByCartId(5L);
        verify(cartRepository).delete(cart);
        verify(wishlistRepository).deleteByUser_Id(19L);
        verify(refreshTokenService).revokeAllUserTokens(19L);
        verify(userRepository).save(user);
    }
}