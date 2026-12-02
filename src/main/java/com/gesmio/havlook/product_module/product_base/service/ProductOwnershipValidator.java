package com.gesmio.havlook.product_module.product_base.service;

import com.gesmio.havlook.auth_module.security.CustomUserDetails;
import com.gesmio.havlook.product_module.productVariant.entity.ProductVariantEntity;
import com.gesmio.havlook.product_module.product_base.entity.ProductEntity;
import com.gesmio.havlook.product_module.product_base.exceptions.ProductNotFoundException;
import com.gesmio.havlook.seller_module.seller.entity.Seller;
import com.gesmio.havlook.seller_module.seller.repository.SellerRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

import java.util.Objects;

/**
 * Enforces multi-tenant ownership on products and all child catalog resources
 * (variants, prices, images, information, specifications, attributes).
 */
@Component
@RequiredArgsConstructor
public class ProductOwnershipValidator {

    private final SellerRepository sellerRepository;

    public Seller getAuthenticatedActiveSeller() {
        Authentication authentication = getAuthentication();
        if (!(authentication.getPrincipal() instanceof CustomUserDetails userDetails)) {
            throw new AccessDeniedException("Authenticated seller user is required");
        }

        Long userId = userDetails.getUserId();
        if (userId == null) {
            throw new AccessDeniedException("Authenticated user ID not found");
        }

        Seller seller = sellerRepository.findByUserId(userId)
                .orElseThrow(() -> new AccessDeniedException("Seller profile not found for authenticated user"));

        if (!seller.isActive()) {
            throw new AccessDeniedException("Seller account is inactive");
        }

        return seller;
    }

    public boolean isAdmin() {
        Authentication authentication = getAuthentication();
        return authentication.getAuthorities().stream()
                .anyMatch(authority -> "ROLE_ADMIN".equals(authority.getAuthority()));
    }

    public void validateProductOwnership(ProductEntity product) {
        if (product == null) {
            throw new ProductNotFoundException("Product not found");
        }

        if (isAdmin()) {
            return;
        }

        Seller authenticatedSeller = getAuthenticatedActiveSeller();

        if (product.getSeller() == null
                || product.getSeller().getId() == null
                || !Objects.equals(product.getSeller().getId(), authenticatedSeller.getId())) {
            throw new AccessDeniedException("You are not authorized to access or modify this product resource");
        }
    }

    public void validateVariantOwnership(ProductVariantEntity variant) {
        if (variant == null || variant.getProductEntity() == null) {
            throw new ProductNotFoundException("Product associated with variant not found");
        }
        validateProductOwnership(variant.getProductEntity());
    }

    private Authentication getAuthentication() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated()) {
            throw new AccessDeniedException("Authenticated user is required");
        }
        return authentication;
    }
}
