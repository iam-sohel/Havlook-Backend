
package com.gesmio.havlook.product_module.product_base.dto;

import lombok.*;

import java.math.BigDecimal;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class HomepageProductCardResponse {

    private Long id;

    private String name;

    private String slug;

    private BigDecimal sellingPrice;

    private BigDecimal mrp;

    private String currency;

    private String imageUrl;
}
