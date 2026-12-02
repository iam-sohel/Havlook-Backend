package com.gesmio.havlook.subcategory_module.repository;

import com.gesmio.havlook.subcategory_module.entity.SubCategory;
import com.gesmio.havlook.subcategory_module.entity.SubCategoryStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface SubCategoryRepository extends JpaRepository<SubCategory, Long> {

    boolean existsByCategoryIdAndNameIgnoreCase(Long categoryId, String name);

    boolean existsByCategoryIdAndNameIgnoreCaseAndIdNot(Long categoryId, String name, Long id);

    Optional<SubCategory> findByIdAndStatus(Long id, SubCategoryStatus status);

    @EntityGraph(attributePaths = "category")
    Page<SubCategory> findAllByStatus(SubCategoryStatus status, Pageable pageable);

    @EntityGraph(attributePaths = "category")
    Page<SubCategory> findAllByCategoryIdAndStatus(Long categoryId, SubCategoryStatus status, Pageable pageable);
}