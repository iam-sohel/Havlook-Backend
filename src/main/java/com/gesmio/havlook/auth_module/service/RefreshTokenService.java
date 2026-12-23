
package com.gesmio.havlook.auth_module.service;

import com.gesmio.havlook.auth_module.entity.RefreshToken;
import com.gesmio.havlook.auth_module.exceptions.TokenException;
import com.gesmio.havlook.auth_module.repository.RefreshTokenRepository;
import com.gesmio.havlook.user_module.entity.User;

import lombok.RequiredArgsConstructor;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.Base64;
import java.util.UUID;


@Slf4j
@Service
@RequiredArgsConstructor
public class RefreshTokenService {
    // existing fields...
    private final TokenReuseGuard tokenReuseGuard;

    private static final int TOKEN_BYTES = 64;
    private static final long REFRESH_TOKEN_EXPIRY_DAYS = 30;

    private final RefreshTokenRepository refreshTokenRepository;

    private final SecureRandom secureRandom = new SecureRandom();

    // =========================================================
    // CREATE REFRESH TOKEN - NEW LOGIN SESSION
    // =========================================================

    /**
     * Creates a new refresh token and a new session.
     * Only the SHA-256 hash is stored in the database.
     */
    @Transactional
    public String createRefreshToken(User user) {

        return createRefreshToken(
                user,
                UUID.randomUUID().toString(),
                null,
                null,
                null
        );
    }

    /**
     * Creates a refresh token with the supplied session metadata.
     */
    @Transactional
    public String createRefreshToken(
            User user,
            String sessionId,
            String deviceIdentifier,
            String platform,
            String deviceModel
    ) {

        validateUser(user);

        if (sessionId == null || sessionId.isBlank()) {
            throw new TokenException("Session ID is required");
        }

        String rawToken = generateSecureToken();
        LocalDateTime now = LocalDateTime.now();

        RefreshToken refreshToken = RefreshToken.builder()
                .user(user)
                .tokenHash(hashToken(rawToken))
                .sessionId(sessionId)
                .deviceIdentifier(normalize(deviceIdentifier))
                .platform(normalize(platform))
                .deviceModel(normalize(deviceModel))
                .expiresAt(now.plusDays(REFRESH_TOKEN_EXPIRY_DAYS))
                .revoked(false)
                .createdAt(now)
                .updatedAt(now)
                .build();

        refreshTokenRepository.save(refreshToken);

        return rawToken;
    }

    // =========================================================
    // VALIDATE REFRESH TOKEN
    // =========================================================

    /**
     * Validates and locks the refresh-token row.
     * Pessimistic locking protects against concurrent token use.
     */
    @Transactional
    public RefreshToken validateRefreshToken(String rawToken) {

        if (rawToken == null || rawToken.isBlank()) {
            throw new TokenException("Refresh token is required");
        }

        String tokenHash = hashToken(rawToken.trim());

        RefreshToken refreshToken = refreshTokenRepository
                .findByTokenHashForUpdate(tokenHash)
                .orElseThrow(() ->
                        new TokenException("Invalid refresh token")
                );

        if (refreshToken.isRevoked()) {
            Long userId = refreshToken.getUser().getId();
            log.warn("Refresh token reuse detected, userId={}", userId);
            tokenReuseGuard.revokeAllOnReuse(userId);
            throw new TokenException("Refresh token has been revoked");
        }

        LocalDateTime expiresAt = refreshToken.getExpiresAt();

        if (expiresAt == null || !expiresAt.isAfter(LocalDateTime.now())) {
            throw new TokenException("Refresh token has expired");
        }

        validateUser(refreshToken.getUser());

        return refreshToken;
    }

    // =========================================================
    // ROTATE REFRESH TOKEN - PRESERVE SESSION
    // =========================================================

    /**
     * Revokes the old token and creates a replacement token
     * while retaining the existing session and device metadata.
     */
    @Transactional
    public String rotateRefreshToken(String rawToken) {

        RefreshToken oldToken = validateRefreshToken(rawToken);

        User user = oldToken.getUser();

        String sessionId = oldToken.getSessionId();

        // Compatibility for tokens created before session support.
        if (sessionId == null || sessionId.isBlank()) {
            sessionId = UUID.randomUUID().toString();
        }

        String deviceIdentifier = oldToken.getDeviceIdentifier();
        String platform = oldToken.getPlatform();
        String deviceModel = oldToken.getDeviceModel();

        revokeToken(oldToken);

        return createRefreshToken(
                user,
                sessionId,
                deviceIdentifier,
                platform,
                deviceModel
        );
    }

    // =========================================================
    // REVOKE ONE TOKEN
    // =========================================================

    @Transactional
    public void revokeToken(RefreshToken refreshToken) {

        if (refreshToken == null || refreshToken.isRevoked()) {
            return;
        }

        LocalDateTime now = LocalDateTime.now();

        refreshToken.setRevoked(true);
        refreshToken.setRevokedAt(now);
        refreshToken.setUpdatedAt(now);

        refreshTokenRepository.save(refreshToken);
    }

    // =========================================================
    // REVOKE ONE USER SESSION
    // =========================================================

    /**
     * Revokes all active refresh tokens belonging to one session.
     */
    @Transactional
    public int revokeSession(Long userId, String sessionId) {

        if (userId == null || sessionId == null
                || sessionId.isBlank()) {
            throw new IllegalArgumentException(
                    "User ID and session ID are required"
            );
        }

        return refreshTokenRepository.revokeSession(
                userId,
                sessionId,
                LocalDateTime.now()
        );
    }

    // =========================================================
    // REVOKE ALL USER TOKENS
    // =========================================================

    /**
     * Revokes all active refresh tokens for a user.
     * Used for logout-all and password-reset flows.
     */
    @Transactional
    public void revokeAllUserTokens(Long userId) {

        if (userId == null) {
            return;
        }

        refreshTokenRepository.revokeAllActiveTokens(
                userId,
                LocalDateTime.now()
        );
    }

    // =========================================================
    // VALIDATE USER
    // =========================================================

    private void validateUser(User user) {

        if (user == null || user.getId() == null) {
            throw new TokenException(
                    "User is required to create or validate a refresh token"
            );
        }

        if (!user.isEnabled()) {
            throw new TokenException("User account is disabled");
        }
    }

    // =========================================================
    // NORMALIZE OPTIONAL METADATA
    // =========================================================

    private String normalize(String value) {

        if (value == null || value.isBlank()) {
            return null;
        }

        return value.trim();
    }

    // =========================================================
    // GENERATE SECURE TOKEN
    // =========================================================

    private String generateSecureToken() {

        byte[] bytes = new byte[TOKEN_BYTES];

        secureRandom.nextBytes(bytes);

        return Base64.getUrlEncoder()
                .withoutPadding()
                .encodeToString(bytes);
    }

    // =========================================================
    // HASH TOKEN
    // =========================================================

    /**
     * SHA-256 hash used for database storage.
     */
    private String hashToken(String token) {

        try {

            MessageDigest digest =
                    MessageDigest.getInstance("SHA-256");

            byte[] hash = digest.digest(
                    token.getBytes(StandardCharsets.UTF_8)
            );

            return Base64.getUrlEncoder()
                    .withoutPadding()
                    .encodeToString(hash);

        } catch (NoSuchAlgorithmException ex) {

            throw new IllegalStateException(
                    "SHA-256 algorithm is not available",
                    ex
            );
        }
    }
}
