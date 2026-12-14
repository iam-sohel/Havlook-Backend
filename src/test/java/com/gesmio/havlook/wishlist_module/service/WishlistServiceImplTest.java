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
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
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
    void getUserWishlistReturnsProductSlugVariantPriceAndPrimaryImage() {
        ProductVariantEntity variant = org.mockito.Mockito.mock(ProductVariantEntity.class);
        ProductEntity product = org.mockito.Mockito.mock(ProductEntity.class);
        Wishlist wishlist = org.mockito.Mockito.mock(Wishlist.class);
        ProductVariantPriceEntity price = org.mockito.Mockito.mock(ProductVariantPriceEntity.class);
        ProductImageEntity image = org.mockito.Mockito.mock(ProductImageEntity.class);

        LocalDateTime addedAt = LocalDateTime.parse("2026-12-14T10:15:30");

        when(userRepository.existsById(42L)).thenReturn(true);
        when(wishlistRepository.findByUser_IdOrderByCreatedAtDesc(42L))
                .thenReturn(List.of(wishlist));
        when(wishlist.getId()).thenReturn(700L);
        when(wishlist.getCreatedAt()).thenReturn(addedAt);
        when(wishlist.getProductVariant()).thenReturn(variant);
        when(variant.getId()).thenReturn(91L);
        when(variant.getProductEntity()).thenReturn(product);
        when(product.getId()).thenReturn(33L);
        when(product.getSlug()).thenReturn("wireless-mouse");
        when(product.getName()).thenReturn("Wireless Mouse");
        when(product.getDescription()).thenReturn("Bluetooth mouse");
        when(productVariantPriceRepository.findByProductVariantId(91L))
                .thenReturn(Optional.of(price));
        when(price.getSellingPrice()).thenReturn(new BigDecimal("799.00"));
        when(productImageRepository.findByProductEntity_IdAndIsPrimaryTrue(33L))
                .thenReturn(List.of(image));
        when(image.getImageUrl()).thenReturn("https://cdn.example.test/mouse.webp");

        List<WishlistResponseDTO> result = wishlistService.getUserWishlist(42L);

        assertEquals(1, result.size());
        WishlistResponseDTO dto = result.get(0);
        assertEquals(700L, dto.getWishlistId());
        assertEquals(33L, dto.getProductId());
        assertEquals(91L, dto.getVariantId());
        assertEquals("wireless-mouse", dto.getSlug());
        assertEquals("Wireless Mouse", dto.getProductName());
        assertEquals(799.0, dto.getPrice(), 0.001);
        assertEquals("https://cdn.example.test/mouse.webp", dto.getImageUrl());
        assertEquals(addedAt, dto.getAddedAt());
    }
}
