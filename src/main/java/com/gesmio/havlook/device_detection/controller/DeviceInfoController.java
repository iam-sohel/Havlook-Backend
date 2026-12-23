
package com.gesmio.havlook.device_detection.controller;

import com.gesmio.havlook.device_detection.dto.DeviceInfo;
import com.gesmio.havlook.device_detection.service.DeviceInfoService;

import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/device-info")
@RequiredArgsConstructor
public class DeviceInfoController {

    private final DeviceInfoService deviceInfoService;

    /**
     * Detects client information from the incoming User-Agent header.
     */
    @GetMapping("/detect")
    public ResponseEntity<DeviceInfo> detectDevice(
            HttpServletRequest request) {

        DeviceInfo deviceInfo = deviceInfoService.detectDevice(request);

        return ResponseEntity.ok(deviceInfo);
    }
}
