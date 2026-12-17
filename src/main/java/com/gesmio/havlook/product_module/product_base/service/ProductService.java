package com.gesmio.havlook.product_module.product_base.service;

import com.gesmio.havlook.product_module.product_base.dto.ProductCreateRequest;
import com.gesmio.havlook.product_module.product_base.dto.ProductDetailsResponse;
import com.gesmio.havlook.product_module.product_base.dto.ProductResponse;
import com.gesmio.havlook.product_module.product_base.dto.ProductUpdateRequest;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.List;

public interface ProductService {

    ProductResponse createProduct(ProductCreateRequest request);

    ProductResponse getProductById(Long id);

    ProductResponse getProductBySlug(String slug);

    ProductDetailsResponse getProductDetailsById(Long id);

    ProductDetailsResponse getProductDetailsBySlug(String slug);

    Page<ProductDetailsResponse> getAllProducts(Pageable pageable);

    Page<ProductResponse> getAllProductsForAdmin(Pageable pageable);

    Page<ProductResponse> getProductsByCategory(
            Long categoryId,
            Pageable pageable
    );

    Page<ProductResponse> getProductsBySubCategory(
            Long subCategoryId,
            Pageable pageable
    );

    Page<ProductResponse> getProductsByBrand(
            Long brandId,
            Pageable pageable
    );

    List<ProductDetailsResponse> searchProducts(String keyword);

    ProductResponse updateProduct(
            Long id,
            ProductUpdateRequest request
    );

    void deactivateProduct(Long id);

    ProductResponse restoreProduct(Long id);


}