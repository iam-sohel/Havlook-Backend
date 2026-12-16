package com.gesmio.havlook.seller_module.product.controller;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import com.gesmio.havlook.common.dto.CommonResponseDto;
import com.gesmio.havlook.seller_module.auth.SellerAuthorizationService;
import com.gesmio.havlook.seller_module.product.dto.BulkProductCreateResponse;
import com.gesmio.havlook.seller_module.product.dto.SellerProductCreateRequest;
import com.gesmio.havlook.seller_module.product.dto.SellerProductResponse;
import com.gesmio.havlook.seller_module.product.service.BulkProductService;
import com.gesmio.havlook.seller_module.product.service.SellerProductService;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@RestController
@RequestMapping("/api/v1/sellers/products")
@RequiredArgsConstructor
@PreAuthorize("hasRole('SELLER')")
@SecurityRequirement(name = "bearerAuth")
public class SellerProductController {

    private final SellerProductService sellerProductService;
    private final SellerAuthorizationService sellerAuthorizationService;

    // =========================================================
    // CREATE PRODUCT
    // =========================================================

    @PostMapping(
            consumes = MediaType.MULTIPART_FORM_DATA_VALUE,
            produces = MediaType.APPLICATION_JSON_VALUE
    )
    public ResponseEntity<CommonResponseDto<SellerProductResponse>> createProduct(

            @Valid @RequestPart("productData")
            SellerProductCreateRequest request,

            @RequestPart(
                    value = "images",
                    required = false
            )
            MultipartFile[] images,

            Authentication authentication
    ) {

        Long userId = getUserId(authentication);

        sellerAuthorizationService.getAuthorizedSeller(userId);

        SellerProductResponse response =
                sellerProductService.createProduct(
                        userId,
                        request,
                        images
                );

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(
                        new CommonResponseDto<>(
                                true,
                                "Product created successfully",
                                response
                        )
                );
    }

    // =========================================================
    // GET AUTHENTICATED USER ID
    // =========================================================

