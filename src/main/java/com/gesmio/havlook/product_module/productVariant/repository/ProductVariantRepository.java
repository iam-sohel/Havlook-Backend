package com.gesmio.havlook.product_module.productVariant.repository;

import com.gesmio.havlook.product_module.productVariant.entity.ProductVariantEntity;
import com.gesmio.havlook.product_module.productVariant.entity.ProductVariantStatus;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

import com.gesmio.havlook.product_module.productVariant.repository.HomepageVariantProjection;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.Collection;

@Repository
public interface ProductVariantRepository
        extends JpaRepository<ProductVariantEntity, Long> {

    boolean existsBySkuIgnoreCase(String sku);

    boolean existsBySkuIgnoreCaseAndIdNot(
            String sku,
            Long id
    );

    Optional<ProductVariantEntity> findBySkuIgnoreCase(
            String sku
    );

    List<ProductVariantEntity> findByProductEntity_Id(
            Long productId
    );

    List<ProductVariantEntity> findByProductEntity_IdAndStatus(
            Long productId,
            ProductVariantStatus status
    );

    List<ProductVariantEntity> findByProductEntity_IdInAndStatus(
            List<Long> productIds,
            ProductVariantStatus status
    );

    List<ProductVariantEntity> findByIdInAndStatus(
            Collection<Long> ids,
            ProductVariantStatus status
    );

    Page<ProductVariantEntity> findByProductEntity_Id(
            Long productId,
            Pageable pageable
    );

    Page<ProductVariantEntity> findByProductEntity_IdAndStatus(
            Long productId,
            ProductVariantStatus status,
            Pageable pageable
    );

    Optional<ProductVariantEntity> findByIdAndStatus(
            Long id,
            ProductVariantStatus status
    );
    List<ProductVariantEntity> findByProductEntity_IdInOrderByIdAsc(
            Collection<Long> productIds
    );

    @Query("""
    SELECT v.id AS id, v.productEntity.id AS productId
    FROM ProductVariantEntity v
    WHERE v.productEntity.id IN :productIds
    ORDER BY v.id ASC
""")
    List<HomepageVariantProjection> findHomepageVariants(
            @Param("productIds") Collection<Long> productIds
    );
}