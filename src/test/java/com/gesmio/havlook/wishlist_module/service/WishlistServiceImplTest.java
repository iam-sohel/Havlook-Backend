package com.gesmio.havlook.wishlist_module.service;

import com.gesmio.havlook.product_module.product_base.entity.ProductEntity;
import com.gesmio.havlook.product_module.productImage.entity.ProductImageEntity;
import com.gesmio.havlook.product_module.productImage.repository.ProductImageRepository;
import com.gesmio.havlook.product_module.productPrice.entity.ProductVariantPriceEntity;
import com.gesmio.havlook.product_module.productPrice.repository.ProductVariantPriceRepository;
import com.gesmio.havlook.product_module.productVariant.entity.ProductVariantEntity;
import com.gesmio.havlook.product_module.productVariant.repository.ProductVariantRepository;
import com.gesmio.havlook.user_module.repository.UserRepository;
import com.gesmio.havlook.wishlist_module.dto.WishlistResponseDTO;
import com.gesmio.havlook.wishlist_module.entity.Wishlist;
import com.gesmio.havlook.wishlist_module.repository.WishlistRepository;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class WishlistServiceImplTest {

    @Mock private WishlistRepository wishlistRepository;
    @Mock private UserRepository userRepository;
    @Mock private ProductVariantRepository productVariantRepository;
    @Mock private ProductVariantPriceRepository productVariantPriceRepository;
    @Mock private ProductImageRepository productImageRepository;

    @InjectMocks private WishlistServiceImpl wishlistService;

    @Test
    void getUserWishlistBatchLoadsMetadataAndUsesImageFallbacks() {
        LocalDateTime addedAt = LocalDateTime.parse("2026-12-14T10:15:30");
        WishlistFixture primary = fixture(700L, 91L, 33L, "wireless-mouse", addedAt);
        WishlistFixture fallback = fixture(701L, 92L, 34L, "usb-keyboard", addedAt);
        WishlistFixture missing = fixture(702L, 93L, 35L, "usb-hub", addedAt);

        when(userRepository.existsById(42L)).thenReturn(true);
        when(wishlistRepository.findByUser_IdOrderByCreatedAtDesc(42L))
                .thenReturn(List.of(primary.wishlist(), fallback.wishlist(), missing.wishlist()));

        ProductVariantPriceEntity primaryPrice = mock(ProductVariantPriceEntity.class);
        when(primaryPrice.getProductVariant()).thenReturn(primary.variant());
        when(primaryPrice.getSellingPrice()).thenReturn(new BigDecimal("799.00"));

        ProductVariantPriceEntity fallbackPrice = mock(ProductVariantPriceEntity.class);
        when(fallbackPrice.getProductVariant()).thenReturn(fallback.variant());
        when(fallbackPrice.getSellingPrice()).thenReturn(new BigDecimal("1299.00"));

        when(productVariantPriceRepository.findByProductVariantIdIn(anyCollection()))
                .thenReturn(List.of(primaryPrice, fallbackPrice));

        ProductImageEntity primaryImage = image(primary.product(), true,
                "https://cdn.example.test/mouse-primary.webp");
        ProductImageEntity fallbackImage = image(fallback.product(), false,
                "https://cdn.example.test/keyboard-fallback.webp");

        when(productImageRepository.findByProductEntity_IdInOrderByDisplayOrderAsc(
                List.of(33L, 34L, 35L)))
                .thenReturn(List.of(primaryImage, fallbackImage));

        List<WishlistResponseDTO> result = wishlistService.getUserWishlist(42L);

        assertEquals(3, result.size());

        assertEquals(91L, result.get(0).getVariantId());
        assertEquals("wireless-mouse", result.get(0).getSlug());
        assertEquals(799.0, result.get(0).getPrice(), 0.001);
        assertEquals("https://cdn.example.test/mouse-primary.webp",
                result.get(0).getImageUrl());
        assertEquals(addedAt, result.get(0).getAddedAt());

        assertEquals(92L, result.get(1).getVariantId());
        assertEquals(1299.0, result.get(1).getPrice(), 0.001);
        assertEquals("https://cdn.example.test/keyboard-fallback.webp",
                result.get(1).getImageUrl());

        assertEquals(93L, result.get(2).getVariantId());
        assertEquals("usb-hub", result.get(2).getSlug());
        assertNull(result.get(2).getPrice());
        assertNull(result.get(2).getImageUrl());

        verify(productVariantPriceRepository, times(1))
                .findByProductVariantIdIn(anyCollection());
        verify(productImageRepository, times(1))
                .findByProductEntity_IdInOrderByDisplayOrderAsc(List.of(33L, 34L, 35L));
    }

    private WishlistFixture fixture(
            Long wishlistId,
            Long variantId,
            Long productId,
            String slug,
            LocalDateTime addedAt) {

        ProductVariantEntity variant = mock(ProductVariantEntity.class);
        ProductEntity product = mock(ProductEntity.class);
        Wishlist wishlist = mock(Wishlist.class);

        when(wishlist.getId()).thenReturn(wishlistId);
        when(wishlist.getCreatedAt()).thenReturn(addedAt);
        when(wishlist.getProductVariant()).thenReturn(variant);
        when(variant.getId()).thenReturn(variantId);
        when(variant.getProductEntity()).thenReturn(product);
        when(product.getId()).thenReturn(productId);
        when(product.getSlug()).thenReturn(slug);
        when(product.getName()).thenReturn("Product " + productId);
        when(product.getDescription()).thenReturn("Description " + productId);

        return new WishlistFixture(wishlist, variant, product);
    }

    private ProductImageEntity image(
            ProductEntity product,
            boolean primary,
            String imageUrl) {

        ProductImageEntity image = mock(ProductImageEntity.class);
        when(image.getProductEntity()).thenReturn(product);
        when(image.getIsPrimary()).thenReturn(primary);
        when(image.getImageUrl()).thenReturn(imageUrl);
        return image;
    }

    private record WishlistFixture(
            Wishlist wishlist,
            ProductVariantEntity variant,
            ProductEntity product) {
    }
}
