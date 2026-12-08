package com.gesmio.havlook.product_module.productPrice.repository;

import com.gesmio.havlook.product_module.productPrice.entity.ProductVariantPriceEntity;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.Collection;

@Repository
public interface ProductVariantPriceRepository
        extends JpaRepository<ProductVariantPriceEntity, Long> {

    Optional<ProductVariantPriceEntity> findByProductVariantId(
            Long productVariantId
    );

    List<ProductVariantPriceEntity> findByProductVariantIdIn(
            Collection<Long> variantIds
    );

    boolean existsByProductVariantId(
            Long productVariantId
    );

    @Query("""
    SELECT
        p.productVariant.id AS variantId,
        p.sellingPrice AS sellingPrice,
        p.mrp AS mrp,
        p.currency AS currency
    FROM ProductVariantPriceEntity p
    WHERE p.productVariant.id IN :variantIds
""")
    List<HomepagePriceProjection> findHomepagePrices(
            @Param("variantIds") Collection<Long> variantIds
    );
}