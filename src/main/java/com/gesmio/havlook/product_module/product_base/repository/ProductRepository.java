
package com.gesmio.havlook.product_module.product_base.repository;

import com.gesmio.havlook.product_module.product_base.dto.ProductResponse;
import com.gesmio.havlook.product_module.product_base.entity.ProductStatus;
import com.gesmio.havlook.product_module.product_base.entity.ProductEntity;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface ProductRepository extends JpaRepository<ProductEntity, Long> {

    boolean existsBySlugIgnoreCase(String slug);

    boolean existsBySlugIgnoreCaseAndIdNot(String slug, Long id);

    Optional<ProductEntity> findByIdAndStatus(
            Long id,
            ProductStatus status
    );

    Optional<ProductEntity> findBySlugIgnoreCaseAndStatus(
            String slug,
            ProductStatus status
    );

    @EntityGraph(attributePaths = {"category", "subCategory"})
    Page<ProductEntity> findAllByStatus(
            ProductStatus status,
            Pageable pageable
    );

    // =========================================================
    // HOMEPAGE - ELECTRONICS
    // Mobiles + genuine laptop-name matches
    // =========================================================

    @EntityGraph(attributePaths = {"category", "subCategory"})
    @Query("""
        SELECT p
        FROM ProductEntity p
        JOIN p.subCategory sc
        WHERE p.status = :status
          AND (
              LOWER(sc.name) = 'mobiles'
              OR (
                  LOWER(sc.name) = 'all electronics'
                  AND (
                      LOWER(p.name) LIKE '%laptop%'
                      OR LOWER(p.name) LIKE '%notebook%'
                      OR LOWER(p.name) LIKE '%macbook%'
                      OR LOWER(p.name) LIKE '%chromebook%'
                  )
                  AND LOWER(p.name) NOT LIKE '%laptop bag%'
                  AND LOWER(p.name) NOT LIKE '%laptop stand%'
                  AND LOWER(p.name) NOT LIKE '%laptop table%'
                  AND LOWER(p.name) NOT LIKE '%laptop sleeve%'
                  AND LOWER(p.name) NOT LIKE '%laptop adapter%'
                  AND LOWER(p.name) NOT LIKE '%laptop charger%'
                  AND LOWER(p.name) NOT LIKE '%laptop cleaning%'
                  AND LOWER(p.name) NOT LIKE '%laptop warranty%'
                  AND LOWER(p.name) NOT LIKE '%laptop backpack%'
                  AND LOWER(p.name) NOT LIKE '%laptop cooling pad%'
              )
          )
        ORDER BY p.createdAt DESC
        """)
    List<ProductEntity> findHomepageElectronics(
            @Param("status") ProductStatus status,
            Pageable pageable
    );

    // =========================================================
    // HOMEPAGE - FASHION
    // =========================================================

    @EntityGraph(attributePaths = {"category", "subCategory"})
    @Query("""
        SELECT p
        FROM ProductEntity p
        JOIN p.subCategory sc
        WHERE p.status = :status
          AND LOWER(sc.name) IN (
              'clothing',
              'men''s fashion',
              'kids'' fashion'
          )
        ORDER BY p.createdAt DESC
        """)
    List<ProductEntity> findHomepageFashion(
            @Param("status") ProductStatus status,
            Pageable pageable
    );

    // =========================================================
    // HOMEPAGE - FEATURED
    // Electronics + Fashion
    // =========================================================

    @EntityGraph(attributePaths = {"category", "subCategory"})
    @Query("""
        SELECT p
        FROM ProductEntity p
        JOIN p.subCategory sc
        WHERE p.status = :status
          AND (
              LOWER(sc.name) IN (
                  'mobiles',
                  'clothing',
                  'men''s fashion',
                  'kids'' fashion'
              )
              OR (
                  LOWER(sc.name) = 'all electronics'
                  AND (
                      LOWER(p.name) LIKE '%laptop%'
                      OR LOWER(p.name) LIKE '%notebook%'
                      OR LOWER(p.name) LIKE '%macbook%'
                      OR LOWER(p.name) LIKE '%chromebook%'
                  )
                  AND LOWER(p.name) NOT LIKE '%laptop bag%'
                  AND LOWER(p.name) NOT LIKE '%laptop stand%'
                  AND LOWER(p.name) NOT LIKE '%laptop table%'
                  AND LOWER(p.name) NOT LIKE '%laptop sleeve%'
                  AND LOWER(p.name) NOT LIKE '%laptop adapter%'
                  AND LOWER(p.name) NOT LIKE '%laptop charger%'
                  AND LOWER(p.name) NOT LIKE '%laptop cleaning%'
                  AND LOWER(p.name) NOT LIKE '%laptop warranty%'
                  AND LOWER(p.name) NOT LIKE '%laptop backpack%'
                  AND LOWER(p.name) NOT LIKE '%laptop cooling pad%'
              )
          )
        ORDER BY p.createdAt DESC
        """)
    List<ProductEntity> findHomepageFeatured(
            @Param("status") ProductStatus status,
            Pageable pageable
    );

    // =========================================================
    // HOMEPAGE - ACTIVE DEALS
    // =========================================================

    @EntityGraph(attributePaths = {"category", "subCategory"})
    @Query("""
        SELECT p
        FROM ProductEntity p
        WHERE p.status = :status
          AND EXISTS (
              SELECT price.id
              FROM ProductVariantPriceEntity price
              JOIN price.productVariant variant
              WHERE variant.productEntity = p
                AND variant.status = com.gesmio.havlook.product_module.productVariant.entity.ProductVariantStatus.ACTIVE
                AND price.mrp > price.sellingPrice
                AND price.discountPercentage > 0
                AND (
                    price.effectiveFrom IS NULL
                    OR price.effectiveFrom <= CURRENT_TIMESTAMP
                )
                AND (
                    price.effectiveUntil IS NULL
                    OR price.effectiveUntil >= CURRENT_TIMESTAMP
                )
          )
        ORDER BY p.createdAt DESC
        """)
    List<ProductEntity> findHomepageDeals(
            @Param("status") ProductStatus status,
            Pageable pageable
    );

    // =========================================================
    // EXISTING PRODUCT METHODS
    // =========================================================

    Page<ProductEntity> findAllByCategoryIdAndStatus(
            Long categoryId,
            ProductStatus status,
            Pageable pageable
    );

    @Query(
            value = """
            SELECT new com.gesmio.havlook.product_module.product_base.dto.ProductResponse(
                p.id,
                c.id,
                c.name,
                sc.id,
                sc.name,
                b.id,
                p.name,
                p.slug,
                p.description,
                p.status,
                p.createdAt,
                p.updatedAt
            )
            FROM ProductEntity p
            JOIN p.category c
            JOIN p.subCategory sc
            LEFT JOIN p.brand b
            WHERE c.id = :categoryId
              AND p.status = :status
            ORDER BY p.name ASC
            """,
            countQuery = """
            SELECT COUNT(p)
            FROM ProductEntity p
            JOIN p.category c
            JOIN p.subCategory sc
            WHERE c.id = :categoryId
              AND p.status = :status
            """
    )
    Page<ProductResponse> findCategoryProductResponses(
            @Param("categoryId") Long categoryId,
            @Param("status") ProductStatus status,
            Pageable pageable
    );

    @EntityGraph(attributePaths = {"category", "subCategory"})
    Page<ProductEntity> findAllBySubCategoryIdAndStatus(
            Long subCategoryId,
            ProductStatus status,
            Pageable pageable
    );

    @EntityGraph(attributePaths = {"category", "subCategory"})
    Page<ProductEntity> findAllByBrandIdAndStatus(
            Long brandId,
            ProductStatus status,
            Pageable pageable
    );

    // =========================================================
    // SELLER PRODUCTS
    // =========================================================

    Optional<ProductEntity> findByIdAndSellerId(
            Long id,
            Long sellerId
    );

    Page<ProductEntity> findAllBySellerId(
            Long sellerId,
            Pageable pageable
    );

    Page<ProductEntity> findAllBySellerIdAndStatus(
            Long sellerId,
            ProductStatus status,
            Pageable pageable
    );

    boolean existsByIdAndSellerId(Long id, Long sellerId);

    // =========================================================
    // SELLER DASHBOARD
    // =========================================================

    long countBySellerId(Long sellerId);

    long countBySellerIdAndStatus(
            Long sellerId,
            ProductStatus status
    );

    // =========================================================
    // PRODUCT SEARCH
    // =========================================================

    @EntityGraph(attributePaths = {"category", "subCategory"})
    @Query("""
        SELECT p
        FROM ProductEntity p
        WHERE p.status = :status
          AND (
              LOWER(p.name) LIKE LOWER(CONCAT('%', :keyword, '%'))
              OR LOWER(p.slug) LIKE LOWER(CONCAT('%', :keyword, '%'))
              OR LOWER(p.description) LIKE LOWER(CONCAT('%', :keyword, '%'))
          )
        """)
    List<ProductEntity> searchByKeyword(
            @Param("keyword") String keyword,
            @Param("status") ProductStatus status,
            Pageable pageable
    );

    // =========================================================
    // SELLER-SCOPED PRODUCT SEARCH
    // =========================================================

    @EntityGraph(attributePaths = {"category", "subCategory", "brand"})
    @Query("""
        SELECT p
        FROM ProductEntity p
        WHERE p.seller.id = :sellerId
          AND (
              :keyword IS NULL
              OR TRIM(:keyword) = ''
              OR LOWER(p.name) LIKE LOWER(CONCAT('%', :keyword, '%'))
              OR LOWER(p.slug) LIKE LOWER(CONCAT('%', :keyword, '%'))
              OR LOWER(p.description) LIKE LOWER(CONCAT('%', :keyword, '%'))
          )
        ORDER BY p.createdAt DESC
        """)
    Page<ProductEntity> searchSellerProducts(
            @Param("sellerId") Long sellerId,
            @Param("keyword") String keyword,
            Pageable pageable
    );
}
