
package com.gesmio.havlook.auth_module.dto;

import com.gesmio.havlook.device_detection.dto.DeviceInfo;
import lombok.*;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class LoginResponse {

    private String accessToken;
    private String refreshToken;
    private String tokenType;

    // Current authenticated session
    private String sessionId;

    private Long userId;
    private String firstName;
    private String lastName;
    private String email;
    private String phone;
    private String role;

    private String message;

    // Detected client device information
    private DeviceInfo deviceInfo;
}
