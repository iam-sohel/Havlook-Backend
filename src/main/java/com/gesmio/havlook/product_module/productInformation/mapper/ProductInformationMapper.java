package com.gesmio.havlook.product_module.productInformation.mapper;

import com.gesmio.havlook.product_module.productInformation.dto.ProductInformationCreateRequest;
import com.gesmio.havlook.product_module.productInformation.dto.ProductInformationResponse;
import com.gesmio.havlook.product_module.productInformation.dto.ProductInformationUpdateRequest;
import com.gesmio.havlook.product_module.productInformation.entity.ProductInformationEntity;
import org.springframework.stereotype.Component;

@Component
public class ProductInformationMapper {

    public ProductInformationEntity toEntity(
            ProductInformationCreateRequest request) {

        return ProductInformationEntity.builder()
                .shortDescription(
                        trimToNull(request.getShortDescription())
                )
                .longDescription(
                        trimToNull(request.getLongDescription())
                )
                .warranty(
                        trimToNull(request.getWarranty())
                )
                .manufacturer(
                        trimToNull(request.getManufacturer())
                )
                .build();
    }

    public ProductInformationResponse toResponse(
            ProductInformationEntity information) {

        return ProductInformationResponse.builder()
                .id(information.getId())
                .productId(information.getProductEntity() != null ? information.getProductEntity().getId() : null)
                .shortDescription(information.getShortDescription())
                .longDescription(information.getLongDescription())
                .warranty(information.getWarranty())
                .manufacturer(information.getManufacturer())
                .build();
    }

    public void updateEntity(
            ProductInformationUpdateRequest request,
            ProductInformationEntity information) {

        information.setShortDescription(
                trimToNull(request.getShortDescription())
        );

        information.setLongDescription(
                trimToNull(request.getLongDescription())
        );

        information.setWarranty(
                trimToNull(request.getWarranty())
        );

        information.setManufacturer(
                trimToNull(request.getManufacturer())
        );
    }

    private String trimToNull(String value) {

        if (value == null) {
            return null;
        }

        String trimmed = value.trim();

        return trimmed.isEmpty() ? null : trimmed;
    }
}