package com.gesmio.havlook.address_module.controller;

import com.gesmio.havlook.address_module.dto.AddressRequestDTO;
import com.gesmio.havlook.address_module.dto.AddressResponseDTO;
import com.gesmio.havlook.address_module.service.AddressService;
import com.gesmio.havlook.auth_module.security.CustomUserDetails;
import com.gesmio.havlook.common.dto.CommonResponseDto;

import io.swagger.v3.oas.annotations.security.SecurityRequirement;

import jakarta.validation.Valid;

import lombok.RequiredArgsConstructor;

import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/addresses")
@RequiredArgsConstructor
@PreAuthorize("hasRole('CUSTOMER')")
@SecurityRequirement(name = "bearerAuth")
public class AddressController {

    private final AddressService addressService;


    // =========================================================
    // ADD ADDRESS
    // =========================================================

    @PostMapping
    public ResponseEntity<CommonResponseDto<AddressResponseDTO>> addAddress(
            Authentication authentication,
            @Valid @RequestBody AddressRequestDTO requestDto
    ) {

        Long userId = getAuthenticatedUserId(authentication);

        AddressResponseDTO response =
                addressService.addAddress(
                        userId,
                        requestDto
                );

        return ResponseEntity.ok(
                new CommonResponseDto<>(
                        true,
                        "Address added successfully",
                        response
                )
        );
    }


    // =========================================================
    // GET ALL ADDRESSES
    // =========================================================

    @GetMapping
    public ResponseEntity<CommonResponseDto<List<AddressResponseDTO>>>
    getUserAddresses(
            Authentication authentication
    ) {

        Long userId = getAuthenticatedUserId(authentication);

        List<AddressResponseDTO> response =
                addressService.getUserAddresses(userId);

        return ResponseEntity.ok(
                new CommonResponseDto<>(
                        true,
                        "Addresses retrieved successfully",
                        response
                )
        );
    }


    // =========================================================
    // GET ADDRESS BY ID
    // =========================================================

    @GetMapping("/{id}")
    public ResponseEntity<CommonResponseDto<AddressResponseDTO>>
    getAddressById(
            Authentication authentication,
            @PathVariable Long id
    ) {

        Long userId = getAuthenticatedUserId(authentication);

        AddressResponseDTO response =
                addressService.getAddressById(
                        userId,
                        id
                );

        return ResponseEntity.ok(
                new CommonResponseDto<>(
                        true,
                        "Address retrieved successfully",
                        response
                )
        );
    }


    // =========================================================
    // UPDATE ADDRESS
    // =========================================================

    @PutMapping("/{id}")
    public ResponseEntity<CommonResponseDto<AddressResponseDTO>>
    updateAddress(
            Authentication authentication,
            @PathVariable Long id,
            @Valid @RequestBody AddressRequestDTO requestDto
    ) {

        Long userId = getAuthenticatedUserId(authentication);

        AddressResponseDTO response =
                addressService.updateAddress(
                        userId,
                        id,
                        requestDto
                );

        return ResponseEntity.ok(
                new CommonResponseDto<>(
                        true,
                        "Address updated successfully",
                        response
                )
        );
    }


    // =========================================================
    // DELETE ADDRESS
    // =========================================================

    @DeleteMapping("/{id}")
    public ResponseEntity<CommonResponseDto<Void>>
    deleteAddress(
            Authentication authentication,
            @PathVariable Long id
    ) {

        Long userId = getAuthenticatedUserId(authentication);

        addressService.deleteAddress(
                userId,
                id
        );

        return ResponseEntity.ok(
                new CommonResponseDto<>(
                        true,
                        "Address deleted successfully",
                        null
                )
        );
    }


    // =========================================================
    // SET DEFAULT ADDRESS
    // =========================================================

    @PatchMapping("/{id}/default")
    public ResponseEntity<CommonResponseDto<AddressResponseDTO>>
    setDefaultAddress(
            Authentication authentication,
            @PathVariable Long id
    ) {

        Long userId = getAuthenticatedUserId(authentication);

        AddressResponseDTO response =
                addressService.setDefaultAddress(
                        userId,
                        id
                );

        return ResponseEntity.ok(
                new CommonResponseDto<>(
                        true,
                        "Default address updated successfully",
                        response
                )
        );
    }

    private Long getAuthenticatedUserId(Authentication authentication) {
        if (authentication == null || !authentication.isAuthenticated()) {
            throw new AccessDeniedException("Authenticated user is required");
        }
        if (authentication.getPrincipal() instanceof CustomUserDetails userDetails
                && userDetails.getUserId() != null) {
            return userDetails.getUserId();
        }
        try {
            return Long.valueOf(authentication.getName());
        } catch (NumberFormatException ex) {
            throw new AccessDeniedException("Invalid authenticated user principal");
        }
    }
}