    private Long getUserId(Authentication authentication) {

        if (authentication == null ||
                !authentication.isAuthenticated()) {

            throw new AccessDeniedException(
                    "Authentication required"
            );
        }

        String authenticatedUserId = authentication.getName();

        try {

            Long userId = Long.valueOf(authenticatedUserId);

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

    private final BulkProductService bulkProductService;

    @PostMapping(
            value = "/bulk",
            consumes = MediaType.APPLICATION_JSON_VALUE,
            produces = MediaType.APPLICATION_JSON_VALUE
    )
    public ResponseEntity<CommonResponseDto<BulkProductCreateResponse>>
    createBulkProducts(
            @RequestBody List<SellerProductCreateRequest> requests,
            Authentication authentication) {

        Long userId = getUserId(authentication);

        sellerAuthorizationService.getAuthorizedSeller(userId);

        BulkProductCreateResponse response =
                bulkProductService.createProducts(userId, requests);

        return ResponseEntity.ok(
                new CommonResponseDto<>(
                        true,
                        "Bulk product processing completed",
                        response
                )
        );
    }


    // =========================================================
    // GET SELLER PRODUCTS - PAGINATION
    // =========================================================

    @GetMapping
    public ResponseEntity<CommonResponseDto<Page<SellerProductResponse>>>
    getSellerProducts(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            Authentication authentication
    ) {

        Long userId = getUserId(authentication);

        sellerAuthorizationService.getAuthorizedSeller(userId);

        Pageable pageable = PageRequest.of(
                Math.max(page, 0),
                Math.min(Math.max(size, 1), 100),
                Sort.by(Sort.Direction.DESC, "createdAt")
        );

        Page<SellerProductResponse> response =
                sellerProductService.getSellerProducts(
                        userId,
                        pageable
                );

        return ResponseEntity.ok(
                new CommonResponseDto<>(
                        true,
                        "Seller products retrieved successfully",
                        response
                )
        );
    }

    // =========================================================
    // SEARCH SELLER PRODUCTS
    // =========================================================

    @GetMapping("/search")
    public ResponseEntity<CommonResponseDto<Page<SellerProductResponse>>>
    searchSellerProducts(
            @RequestParam(required = false) String keyword,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            Authentication authentication
    ) {

        Long userId = getUserId(authentication);

        sellerAuthorizationService.getAuthorizedSeller(userId);

        Pageable pageable = PageRequest.of(
                Math.max(page, 0),
                Math.min(Math.max(size, 1), 100),
                Sort.by(Sort.Direction.DESC, "createdAt")
        );

        Page<SellerProductResponse> response =
                sellerProductService.searchSellerProducts(
                        userId,
                        keyword,
                        pageable
                );

        return ResponseEntity.ok(
                new CommonResponseDto<>(
                        true,
                        "Seller product search completed",
                        response
                )
        );
    }

    // =========================================================
    // GET SELLER PRODUCT DETAILS
    // =========================================================

    @GetMapping("/{productId}")
    public ResponseEntity<CommonResponseDto<SellerProductResponse>>
    getSellerProductById(
            @PathVariable Long productId,
            Authentication authentication
    ) {

        Long userId = getUserId(authentication);

        sellerAuthorizationService.getAuthorizedSeller(userId);

        SellerProductResponse response =
                sellerProductService.getSellerProductById(
                        userId,
                        productId
                );

        return ResponseEntity.ok(
                new CommonResponseDto<>(
                        true,
                        "Product details retrieved successfully",
                        response
                )
        );
    }

    // =========================================================
    // UPDATE SELLER PRODUCT
    // =========================================================

    @PutMapping(
            value = "/{productId}",
            consumes = MediaType.MULTIPART_FORM_DATA_VALUE,
            produces = MediaType.APPLICATION_JSON_VALUE
    )
    public ResponseEntity<CommonResponseDto<SellerProductResponse>>
    updateProduct(
            @PathVariable Long productId,

            @Valid @RequestPart("productData")
            SellerProductCreateRequest request,

            @RequestPart(value = "images", required = false)
            MultipartFile[] images,

            Authentication authentication
    ) {

        Long userId = getUserId(authentication);

        sellerAuthorizationService.getAuthorizedSeller(userId);

        SellerProductResponse response =
                sellerProductService.updateProduct(
                        userId,
                        productId,
                        request,
                        images
                );

        return ResponseEntity.ok(
                new CommonResponseDto<>(
                        true,
                        "Product updated successfully",
                        response
                )
        );
    }

    // =========================================================
    // ACTIVATE / DEACTIVATE PRODUCT
    // =========================================================

    @PatchMapping("/{productId}/status")
    public ResponseEntity<CommonResponseDto<SellerProductResponse>>
    updateProductStatus(
            @PathVariable Long productId,
            @RequestParam boolean active,
            Authentication authentication
    ) {

        Long userId = getUserId(authentication);

        sellerAuthorizationService.getAuthorizedSeller(userId);

        SellerProductResponse response =
                sellerProductService.updateProductStatus(
                        userId,
                        productId,
                        active
                );

        return ResponseEntity.ok(
                new CommonResponseDto<>(
                        true,
                        active
                                ? "Product activated successfully"
                                : "Product deactivated successfully",
                        response
                )
        );
    }

    // =========================================================
    // DELETE / DEACTIVATE PRODUCT
    // =========================================================

    @DeleteMapping("/{productId}")
    public ResponseEntity<CommonResponseDto<Void>>
    deleteProduct(
            @PathVariable Long productId,
            Authentication authentication
    ) {

        Long userId = getUserId(authentication);

        sellerAuthorizationService.getAuthorizedSeller(userId);

        sellerProductService.deleteProduct(
                userId,
                productId
        );

        return ResponseEntity.ok(
                new CommonResponseDto<>(
                        true,
                        "Product deactivated successfully",
                        null
                )
        );
    }

}