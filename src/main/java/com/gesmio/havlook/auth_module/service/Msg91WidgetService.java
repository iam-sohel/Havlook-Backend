package com.gesmio.havlook.auth_module.service;

import java.net.http.HttpClient;
import java.time.Duration;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.MediaType;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

@Service
public class Msg91WidgetService {

    private static final Logger log =
            LoggerFactory.getLogger(Msg91WidgetService.class);

    private static final String VERIFY_ACCESS_TOKEN_URL =
            "https://control.msg91.com/api/v5/widget/verifyAccessToken";

    private final RestClient restClient;
    private final String authKey;

    public Msg91WidgetService(
            @Value("${msg91.auth-key:}") String authKey) {

        this.authKey = authKey;

        HttpClient httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(3))
                .build();

        JdkClientHttpRequestFactory requestFactory =
                new JdkClientHttpRequestFactory(httpClient);

        requestFactory.setReadTimeout(Duration.ofSeconds(5));

        this.restClient = RestClient.builder()
                .requestFactory(requestFactory)
                .build();
    }

    /**
     * Verifies the access token returned by the MSG91 Widget.
     *
     * @param accessToken token received from MSG91 Widget
     * @return true only when MSG91 explicitly confirms success
     */
    public boolean verifyAccessToken(String accessToken) {

        Map<String, Object> response = callVerifyAccessToken(accessToken);

        // Check provider's explicit success status
        return isSuccessResponse(response);
    }

    /**
     * Verifies the MSG91 Widget access token AND confirms that the verified
     * mobile number returned by MSG91 matches {@code expectedPhone}.
     */
    public boolean verifyAccessTokenForPhone(
            String accessToken,
            String expectedPhone) {

        if (expectedPhone == null || expectedPhone.isBlank()) {
            throw new IllegalArgumentException("Expected phone number is required");
        }

        Map<String, Object> response = callVerifyAccessToken(accessToken);
        if (!isSuccessResponse(response)) {
            return false;
        }

        String verifiedPhone = extractVerifiedPhone(response);
        if (verifiedPhone == null || verifiedPhone.isBlank()) {
            log.warn("MSG91 widget response did not contain verified phone identifier");
            return false;
        }

        String expectedDigits = normalizeLast10Digits(expectedPhone);
        String actualDigits = normalizeLast10Digits(verifiedPhone);

        boolean matches = expectedDigits.length() >= 10
                && expectedDigits.equals(actualDigits);
        if (!matches) {
            log.warn("MSG91 verified phone did not match expected registration phone");
        }
        return matches;
    }

    private Map<String, Object> callVerifyAccessToken(String accessToken) {
        if (accessToken == null || accessToken.isBlank()) {
            throw new IllegalArgumentException("MSG91 access token is required");
        }

        if (authKey == null || authKey.isBlank()) {
            log.error("MSG91 verification is not configured");
            throw new IllegalStateException("MSG91 verification is not configured");
        }

        Map<String, Object> requestBody = Map.of(
                "authkey", authKey,
                "access-token", accessToken.trim()
        );

        try {
            return restClient.post()
                    .uri(VERIFY_ACCESS_TOKEN_URL)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(requestBody)
                    .retrieve()
                    .body(new ParameterizedTypeReference<Map<String, Object>>() {});
        } catch (RestClientException ex) {
            log.warn("MSG91 widget verification request failed; errorType={}",
                    ex.getClass().getSimpleName());
            throw new IllegalStateException("MSG91 verification service is unavailable");
        }
    }

    private boolean isSuccessResponse(Map<String, Object> response) {
        if (response == null || response.isEmpty()) {
            log.warn("MSG91 widget verification returned an empty response");
            return false;
        }
        Object type = response.get("type");
        boolean verified = type instanceof String && "success".equalsIgnoreCase((String) type);
        if (!verified) {
            log.info("MSG91 widget token verification was rejected");
        }
        return verified;
    }

    @SuppressWarnings("unchecked")
    private String extractVerifiedPhone(Map<String, Object> response) {
        if (response == null) {
            return null;
        }
        Object data = response.get("data");
        if (data instanceof Map<?, ?> dataMap) {
            for (String key : new String[]{"mobile", "phone", "identifier"}) {
                Object val = dataMap.get(key);
                if (val != null && !val.toString().isBlank()) {
                    return val.toString();
                }
            }
        }
        for (String key : new String[]{"mobile", "phone", "identifier", "message"}) {
            Object val = response.get(key);
            if (val != null) {
                String digits = val.toString().replaceAll("\\D", "");
                if (digits.length() >= 10) {
                    return digits;
                }
            }
        }
        return null;
    }

    private String normalizeLast10Digits(String raw) {
        String digits = raw.replaceAll("\\D", "");
        if (digits.length() > 10) {
            return digits.substring(digits.length() - 10);
        }
        return digits;
    }
}
