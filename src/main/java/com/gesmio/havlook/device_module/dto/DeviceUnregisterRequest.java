
package com.gesmio.havlook.device_module.dto;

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
public class DeviceUnregisterRequest {

    @NotBlank(message = "Device token is required")
    @Size(max = 512, message = "Device token cannot exceed 512 characters")
    private String deviceToken;

    @NotBlank(message = "Platform is required")
    @Pattern(
            regexp = "(?i)^(IOS|ANDROID|WEB)$",
            message = "Platform must be IOS, ANDROID or WEB"
    )
    private String platform;

    @NotBlank(message = "App environment is required")
    @Pattern(
            regexp = "(?i)^(DEVELOPMENT|STAGING|PRODUCTION)$",
            message = "Invalid app environment"
    )
    private String appEnvironment;
}
