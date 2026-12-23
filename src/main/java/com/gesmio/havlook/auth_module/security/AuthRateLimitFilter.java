package com.gesmio.havlook.auth_module.security;

import io.github.bucket4j.Bandwidth;
import io.github.bucket4j.Bucket;
import io.github.bucket4j.ConsumptionProbe;
import io.github.bucket4j.Refill;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
@ConditionalOnProperty(name = "app.ratelimit.enabled", havingValue = "true", matchIfMissing = true)
public class AuthRateLimitFilter extends OncePerRequestFilter {

    private static final String AUTH_PREFIX = "/api/v1/auth/";
    private static final int MAX_TRACKED_KEYS = 100_000;

    private final Map<String, Bucket> buckets = new ConcurrentHashMap<>();

    private enum Policy {
        // OTP / password recovery: brute force risk ekkuva
        SENSITIVE(5, Duration.ofMinutes(10)),
        // login: 10 tries per minute
        LOGIN(10, Duration.ofMinutes(1)),
        // refresh, register, others
        GENERAL(30, Duration.ofMinutes(1));

        final int capacity;
        final Duration window;

        Policy(int capacity, Duration window) {
            this.capacity = capacity;
            this.window = window;
        }
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return !"POST".equalsIgnoreCase(request.getMethod())
                || !request.getRequestURI().startsWith(AUTH_PREFIX);
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain chain) throws ServletException, IOException {

        Policy policy = resolvePolicy(request.getRequestURI());
        String key = policy.name() + ":" + request.getRemoteAddr();

        if (buckets.size() > MAX_TRACKED_KEYS) {
            buckets.clear(); // simple memory guard
        }

        Bucket bucket = buckets.computeIfAbsent(key, k -> newBucket(policy));
        ConsumptionProbe probe = bucket.tryConsumeAndReturnRemaining(1);

        if (probe.isConsumed()) {
            chain.doFilter(request, response);
            return;
        }

        long retryAfterSeconds = Math.max(1, probe.getNanosToWaitForRefill() / 1_000_000_000L);
        response.setStatus(HttpStatus.TOO_MANY_REQUESTS.value());
        response.setHeader("Retry-After", String.valueOf(retryAfterSeconds));
        response.setContentType("application/json");
        response.getWriter().write(
                "{\"data\":null,\"errorCode\":\"RATE_LIMITED\","
                        + "\"message\":\"Too many requests. Please try again later.\","
                        + "\"success\":false,\"timestamp\":\""
                        + LocalDateTime.now() + "\"}"
        );
    }

    private Policy resolvePolicy(String uri) {
        if (uri.contains("/otp") || uri.contains("forgot-password") || uri.contains("reset-password")) {
            return Policy.SENSITIVE;
        }
        if (uri.endsWith("/login") || uri.endsWith("/customer/login") || uri.endsWith("/admin/login")) {
            return Policy.LOGIN;
        }
        return Policy.GENERAL;
    }

    private Bucket newBucket(Policy policy) {
        return Bucket.builder()
                .addLimit(Bandwidth.classic(
                        policy.capacity,
                        Refill.intervally(policy.capacity, policy.window)))
                .build();
    }
}