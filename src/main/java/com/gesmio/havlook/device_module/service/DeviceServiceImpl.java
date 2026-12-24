
package com.gesmio.havlook.device_module.service;

import com.gesmio.havlook.device_module.dto.DeviceRegistrationRequest;
import com.gesmio.havlook.device_module.dto.DeviceRegistrationResponse;
import com.gesmio.havlook.device_module.entity.DeviceRegistration;
import com.gesmio.havlook.device_module.repository.DeviceRegistrationRepository;
import com.gesmio.havlook.user_module.entity.User;
import com.gesmio.havlook.user_module.repository.UserRepository;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;

@Service
@Transactional
public class DeviceServiceImpl implements DeviceService {

    private final DeviceRegistrationRepository deviceRepository;
    private final UserRepository userRepository;

    public DeviceServiceImpl(
            DeviceRegistrationRepository deviceRepository,
            UserRepository userRepository
    ) {
        this.deviceRepository = deviceRepository;
        this.userRepository = userRepository;
    }

    @Override
    public DeviceRegistrationResponse registerDevice(
            Long userId,
            DeviceRegistrationRequest request
    ) {

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "User not found"
                ));

        String token = request.getDeviceToken().trim();

        String platform = request.getPlatform()
                .trim()
                .toUpperCase(Locale.ROOT);

        String environment = request.getAppEnvironment()
                .trim()
                .toUpperCase(Locale.ROOT);

        DeviceRegistration device = deviceRepository
                .findByTokenAndEnvironmentForUpdate(
                        token,
                        environment
                )
                .orElse(null);

        if (device != null
                && !device.getPlatform().equals(platform)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Device token is already registered for a different platform"
            );
        }

        if (device != null
                && !device.getUser().getId().equals(userId)) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Device token is already registered to another user"
            );
        }

        if (device == null) {
            device = new DeviceRegistration();
        }

        device.setUser(user);
        device.setDeviceToken(token);
        device.setPlatform(platform);
        device.setAppEnvironment(environment);
        String appVersion = request.getAppVersion();
        device.setAppVersion(
                appVersion != null && !appVersion.trim().isEmpty()
                        ? appVersion.trim()
                        : null
        );
        device.setActive(true);
        device.setLastSeenAt(LocalDateTime.now());

        DeviceRegistration savedDevice =
                deviceRepository.saveAndFlush(device);

        return mapToResponse(
                savedDevice,
                "Device registered successfully"
        );
    }

    @Override
    @Transactional(readOnly = true)
    public List<DeviceRegistrationResponse> getActiveDevices(
            Long userId
    ) {

        return deviceRepository
                .findByUserIdAndActiveTrue(userId)
                .stream()
                .map(device -> mapToResponse(
                        device,
                        "Active device"
                ))
                .toList();
    }

    @Override
    public void unregisterDevice(
            Long userId,
            String deviceToken,
            String platform,
            String appEnvironment
    ) {

        String token = deviceToken.trim();

        String normalizedPlatform = platform
                .trim()
                .toUpperCase(Locale.ROOT);

        String environment = appEnvironment
                .trim()
                .toUpperCase(Locale.ROOT);

        DeviceRegistration device = deviceRepository
                .findByTokenAndEnvironmentForUpdate(
                        token,
                        environment
                )
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Device registration not found"
                ));

        if (!device.getPlatform().equals(normalizedPlatform)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Device platform does not match the registered platform"
            );
        }

        if (!device.getUser().getId().equals(userId)) {

            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Device does not belong to this user"
            );
        }

        device.setActive(false);
        device.setLastSeenAt(LocalDateTime.now());

        deviceRepository.save(device);
    }

    @Override
    public void deactivateAllDevices(Long userId) {

        List<DeviceRegistration> devices =
                deviceRepository.findByUserIdAndActiveTrue(userId);

        LocalDateTime now = LocalDateTime.now();

        for (DeviceRegistration device : devices) {
            device.setActive(false);
            device.setLastSeenAt(now);
        }

        deviceRepository.saveAll(devices);
    }

    private DeviceRegistrationResponse mapToResponse(
            DeviceRegistration device,
            String message
    ) {

        return DeviceRegistrationResponse.builder()
                .id(device.getId())
                .platform(device.getPlatform())
                .appEnvironment(device.getAppEnvironment())
                .appVersion(device.getAppVersion())
                .active(device.getActive())
                .lastSeenAt(device.getLastSeenAt())
                .createdAt(device.getCreatedAt())
                .updatedAt(device.getUpdatedAt())
                .message(message)
                .build();
    }
}
