package com.gesmio.havlook.customer_module.service;

import com.gesmio.havlook.address_module.repository.AddressRepository;
import com.gesmio.havlook.auth_module.exceptions.InvalidCredentialsException;
import com.gesmio.havlook.auth_module.service.RefreshTokenService;
import com.gesmio.havlook.cart_module.Cart;
import com.gesmio.havlook.cart_module.CartItemRepository;
import com.gesmio.havlook.cart_module.CartRepository;
import com.gesmio.havlook.customer_module.dto.CustomerResponse;
import com.gesmio.havlook.customer_module.dto.CustomerUpdateRequest;
import com.gesmio.havlook.customer_module.entity.Customer;
import com.gesmio.havlook.customer_module.exceptions.CustomerNotFoundException;
import com.gesmio.havlook.customer_module.exceptions.CustomerUserNotFoundException;
import com.gesmio.havlook.customer_module.exceptions.CustomerValidationException;
import com.gesmio.havlook.customer_module.repository.CustomerRepository;
import com.gesmio.havlook.device_module.repository.DeviceRegistrationRepository;
import com.gesmio.havlook.user_module.entity.User;
import com.gesmio.havlook.user_module.repository.UserRepository;
import com.gesmio.havlook.wishlist_module.repository.WishlistRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Transactional
public class CustomerServiceImpl implements CustomerService {

    private final CustomerRepository customerRepository;
    private final UserRepository userRepository;
    private final RefreshTokenService refreshTokenService;
    private final AddressRepository addressRepository;
    private final CartRepository cartRepository;
    private final CartItemRepository cartItemRepository;
    private final WishlistRepository wishlistRepository;
    private final DeviceRegistrationRepository deviceRegistrationRepository;
    private final PasswordEncoder passwordEncoder;

    // =========================================================
    // GET MY PROFILE
    // =========================================================

    @Override
    @Transactional(readOnly = true)
    public CustomerResponse getMyProfile(Long userId) {

        validateUserId(userId);

        Customer customer = customerRepository
                .findByUserId(userId)
                .orElseThrow(() ->
                        new CustomerNotFoundException(
                                "Customer profile not found"
                        )
                );

        User user = customer.getUser();

        if (user == null) {
            throw new CustomerUserNotFoundException(
                    "User associated with customer profile was not found"
            );
        }

        return mapToResponse(customer, user);
    }

    // =========================================================
    // UPDATE MY PROFILE
    // =========================================================

    @Override
    public CustomerResponse updateMyProfile(
            Long userId,
            CustomerUpdateRequest request
    ) {

        validateUserId(userId);

        if (request == null) {
            throw new CustomerValidationException(
                    "Customer update request is required"
            );
        }

        Customer customer = customerRepository
                .findByUserId(userId)
                .orElseThrow(() ->
                        new CustomerNotFoundException(
                                "Customer profile not found"
                        )
                );

        User user = customer.getUser();

        if (user == null) {
            throw new CustomerUserNotFoundException(
                    "User associated with customer profile was not found"
            );
        }

        String newEmail = request.getEmail() != null && !request.getEmail().isBlank()
                ? request.getEmail().trim().toLowerCase()
                : null;
        String newPhone = request.getPhone() != null && !request.getPhone().isBlank()
                ? request.getPhone().trim()
                : null;

        if (newEmail == null && newPhone == null) {
            throw new CustomerValidationException("Either email or phone must remain set");
        }

        if (newEmail != null
                && !newEmail.equalsIgnoreCase(user.getEmail() != null ? user.getEmail() : "")
                && userRepository.existsByEmailIgnoreCase(newEmail)) {
            throw new CustomerValidationException("Email is already registered");
        }

        if (newPhone != null
                && !newPhone.equals(user.getPhone())
                && userRepository.existsByPhone(newPhone)) {
            throw new CustomerValidationException("Phone number is already registered");
        }

        user.setFirstName(request.getFirstName().trim());
        user.setLastName(request.getLastName().trim());
        user.setEmail(newEmail);
        user.setPhone(newPhone);

        userRepository.save(user);

        return mapToResponse(customer, user);
    }

    // =========================================================
    // DEACTIVATE MY ACCOUNT (soft, reversible by admin)
    // =========================================================

    @Override
    public void deactivateMyAccount(Long userId) {

        validateUserId(userId);

        Customer customer = customerRepository
                .findByUserId(userId)
                .orElseThrow(() ->
                        new CustomerNotFoundException(
                                "Customer profile not found"
                        )
                );

        customer.setActive(false);

        User user = customer.getUser();
        if (user != null) {
            user.setEnabled(false);
            user.incrementTokenVersion();
            userRepository.save(user);
            refreshTokenService.revokeAllUserTokens(user.getId());
        }

        customerRepository.save(customer);
    }

    // =========================================================
    // DELETE MY ACCOUNT (App Store mandatory)
    // Password re-confirm, personal data delete, user anonymize.
    // Orders retained (legal record), FK safe.
    // =========================================================

    @Override
    public void deleteMyAccount(Long userId, String password) {

        validateUserId(userId);

        User user = userRepository
                .findById(userId)
                .orElseThrow(() ->
                        new CustomerUserNotFoundException(
                                "User not found"
                        )
                );

        if (!passwordEncoder.matches(password, user.getPassword())) {
            throw new InvalidCredentialsException(
                    "Invalid password"
            );
        }

        // 1. Personal data delete
        customerRepository.findByUserId(userId).ifPresent(customer -> {
            addressRepository.deleteByCustomer(customer);
            customer.setActive(false);
        });

        cartRepository.findByUserId(userId).ifPresent(cart -> {
            cartItemRepository.deleteByCartId(cart.getId());
            cartRepository.delete(cart);
        });

        wishlistRepository.deleteByUser_Id(userId);

        deviceRegistrationRepository.deleteAll(
                deviceRegistrationRepository.findByUserId(userId)
        );

        // 2. Sessions revoke
        refreshTokenService.revokeAllUserTokens(userId);

        // 3. User anonymize
        user.setEmail(null);
        user.setPhone(null);
        user.setFirstName("Deleted");
        user.setLastName("User");
        user.setPassword(passwordEncoder.encode(UUID.randomUUID().toString()));
        user.setEnabled(false);
        user.setDeletedAt(LocalDateTime.now());
        user.incrementTokenVersion();

        userRepository.save(user);
    }

    // =========================================================
    // VALIDATE USER ID
    // =========================================================

    private void validateUserId(Long userId) {

        if (userId == null || userId <= 0) {
            throw new CustomerUserNotFoundException(
                    "Invalid customer user ID"
            );
        }
    }

    // =========================================================
    // MAP ENTITY → RESPONSE
    // =========================================================

    private CustomerResponse mapToResponse(
            Customer customer,
            User user
    ) {

        return CustomerResponse.builder()
                .customerId(customer.getId())
                .userId(user.getId())
                .firstName(user.getFirstName())
                .lastName(user.getLastName())
                .email(user.getEmail())
                .phone(user.getPhone())
                .active(customer.isActive())
                .build();
    }
}