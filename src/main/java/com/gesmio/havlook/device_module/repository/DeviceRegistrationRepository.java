
package com.gesmio.havlook.device_module.repository;

import com.gesmio.havlook.device_module.entity.DeviceRegistration;

import jakarta.persistence.LockModeType;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface DeviceRegistrationRepository
        extends JpaRepository<DeviceRegistration, Long> {

    // Find all devices registered by a user
    List<DeviceRegistration> findByUserId(Long userId);

    // Find active devices registered by a user
    List<DeviceRegistration> findByUserIdAndActiveTrue(Long userId);

    // Find active devices by user and platform
    List<DeviceRegistration> findByUserIdAndPlatformAndActiveTrue(
            Long userId,
            String platform
    );

    // Find devices by user and platform
    List<DeviceRegistration> findByUserIdAndPlatform(
            Long userId,
            String platform
    );

    // Find device using token, platform and environment
    Optional<DeviceRegistration> findByDeviceTokenAndPlatformAndAppEnvironment(
            String deviceToken,
            String platform,
            String appEnvironment
    );

    // Find active device using token, platform and environment
    Optional<DeviceRegistration> findByDeviceTokenAndPlatformAndAppEnvironmentAndActiveTrue(
            String deviceToken,
            String platform,
            String appEnvironment
    );

    // Lock existing device record during update
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            SELECT d
            FROM DeviceRegistration d
            WHERE d.deviceToken = :deviceToken
              AND d.platform = :platform
              AND d.appEnvironment = :appEnvironment
            """)
    Optional<DeviceRegistration> findByTokenPlatformAndEnvironmentForUpdate(
            @Param("deviceToken") String deviceToken,
            @Param("platform") String platform,
            @Param("appEnvironment") String appEnvironment
    );

    // Check whether device registration already exists
    boolean existsByDeviceTokenAndPlatformAndAppEnvironment(
            String deviceToken,
            String platform,
            String appEnvironment
    );
}
