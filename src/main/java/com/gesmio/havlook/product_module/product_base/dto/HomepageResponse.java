
package com.gesmio.havlook.product_module.product_base.dto;

import lombok.*;

import java.util.List;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class HomepageResponse {

    private HomepageProductCardResponse hero;

    private List<HomepageProductCardResponse> mobiles;

    private List<HomepageProductCardResponse> laptops;

    private List<HomepageProductCardResponse> fashion;
}
