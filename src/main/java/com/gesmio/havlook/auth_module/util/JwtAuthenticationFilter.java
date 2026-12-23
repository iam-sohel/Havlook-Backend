
package com.gesmio.havlook.auth_module.util;

import com.gesmio.havlook.auth_module.entity.RefreshToken;
import com.gesmio.havlook.auth_module.repository.RefreshTokenRepository;
import com.gesmio.havlook.auth_module.security.CustomUserDetails;
import com.gesmio.havlook.user_module.entity.User;
import com.gesmio.havlook.user_module.repository.UserRepository;

import io.jsonwebtoken.Claims;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.Date;

@Slf4j
@Component
@RequiredArgsConstructor
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    public static final String SESSION_ID_ATTRIBUTE = "SESSION_ID";

    private final JwtUtil jwtUtil;
    private final UserRepository userRepository;
    private final RefreshTokenRepository refreshTokenRepository;

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain)
            throws ServletException, IOException {

        String authorizationHeader =
                request.getHeader("Authorization");

        // NO AUTHORIZATION HEADER

        if (authorizationHeader == null
                || !authorizationHeader.startsWith("Bearer ")) {

            filterChain.doFilter(request, response);
            return;
        }

        // EXTRACT BEARER TOKEN

        String token =
                authorizationHeader.substring(7).trim();

        if (token.isBlank()) {
            filterChain.doFilter(request, response);
            return;
        }

        try {

            // EXTRACT JWT CLAIMS

            Claims claims = jwtUtil.extractAllClaims(token);

            if (claims == null) {
                filterChain.doFilter(request, response);
                return;
            }

            Long userId = jwtUtil.extractUserId(claims);

            String sessionId = jwtUtil.extractSessionId(claims);

            Date expiration = claims.getExpiration();

            boolean notExpired =
                    expiration != null
                            && expiration.after(new Date());

            // VALIDATE USER AND TOKEN

            if (userId != null
                    && sessionId != null
                    && !sessionId.isBlank()
                    && notExpired
                    && SecurityContextHolder
                    .getContext()
                    .getAuthentication() == null) {

                User user = userRepository.findById(userId)
                        .orElse(null);

                // TOKEN VERSION VALIDATION

                Integer tokenVersion =
                        jwtUtil.extractTokenVersion(claims);

                boolean versionMatches =
                        user != null
                                && tokenVersion != null
                                && tokenVersion.equals(
                                user.getEffectiveTokenVersion()
                        );

                // USER STATUS VALIDATION

                if (user != null
                        && user.isEnabled()
                        && versionMatches) {

                    // SESSION VALIDATION

                    RefreshToken activeSession =
                            refreshTokenRepository
                                    .findFirstByUserIdAndSessionIdAndRevokedFalse(
                                            userId,
                                            sessionId
                                    )
                                    .orElse(null);

                    boolean sessionActive =
                            activeSession != null
                                    && activeSession.getExpiresAt() != null
                                    && activeSession.getExpiresAt()
                                    .isAfter(
                                            java.time.LocalDateTime.now()
                                    );

                    if (sessionActive) {

                        // CREATE USER DETAILS

                        CustomUserDetails userDetails =
                                new CustomUserDetails(user);

                        // CREATE AUTHENTICATION

                        UsernamePasswordAuthenticationToken authentication =
                                new UsernamePasswordAuthenticationToken(
                                        userDetails,
                                        null,
                                        userDetails.getAuthorities()
                                );

                        authentication.setDetails(
                                new WebAuthenticationDetailsSource()
                                        .buildDetails(request)
                        );

                        // MAKE SESSION ID AVAILABLE TO CONTROLLER

                        request.setAttribute(
                                SESSION_ID_ATTRIBUTE,
                                sessionId
                        );

                        // SET SECURITY CONTEXT

                        SecurityContextHolder
                                .getContext()
                                .setAuthentication(authentication);
                    }
                }
            }

        } catch (Exception ex) {

            // Never log JWT or sensitive authentication data.

            SecurityContextHolder.clearContext();

            log.debug(
                    "JWT authentication failed: {}",
                    ex.getClass().getSimpleName()
            );
        }

        filterChain.doFilter(request, response);
    }
}
