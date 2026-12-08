
package com.gesmio.havlook.product_module.product_base.repository;

import com.gesmio.havlook.product_module.product_base.entity.ProductEntity;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface HomepageProductRepository
        extends JpaRepository<ProductEntity, Long> {

    // Homepage Mobiles
    @Query("""
        SELECT
            p.id AS id,
            p.name AS name,
            p.slug AS slug
        FROM ProductEntity p
        WHERE p.category.id = 1
          AND p.subCategory.id = 1
        ORDER BY p.id DESC
    """)
    List<HomepageProductProjection> findHomepageMobiles(
            Pageable pageable
    );

    // Homepage Laptops
    @Query("""
        SELECT
            p.id AS id,
            p.name AS name,
            p.slug AS slug
        FROM ProductEntity p
        WHERE p.category.id = 8
          AND p.subCategory.id = 75
          AND (
                LOWER(p.name) LIKE '%laptop%'
                OR LOWER(p.name) LIKE '%notebook%'
                OR LOWER(p.name) LIKE '%chromebook%'
                OR LOWER(p.name) LIKE '%macbook%'
          )
          AND LOWER(p.name) NOT LIKE '%backpack%'
          AND LOWER(p.name) NOT LIKE '%bag%'
          AND LOWER(p.name) NOT LIKE '%cleaning%'
          AND LOWER(p.name) NOT LIKE '%warranty%'
          AND LOWER(p.name) NOT LIKE '%adapter%'
          AND LOWER(p.name) NOT LIKE '%stand%'
          AND LOWER(p.name) NOT LIKE '%table%'
          AND LOWER(p.name) NOT LIKE '%desk%'
        ORDER BY p.id DESC
    """)
    List<HomepageProductProjection> findHomepageLaptops(
            Pageable pageable
    );

    // Homepage Fashion
    @Query("""
        SELECT
            p.id AS id,
            p.name AS name,
            p.slug AS slug
        FROM ProductEntity p
        WHERE p.category.id IN (13, 18, 22)
        ORDER BY p.id DESC
    """)
    List<HomepageProductProjection> findHomepageFashion(
            Pageable pageable
    );
}
