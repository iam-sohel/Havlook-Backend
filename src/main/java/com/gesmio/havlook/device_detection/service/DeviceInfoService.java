
package com.gesmio.havlook.device_detection.service;

import com.gesmio.havlook.device_detection.dto.DeviceInfo;
import jakarta.servlet.http.HttpServletRequest;

public interface DeviceInfoService {

    /**
     * Detects device and platform information
     * from the incoming HTTP request.
     *
     * @param request incoming HTTP request
     * @return detected device information
     */
    DeviceInfo detectDevice(HttpServletRequest request);
}
