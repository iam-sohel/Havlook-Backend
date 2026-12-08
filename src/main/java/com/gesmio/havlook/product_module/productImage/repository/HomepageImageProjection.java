package com.gesmio.havlook.product_module.productImage.repository;

public interface HomepageImageProjection {

    Long getProductId();

    String getImageUrl();

    Boolean getIsPrimary();

    Integer getDisplayOrder();
}