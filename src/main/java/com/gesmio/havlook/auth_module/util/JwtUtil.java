
package com.gesmio.havlook.auth_module.util;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;

@Component
public class JwtUtil {

    private static final String SESSION_ID_CLAIM = "sid";

    private final SecretKey secretKey;
    private final long expirationMillis;

    public JwtUtil(
            @Value("${app.security.jwt.secret}") String secret,
            @Value("${app.security.jwt.expiration-ms:900000}") long expirationMillis
    ) {

        if (secret == null || secret.length() < 32) {
            throw new IllegalArgumentException(
                    "JWT secret must be at least 32 characters long"
            );
        }

        if (expirationMillis <= 0) {
            throw new IllegalArgumentException(
                    "JWT expiration must be greater than zero"
            );
        }

        this.secretKey = Keys.hmacShaKeyFor(
                secret.getBytes(StandardCharsets.UTF_8)
        );

        this.expirationMillis = expirationMillis;
    }

    // =========================================================
    // GENERATE ACCESS TOKEN - LEGACY
    // =========================================================

    public String generateAccessToken(
            Long userId,
            String email,
            String role
    ) {
        return generateAccessToken(userId, email, role, 0);
    }

    // =========================================================
    // GENERATE ACCESS TOKEN - TOKEN VERSION
    // =========================================================

    public String generateAccessToken(
            Long userId,
            String email,
            String role,
            Integer tokenVersion
    ) {
        return generateAccessToken(
                userId,
                email,
                role,
                tokenVersion,
                null
        );
    }

    // =========================================================
    // GENERATE ACCESS TOKEN - SESSION AWARE
    // =========================================================

    public String generateAccessToken(
            Long userId,
            String email,
            String role,
            Integer tokenVersion,
            String sessionId
    ) {

        if (userId == null) {
            throw new IllegalArgumentException(
                    "User ID is required"
            );
        }

        if (role == null || role.isBlank()) {
            throw new IllegalArgumentException(
                    "User role is required"
            );
        }

        if (tokenVersion != null && tokenVersion < 0) {
            throw new IllegalArgumentException(
                    "Token version cannot be negative"
            );
        }

        if (sessionId != null && sessionId.isBlank()) {
            throw new IllegalArgumentException(
                    "Session ID cannot be blank"
            );
        }

        int effectiveTokenVersion =
                tokenVersion != null ? tokenVersion : 0;

        Date now = new Date();

        Date expiry = new Date(
                now.getTime() + expirationMillis
        );

        var builder = Jwts.builder()
                .subject(userId.toString())
                .claim("role", role)
                .claim("tv", effectiveTokenVersion)
                .issuedAt(now)
                .expiration(expiry);

        // Email is optional for phone-only customers.
        if (email != null && !email.isBlank()) {
            builder.claim("email", email);
        }

        // Session ID is included for device-aware sessions.
        if (sessionId != null) {
            builder.claim(SESSION_ID_CLAIM, sessionId);
        }

        return builder
                .signWith(secretKey)
                .compact();
    }

    // =========================================================
    // EXTRACT ALL CLAIMS
    // =========================================================

    public Claims extractAllClaims(String token) {

        if (token == null || token.isBlank()) {
            throw new IllegalArgumentException(
                    "JWT token is required"
            );
        }

        return Jwts.parser()
                .verifyWith(secretKey)
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }

    // =========================================================
    // EXTRACT USER ID
    // =========================================================

    public Long extractUserId(String token) {
        return extractUserId(extractAllClaims(token));
    }

    public Long extractUserId(Claims claims) {

        if (claims == null) {
            return null;
        }

        String subject = claims.getSubject();

        if (subject == null || subject.isBlank()) {
            return null;
        }

        try {
            return Long.valueOf(subject);
        } catch (NumberFormatException ex) {
            return null;
        }
    }

    // =========================================================
    // EXTRACT TOKEN VERSION
    // =========================================================

    public Integer extractTokenVersion(Claims claims) {

        if (claims == null) {
            return null;
        }

        Object tokenVersion = claims.get("tv");

        if (!(tokenVersion instanceof Number number)) {
            return null;
        }

        long value = number.longValue();

        if (value < 0
                || value > Integer.MAX_VALUE
                || number.doubleValue() != (double) value) {
            return null;
        }

        return (int) value;
    }

    // =========================================================
    // EXTRACT SESSION ID
    // =========================================================

    public String extractSessionId(Claims claims) {

        if (claims == null) {
            return null;
        }

        Object sessionId = claims.get(SESSION_ID_CLAIM);

        if (!(sessionId instanceof String value)
                || value.isBlank()) {
            return null;
        }

        return value;
    }

    public String extractSessionId(String token) {
        return extractSessionId(extractAllClaims(token));
    }

    // =========================================================
    // EXTRACT EMAIL
    // =========================================================

    public String extractEmail(String token) {

        return extractAllClaims(token)
                .get("email", String.class);
    }

    // =========================================================
    // EXTRACT ROLE
    // =========================================================

    public String extractRole(String token) {

        return extractAllClaims(token)
                .get("role", String.class);
    }

    // =========================================================
    // EXTRACT EXPIRATION
    // =========================================================

    public Date extractExpiration(String token) {

        return extractAllClaims(token)
                .getExpiration();
    }

    // =========================================================
    // CHECK EXPIRATION
    // =========================================================

    public boolean isTokenExpired(String token) {

        Date expiration = extractExpiration(token);

        return expiration == null
                || !expiration.after(new Date());
    }

    // =========================================================
    // VALIDATE TOKEN BY USER ID
    // =========================================================

    public boolean isTokenValid(
            String token,
            Long userId
    ) {

        try {

            Long tokenUserId = extractUserId(token);

            return tokenUserId != null
                    && userId != null
                    && tokenUserId.equals(userId)
                    && !isTokenExpired(token);

        } catch (Exception ex) {
            return false;
        }
    }
}
