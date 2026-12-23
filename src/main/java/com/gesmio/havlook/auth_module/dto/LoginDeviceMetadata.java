package com.gesmio.havlook.auth_module.dto;

import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** Optional client-reported metadata. It is descriptive and must never be used as authentication proof. */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class LoginDeviceMetadata {

    @Size(max = 150, message = "Device identifier must not exceed 150 characters")
    private String deviceIdentifier;

    @Pattern(
            regexp = "IOS|ANDROID|WEB",
            flags = Pattern.Flag.CASE_INSENSITIVE,
            message = "Platform must be IOS, ANDROID or WEB"
    )
    private String platform;

    @Size(max = 100, message = "Device model must not exceed 100 characters")
    private String deviceModel;

    @Size(max = 50, message = "App version must not exceed 50 characters")
    private String appVersion;
}
