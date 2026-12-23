
package com.gesmio.havlook.device_detection.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DeviceInfoRequest {

    // Client-generated identifier. Not a trusted hardware identity.
    @NotBlank(message = "Device identifier is required")
    @Size(max = 150, message = "Device identifier must not exceed 150 characters")
    private String deviceIdentifier;

    // Installed application version.
    @Size(max = 50, message = "App version must not exceed 50 characters")
    private String appVersion;

    // Client-reported platform.
    @NotBlank(message = "Platform is required")
    @Pattern(
            regexp = "IOS|ANDROID|WEB",
            flags = Pattern.Flag.CASE_INSENSITIVE,
            message = "Platform must be IOS, ANDROID or WEB"
    )
    private String platform;

    // Client-reported device model.
    @Size(max = 100, message = "Device model must not exceed 100 characters")
    private String deviceModel;
}
