package com.gesmio.havlook.wishlist_module.service;

import com.gesmio.havlook.product_module.productVariant.entity.ProductVariantEntity;
import com.gesmio.havlook.product_module.productVariant.repository.ProductVariantRepository;
import com.gesmio.havlook.product_module.product_base.entity.ProductEntity;
import com.gesmio.havlook.product_module.productPrice.entity.ProductVariantPriceEntity;
import com.gesmio.havlook.product_module.productPrice.repository.ProductVariantPriceRepository;
import com.gesmio.havlook.product_module.productImage.entity.ProductImageEntity;
import com.gesmio.havlook.product_module.productImage.repository.ProductImageRepository;
import com.gesmio.havlook.user_module.entity.User;
import com.gesmio.havlook.user_module.repository.UserRepository;
import com.gesmio.havlook.wishlist_module.dto.WishlistResponseDTO;
import com.gesmio.havlook.wishlist_module.entity.Wishlist;
import com.gesmio.havlook.wishlist_module.exceptions.WishlistAlreadyExistsException;
import com.gesmio.havlook.wishlist_module.exceptions.WishlistNotFoundException;
import com.gesmio.havlook.wishlist_module.exceptions.WishlistProductNotFoundException;
import com.gesmio.havlook.wishlist_module.exceptions.WishlistUserNotFoundException;
import com.gesmio.havlook.wishlist_module.repository.WishlistRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Service
@Transactional
public class WishlistServiceImpl implements WishlistService {

    private final WishlistRepository wishlistRepository;
    private final UserRepository userRepository;
    private final ProductVariantRepository productVariantRepository;
    private final ProductVariantPriceRepository productVariantPriceRepository;
    private final ProductImageRepository productImageRepository;

    public WishlistServiceImpl(
            WishlistRepository wishlistRepository,
            UserRepository userRepository,
            ProductVariantRepository productVariantRepository,
            ProductVariantPriceRepository productVariantPriceRepository,
            ProductImageRepository productImageRepository) {

        this.wishlistRepository = wishlistRepository;
        this.userRepository = userRepository;
        this.productVariantRepository = productVariantRepository;
        this.productVariantPriceRepository = productVariantPriceRepository;
        this.productImageRepository = productImageRepository;
    }

    @Override
    public WishlistResponseDTO addToWishlist(
            Long userId,
            Long productId) {

        User user = userRepository.findById(userId)
                .orElseThrow(() ->
                        new WishlistUserNotFoundException(
                                "User not found with id: " + userId
                        )
                );

        List<ProductVariantEntity> variants =
                productVariantRepository.findByProductEntity_Id(productId);

        if (variants.isEmpty()) {
            throw new WishlistProductNotFoundException(
                    "No product variant found for product id: " + productId
            );
        }

        ProductVariantEntity variant = variants.get(0);

        if (wishlistRepository.existsByUser_IdAndProductVariant_Id(
                userId,
                variant.getId())) {

            throw new WishlistAlreadyExistsException(
                    "Product is already in the wishlist"
            );
        }

        Wishlist wishlist = new Wishlist(user, variant);

        Wishlist savedWishlist = wishlistRepository.save(wishlist);

        return mapToDTOs(List.of(savedWishlist)).get(0);
    }

    @Override
    @Transactional(readOnly = true)
    public List<WishlistResponseDTO> getUserWishlist(Long userId) {

        if (!userRepository.existsById(userId)) {
            throw new WishlistUserNotFoundException(
                    "User not found with id: " + userId
            );
        }

        List<Wishlist> wishlists =
                wishlistRepository.findByUser_IdOrderByCreatedAtDesc(userId);

        return mapToDTOs(wishlists);
    }

    @Override
    public void removeFromWishlist(
            Long userId,
            Long productId) {

        List<ProductVariantEntity> variants =
                productVariantRepository.findByProductEntity_Id(productId);

        if (variants.isEmpty()) {
            throw new WishlistProductNotFoundException(
                    "Product not found with id: " + productId
            );
        }

        ProductVariantEntity variant = variants.get(0);

        if (!wishlistRepository.existsByUser_IdAndProductVariant_Id(
                userId,
                variant.getId())) {

            throw new WishlistNotFoundException(
                    "Product is not present in wishlist"
            );
        }

        wishlistRepository.deleteByUser_IdAndProductVariant_Id(
                userId,
                variant.getId()
        );
    }

    @Override
    public void clearWishlist(Long userId) {

        if (!userRepository.existsById(userId)) {
            throw new WishlistUserNotFoundException(
                    "User not found with id: " + userId
            );
        }

        wishlistRepository.deleteByUser_Id(userId);
    }

    /**
     * Maps wishlist entries using one batched price query and one batched image
     * query, avoiding per-item metadata queries when a wishlist has many items.
     */
    private List<WishlistResponseDTO> mapToDTOs(List<Wishlist> wishlists) {

        if (wishlists.isEmpty()) {
            return List.of();
        }

        Set<Long> variantIds = new LinkedHashSet<>();
        Set<Long> productIds = new LinkedHashSet<>();

        for (Wishlist wishlist : wishlists) {
            ProductVariantEntity variant = wishlist.getProductVariant();
            variantIds.add(variant.getId());
            productIds.add(variant.getProductEntity().getId());
        }

        Map<Long, Double> pricesByVariantId = new HashMap<>();
        List<ProductVariantPriceEntity> prices =
                productVariantPriceRepository.findByProductVariantIdIn(variantIds);
        for (ProductVariantPriceEntity price : prices) {
            if (price.getSellingPrice() != null) {
                pricesByVariantId.putIfAbsent(
                        price.getProductVariant().getId(),
                        price.getSellingPrice().doubleValue()
                );
            }
        }

        Map<Long, List<ProductImageEntity>> imagesByProductId = new HashMap<>();
        List<ProductImageEntity> images =
                productImageRepository.findByProductEntity_IdInOrderByDisplayOrderAsc(
                        List.copyOf(productIds)
                );
        for (ProductImageEntity image : images) {
            Long productId = image.getProductEntity().getId();
            imagesByProductId
                    .computeIfAbsent(productId, ignored -> new ArrayList<>())
                    .add(image);
        }

        List<WishlistResponseDTO> result = new ArrayList<>(wishlists.size());
        for (Wishlist wishlist : wishlists) {
            ProductVariantEntity variant = wishlist.getProductVariant();
            ProductEntity product = variant.getProductEntity();
            List<ProductImageEntity> productImages =
                    imagesByProductId.getOrDefault(product.getId(), List.of());

            String imageUrl = productImages.stream()
                    .filter(image -> Boolean.TRUE.equals(image.getIsPrimary()))
                    .findFirst()
                    .map(ProductImageEntity::getImageUrl)
                    .orElseGet(() -> productImages.stream()
                            .findFirst()
                            .map(ProductImageEntity::getImageUrl)
                            .orElse(null));

            result.add(new WishlistResponseDTO(
                    wishlist.getId(),
                    product.getId(),
                    variant.getId(),
                    product.getSlug(),
                    product.getName(),
                    product.getDescription(),
                    pricesByVariantId.get(variant.getId()),
                    imageUrl,
                    wishlist.getCreatedAt()
            ));
        }

        return result;
    }
}
