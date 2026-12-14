package com.gesmio.havlook.wishlist_module.service;

import com.gesmio.havlook.product_module.productVariant.entity.ProductVariantEntity;
import com.gesmio.havlook.product_module.productVariant.repository.ProductVariantRepository;
import com.gesmio.havlook.product_module.product_base.entity.ProductEntity;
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

import java.util.List;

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

        return mapToDTO(savedWishlist);
    }

    @Override
    @Transactional(readOnly = true)
    public List<WishlistResponseDTO> getUserWishlist(Long userId) {

        if (!userRepository.existsById(userId)) {
            throw new WishlistUserNotFoundException(
                    "User not found with id: " + userId
            );
        }

        return wishlistRepository
                .findByUser_IdOrderByCreatedAtDesc(userId)
                .stream()
                .map(this::mapToDTO)
                .toList();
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

    private WishlistResponseDTO mapToDTO(Wishlist wishlist) {

        ProductVariantEntity variant =
                wishlist.getProductVariant();

        ProductEntity product =
                variant.getProductEntity();

        Double price = productVariantPriceRepository
                .findByProductVariantId(variant.getId())
                .map(entity -> entity.getSellingPrice() == null
                        ? null
                        : entity.getSellingPrice().doubleValue())
                .orElse(null);

        List<ProductImageEntity> primaryImages =
                productImageRepository.findByProductEntity_IdAndIsPrimaryTrue(product.getId());
        String imageUrl = primaryImages.stream()
                .findFirst()
                .map(ProductImageEntity::getImageUrl)
                .orElseGet(() -> productImageRepository
                        .findByProductEntity_IdOrderByDisplayOrderAsc(product.getId())
                        .stream()
                        .findFirst()
                        .map(ProductImageEntity::getImageUrl)
                        .orElse(null));

        return new WishlistResponseDTO(
                wishlist.getId(),
                product.getId(),
                variant.getId(),
                product.getSlug(),
                product.getName(),
                product.getDescription(),
                price,
                imageUrl,
                wishlist.getCreatedAt()
        );
    }
}