
package com.gesmio.havlook.device_module.controller;

import com.gesmio.havlook.auth_module.security.CustomUserDetails;
import com.gesmio.havlook.device_module.dto.DeviceRegistrationRequest;
import com.gesmio.havlook.device_module.dto.DeviceRegistrationResponse;
import com.gesmio.havlook.device_module.dto.DeviceUnregisterRequest;
import com.gesmio.havlook.device_module.service.DeviceService;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/devices")
public class DeviceController {

    private final DeviceService deviceService;

    public DeviceController(DeviceService deviceService) {
        this.deviceService = deviceService;
    }

    // Register or update device
    @PostMapping("/register")
    public ResponseEntity<DeviceRegistrationResponse> registerDevice(
            Authentication authentication,
            @Valid @RequestBody DeviceRegistrationRequest request
    ) {

        Long userId = getAuthenticatedUserId(authentication);

        DeviceRegistrationResponse response =
                deviceService.registerDevice(userId, request);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(response);
    }

    // Get active devices
    @GetMapping
    public ResponseEntity<List<DeviceRegistrationResponse>> getActiveDevices(
            Authentication authentication
    ) {

        Long userId = getAuthenticatedUserId(authentication);

        return ResponseEntity.ok(
                deviceService.getActiveDevices(userId)
        );
    }

    // Unregister specific device
    @DeleteMapping("/unregister")
    public ResponseEntity<Void> unregisterDevice(
            Authentication authentication,
            @Valid @RequestBody DeviceUnregisterRequest request
    ) {

        Long userId = getAuthenticatedUserId(authentication);

        deviceService.unregisterDevice(
                userId,
                request.getDeviceToken(),
                request.getPlatform(),
                request.getAppEnvironment()
        );

        return ResponseEntity.noContent().build();
    }

    // Deactivate all devices
    @DeleteMapping("/unregister-all")
    public ResponseEntity<Void> deactivateAllDevices(
            Authentication authentication
    ) {

        Long userId = getAuthenticatedUserId(authentication);

        deviceService.deactivateAllDevices(userId);

        return ResponseEntity.noContent().build();
    }

    // Extract authenticated user ID from JWT principal
    private Long getAuthenticatedUserId(
            Authentication authentication
    ) {

        if (authentication == null
                || !(authentication.getPrincipal()
                instanceof CustomUserDetails userDetails)) {

            throw new IllegalStateException(
                    "Authenticated user details not found"
            );
        }

        return userDetails.getUserId();
    }
}
