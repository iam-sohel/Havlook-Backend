package com.gesmio.havlook.seller_module.sellerVerification.controller;

import com.gesmio.havlook.auth_module.security.CustomUserDetails;
import com.gesmio.havlook.common.dto.CommonResponseDto;
import com.gesmio.havlook.seller_module.sellerVerification.dto.SellerVerificationResponse;
import com.gesmio.havlook.seller_module.sellerVerification.entity.SellerVerification;
import com.gesmio.havlook.seller_module.sellerVerification.mapper.SellerVerificationMapper;
import com.gesmio.havlook.seller_module.sellerVerification.service.SellerVerificationService;

import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/sellers/verification")
@RequiredArgsConstructor
@Validated
@SecurityRequirement(name = "bearerAuth")
public class SellerVerificationController {

    private final SellerVerificationService sellerVerificationService;

    // =========================================================
    // START SELLER VERIFICATION
    // =========================================================

    @PostMapping
    @PreAuthorize("hasRole('SELLER')")
    public ResponseEntity<CommonResponseDto<SellerVerificationResponse>>
    verifySeller(
            Authentication authentication
    ) {

        Long userId =
                getAuthenticatedUserId(authentication);

        SellerVerification verification =
                sellerVerificationService.verifySellerByUserId(
                        userId
                );

        return ResponseEntity
                .status(HttpStatus.OK)
                .body(
                        new CommonResponseDto<>(
                                true,
                                "Seller verification completed",
                                SellerVerificationMapper.toDto(verification)
                        )
                );
    }

    // =========================================================
    // GET MY VERIFICATION
    // =========================================================

    @GetMapping
    @PreAuthorize("hasRole('SELLER')")
    public ResponseEntity<CommonResponseDto<SellerVerificationResponse>>
    getMyVerification(
            Authentication authentication
    ) {

        Long userId =
                getAuthenticatedUserId(authentication);

        SellerVerification verification =
                sellerVerificationService.getVerificationByUserId(
                        userId
                );

        return ResponseEntity.ok(
                new CommonResponseDto<>(
                        true,
                        "Seller verification retrieved successfully",
                        SellerVerificationMapper.toDto(verification)
                )
        );
    }

    // =========================================================
    // ADMIN APPROVE SELLER
    // =========================================================

    @PutMapping("/{sellerId}/approve")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<CommonResponseDto<SellerVerificationResponse>>
    approveSeller(
            Authentication authentication,
            @PathVariable Long sellerId
    ) {

        Long adminUserId =
                getAuthenticatedUserId(authentication);

        SellerVerification verification =
                sellerVerificationService.approveSeller(
                        sellerId,
                        adminUserId
                );

        return ResponseEntity.ok(
                new CommonResponseDto<>(
                        true,
                        "Seller approved successfully",
                        SellerVerificationMapper.toDto(verification)
                )
        );
    }

    // =========================================================
    // ADMIN REJECT SELLER
    // =========================================================

    @PutMapping("/{sellerId}/reject")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<CommonResponseDto<SellerVerificationResponse>>
    rejectSeller(
            Authentication authentication,
            @PathVariable Long sellerId,
            @RequestParam @Size(max = 1000, message = "Rejection reason must not exceed 1000 characters") String reason
    ) {

        Long adminUserId =
                getAuthenticatedUserId(authentication);

        SellerVerification verification =
                sellerVerificationService.rejectSeller(
                        sellerId,
                        adminUserId,
                        reason
                );

        return ResponseEntity.ok(
                new CommonResponseDto<>(
                        true,
                        "Seller rejected successfully",
                        SellerVerificationMapper.toDto(verification)
                )
        );
    }

    // =========================================================
    // GET AUTHENTICATED USER ID
    // =========================================================

    private Long getAuthenticatedUserId(
            Authentication authentication
    ) {

        if (authentication == null
                || !authentication.isAuthenticated()) {

            throw new AccessDeniedException(
                    "Authentication required"
            );
        }

        Object principal =
                authentication.getPrincipal();

        if (principal instanceof CustomUserDetails userDetails) {

            Long userId = userDetails.getUserId();

            if (userId == null || userId <= 0) {
                throw new AccessDeniedException(
                        "Authenticated user ID is invalid"
                );
            }

            return userId;
        }

        try {

            Long userId =
                    Long.valueOf(authentication.getName());

            if (userId <= 0) {
                throw new AccessDeniedException(
                        "Authenticated user ID is invalid"
                );
            }

            return userId;

        } catch (NumberFormatException ex) {

            throw new AccessDeniedException(
                    "Authenticated user ID is invalid"
            );
        }
    }
}