package com.gesmio.havlook.product_module.productPrice.repository;

import java.math.BigDecimal;

public interface HomepagePriceProjection {

    Long getVariantId();

    BigDecimal getSellingPrice();

    BigDecimal getMrp();

    String getCurrency();
}