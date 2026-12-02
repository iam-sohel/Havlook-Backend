package com.gesmio.havlook.product_module.productVariant.mapper;

import com.gesmio.havlook.product_module.productVariant.dto.ProductVariantCreateRequest;
import com.gesmio.havlook.product_module.productVariant.dto.ProductVariantResponse;
import com.gesmio.havlook.product_module.productVariant.dto.ProductVariantUpdateRequest;
import com.gesmio.havlook.product_module.productVariant.entity.ProductVariantEntity;
import org.springframework.stereotype.Component;

@Component
public class ProductVariantMapper {

    public ProductVariantEntity toEntity(
            ProductVariantCreateRequest request) {

        return ProductVariantEntity.builder()
                .sku(request.getSku().trim())
                .build();
    }

    public ProductVariantResponse toResponse(
            ProductVariantEntity variant) {

        return ProductVariantResponse.builder()
                .id(variant.getId())
                .productId(variant.getProductEntity() != null ? variant.getProductEntity().getId() : null)
                .sku(variant.getSku())
                .status(variant.getStatus())
                .build();
    }

    public void updateEntity(
            ProductVariantUpdateRequest request,
            ProductVariantEntity variant) {

        variant.setSku(request.getSku().trim());
        variant.setStatus(request.getStatus());
    }
}