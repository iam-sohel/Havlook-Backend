
package com.gesmio.havlook.product_module.product_base.dto;

import com.gesmio.havlook.product_module.productImage.dto.ProductImageResponse;
import com.gesmio.havlook.product_module.productInformation.dto.ProductInformationResponse;
import com.gesmio.havlook.product_module.productSpecification.dto.ProductSpecificationResponse;
import com.gesmio.havlook.product_module.productVariant.dto.ProductVariantResponse;
import lombok.*;

import java.util.List;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ProductDetailsResponse {

    private Long id;

    private String name;

    private String slug;

    private String description;

    private Long categoryId;

    private String categoryName;

    private Long subCategoryId;

    private String subCategoryName;

    private Long brandId;

    private String brandName;

    private ProductInformationResponse information;

    private List<ProductSpecificationResponse> specifications;

    private List<ProductImageResponse> images;

    private List<ProductVariantResponse> variants;
}
