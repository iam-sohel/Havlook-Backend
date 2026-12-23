package com.gesmio.havlook.device_detection.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DeviceInfo {

    private String platform;

    private String operatingSystem;

    private String osVersion;

    private String browser;

    private String browserVersion;

    private String deviceType;

    private String deviceModel;

    private String userAgent;

    // Client-generated installation identifier.
    private String deviceIdentifier;

    // Native application version.
    private String appVersion;
}