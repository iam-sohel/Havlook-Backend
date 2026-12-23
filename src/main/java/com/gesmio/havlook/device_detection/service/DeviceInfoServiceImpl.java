
package com.gesmio.havlook.device_detection.service;

import com.gesmio.havlook.device_detection.dto.DeviceInfo;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.stereotype.Service;

import java.util.Locale;

@Service
public class DeviceInfoServiceImpl implements DeviceInfoService {

    @Override
    public DeviceInfo detectDevice(HttpServletRequest request) {

        String userAgent = request.getHeader("User-Agent");

        if (userAgent == null) {
            userAgent = "";
        }

        String ua = userAgent.toLowerCase(Locale.ROOT);

        String platform = detectPlatform(ua);
        String operatingSystem = detectOperatingSystem(ua);
        String osVersion = detectOSVersion(ua);
        String browser = detectBrowser(ua);
        String browserVersion = detectBrowserVersion(ua, browser);
        String deviceType = detectDeviceType(ua);

        return DeviceInfo.builder()
                .platform(platform)
                .operatingSystem(operatingSystem)
                .osVersion(osVersion)
                .browser(browser)
                .browserVersion(browserVersion)
                .deviceType(deviceType)
                .deviceModel(null)
                .userAgent(userAgent)
                .build();
    }

    private String detectPlatform(String ua) {

        if (isIOS(ua)) {
            return "IOS";
        }

        if (ua.contains("android")) {
            return "ANDROID";
        }

        return "WEB";
    }

    private String detectOperatingSystem(String ua) {

        if (isIOS(ua)) {
            return "iOS";
        }

        if (ua.contains("android")) {
            return "Android";
        }

        if (ua.contains("windows")) {
            return "Windows";
        }

        if (ua.contains("macintosh") || ua.contains("mac os")) {
            return "macOS";
        }

        if (ua.contains("linux")) {
            return "Linux";
        }

        return "Unknown";
    }

    private boolean isIOS(String ua) {
        return ua.contains("iphone")
                || ua.contains("ipad")
                || ua.contains("ipod");
    }

    private String detectOSVersion(String ua) {

        if (ua.contains("cpu iphone os ") || ua.contains("cpu os ")) {

            String marker = ua.contains("cpu iphone os ")
                    ? "cpu iphone os "
                    : "cpu os ";

            return normalizeVersion(extractAfter(ua, marker));
        }

        if (ua.contains("android ")) {
            return normalizeVersion(extractAfter(ua, "android "));
        }

        if (ua.contains("windows nt ")) {
            return extractAfter(ua, "windows nt ").split("[;) ]")[0];
        }

        if (ua.contains("mac os x ")) {
            return normalizeVersion(extractAfter(ua, "mac os x "));
        }

        return null;
    }

    private String detectBrowser(String ua) {

        // iOS browser identifiers
        if (ua.contains("edgios/")) {
            return "Edge";
        }

        if (ua.contains("opios/")) {
            return "Opera";
        }

        if (ua.contains("fxios/")) {
            return "Firefox";
        }

        if (ua.contains("crios/")) {
            return "Chrome";
        }

        // Other browsers
        if (ua.contains("edg/")) {
            return "Edge";
        }

        if (ua.contains("opr/") || ua.contains("opera")) {
            return "Opera";
        }

        if (ua.contains("samsungbrowser/")) {
            return "Samsung Internet";
        }

        if (ua.contains("firefox/")) {
            return "Firefox";
        }

        if (ua.contains("chrome/")) {
            return "Chrome";
        }

        if (ua.contains("safari/")) {
            return "Safari";
        }

        return "Unknown";
    }

    private String detectBrowserVersion(String ua, String browser) {

        String marker = switch (browser) {
            case "Edge" -> ua.contains("edgios/")
                    ? "edgios/" : "edg/";

            case "Opera" -> ua.contains("opios/")
                    ? "opios/"
                    : ua.contains("opr/") ? "opr/" : "version/";

            case "Firefox" -> ua.contains("fxios/")
                    ? "fxios/" : "firefox/";

            case "Chrome" -> ua.contains("crios/")
                    ? "crios/" : "chrome/";

            case "Samsung Internet" -> "samsungbrowser/";

            case "Safari" -> "version/";

            default -> null;
        };

        if (marker == null || !ua.contains(marker)) {
            return null;
        }

        return extractAfter(ua, marker).split("[; )]")[0];
    }

    private String detectDeviceType(String ua) {

        if (ua.isBlank()) {
            return "UNKNOWN";
        }

        if (ua.contains("ipad") || ua.contains("tablet")) {
            return "TABLET";
        }

        if (ua.contains("iphone") || ua.contains("ipod")) {
            return "MOBILE";
        }

        if (ua.contains("android")) {
            return ua.contains("mobile") ? "MOBILE" : "TABLET";
        }

        if (ua.contains("mobile")) {
            return "MOBILE";
        }

        // Unknown clients should not automatically be trusted as desktop.
        if (ua.contains("windows")
                || ua.contains("macintosh")
                || ua.contains("linux")
                || ua.contains("x11")) {
            return "DESKTOP";
        }

        return "UNKNOWN";
    }

    private String extractAfter(String value, String marker) {

        int index = value.indexOf(marker);

        if (index == -1) {
            return "";
        }

        return value.substring(index + marker.length()).trim();
    }

    private String normalizeVersion(String version) {

        if (version == null || version.isBlank()) {
            return null;
        }

        return version.replace('_', '.').split("[; )]")[0];
    }
}
