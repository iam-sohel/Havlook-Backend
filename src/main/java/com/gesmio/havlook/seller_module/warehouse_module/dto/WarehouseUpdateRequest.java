package com.gesmio.havlook.seller_module.warehouse_module.dto;

import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.*;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class WarehouseUpdateRequest {

    @Size(max = 150, message = "Warehouse name must not exceed 150 characters")
    @Pattern(regexp = ".*\\S.*", message = "Warehouse name cannot be blank")
    private String warehouseName;

    @Size(max = 150, message = "Contact person must not exceed 150 characters")
    @Pattern(regexp = ".*\\S.*", message = "Contact person cannot be blank")
    private String contactPerson;

    @Pattern(
            regexp = "^[6-9][0-9]{9}$",
            message = "Invalid Indian phone number"
    )
    private String phoneNumber;

    @Size(max = 255, message = "Street address must not exceed 255 characters")
    @Pattern(regexp = ".*\\S.*", message = "Street address cannot be blank")
    private String streetAddress;

    @Size(max = 255, message = "Landmark must not exceed 255 characters")
    private String landmark;

    @Size(max = 100, message = "City must not exceed 100 characters")
    @Pattern(regexp = ".*\\S.*", message = "City cannot be blank")
    private String city;

    @Size(max = 100, message = "State must not exceed 100 characters")
    @Pattern(regexp = ".*\\S.*", message = "State cannot be blank")
    private String state;

    @Pattern(
            regexp = "^[0-9]{6}$",
            message = "Invalid Indian postal code"
    )
    private String postalCode;

    @Size(max = 100, message = "Country must not exceed 100 characters")
    @Pattern(regexp = ".*\\S.*", message = "Country cannot be blank")
    private String country;
}