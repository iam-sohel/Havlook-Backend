package com.gesmio.havlook.seller_module.product.service;

import com.gesmio.havlook.seller_module.product.dto.SellerProductCreateRequest;
import com.gesmio.havlook.seller_module.product.dto.SellerProductResponse;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.web.multipart.MultipartFile;

public interface SellerProductService {

    SellerProductResponse createProduct(
            Long userId,
            SellerProductCreateRequest request,
            MultipartFile[] images
    );

    Page<SellerProductResponse> getSellerProducts(
            Long userId,
            Pageable pageable
    );

    Page<SellerProductResponse> searchSellerProducts(
            Long userId,
            String keyword,
            Pageable pageable
    );

    SellerProductResponse getSellerProductById(
            Long userId,
            Long productId
    );

    SellerProductResponse updateProduct(
            Long userId,
            Long productId,
            SellerProductCreateRequest request,
            MultipartFile[] images
    );

    SellerProductResponse updateProductStatus(
            Long userId,
            Long productId,
            boolean active
    );

    void deleteProduct(
            Long userId,
            Long productId
    );
}