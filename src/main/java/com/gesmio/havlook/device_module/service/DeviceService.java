
package com.gesmio.havlook.device_module.service;

import com.gesmio.havlook.device_module.dto.DeviceRegistrationRequest;
import com.gesmio.havlook.device_module.dto.DeviceRegistrationResponse;

import java.util.List;

public interface DeviceService {

    // Register or update a device for any supported platform
    DeviceRegistrationResponse registerDevice(
            Long userId,
            DeviceRegistrationRequest request
    );

    // Get all active devices of a user
    List<DeviceRegistrationResponse> getActiveDevices(
            Long userId
    );

    // Unregister a specific device
    void unregisterDevice(
            Long userId,
            String deviceToken,
            String platform,
            String appEnvironment
    );

    // Deactivate all devices of a user
    void deactivateAllDevices(Long userId);
}
