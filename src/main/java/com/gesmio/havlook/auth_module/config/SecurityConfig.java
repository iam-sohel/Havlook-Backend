package com.gesmio.havlook.auth_module.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.gesmio.havlook.auth_module.util.JwtAuthenticationFilter;
import jakarta.servlet.DispatcherType;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.util.List;

@Configuration
@EnableWebSecurity
@EnableMethodSecurity
@RequiredArgsConstructor
public class SecurityConfig {

    private final JwtAuthenticationFilter jwtAuthenticationFilter;

    @Value("${app.security.cors.allowed-origins}")
    private List<String> allowedCorsOrigins;

    @Bean
    public SecurityFilterChain securityFilterChain(
            HttpSecurity http
    ) throws Exception {

        http

                // =========================================================
                // CORS
                // =========================================================
                .cors(cors ->
                        cors.configurationSource(corsConfigurationSource())
                )

                // =========================================================
                // CSRF
                // =========================================================
                .csrf(csrf -> csrf.disable())

                // =========================================================
                // SESSION MANAGEMENT
                // =========================================================
                .sessionManagement(session ->
                        session.sessionCreationPolicy(
                                SessionCreationPolicy.STATELESS
                        )
                )

                // =========================================================
                // AUTHORIZATION
                // =========================================================
                .authorizeHttpRequests(auth -> auth

                        // =================================================
                        // CORS PREFLIGHT
                        // =================================================
                        .requestMatchers(
                                HttpMethod.OPTIONS,
                                "/**"
                        )
                        .permitAll()

                        // =================================================
                        // SPRING ERROR DISPATCH & HEALTH CHECK
                        // =================================================
                        .dispatcherTypeMatchers(DispatcherType.ERROR)
                        .permitAll()
                        .requestMatchers("/error", "/api/health/**")
                        .permitAll()

                        // =================================================
                        // SWAGGER / OPENAPI (ADMIN ONLY)
                        // =================================================
                        .requestMatchers(
                                "/swagger-ui/**",
                                "/swagger-ui.html",
                                "/v3/api-docs/**",
                                "/swagger-resources/**",
                                "/webjars/**"
                        )
                        .hasRole("ADMIN")

                        // =================================================
                        // PUBLIC AUTHENTICATION APIs
                        // =================================================
                        .requestMatchers(
                                HttpMethod.POST,
                                "/api/v1/auth/login",
                                "/api/v1/auth/customer/login",
                                "/api/v1/auth/admin/login",
                                "/api/v1/auth/register",
                                "/api/v1/auth/register/complete",
                                "/api/v1/auth/register/seller"
                        )
                        .permitAll()

                        // =================================================
                        // EMAIL OTP
                        // =================================================
                        .requestMatchers(
                                HttpMethod.POST,
                                "/api/v1/auth/email/send-otp",
                                "/api/v1/auth/email/verify-otp"
                        )
                        .permitAll()

                        // =================================================
                        // PHONE OTP WIDGET
                        // =================================================
                        .requestMatchers(
                                HttpMethod.POST,
                                "/api/v1/auth/phone/verify-widget"
                        )
                        .permitAll()

                        // =================================================
                        // SELLER SIGNUP OTP
                        // =================================================
                        .requestMatchers(
                                HttpMethod.POST,
                                "/api/v1/auth/verify-seller-email-otp",
                                "/api/v1/auth/verify-seller-phone-otp"
                        )
                        .permitAll()

                        // =================================================
                        // REFRESH TOKEN
                        // =================================================
                        .requestMatchers(
                                HttpMethod.POST,
                                "/api/v1/auth/refresh"
                        )
                        .permitAll()

                        // =================================================
                        // PASSWORD RESET
                        // =================================================
                        .requestMatchers(
                                HttpMethod.POST,
                                "/api/v1/auth/forgot-password",
                                "/api/v1/auth/forgot-password/verify-otp",
                                "/api/v1/auth/reset-password"
                        )
                        .permitAll()

                        // =================================================
                        // PUBLIC PRODUCT / CATALOG APIs
                        // =================================================
                        .requestMatchers(
                                HttpMethod.GET,
                                "/api/v1/products",
                                "/api/v1/homepage",
                                "/api/v1/products/**",
                                "/api/v1/categories/**",
                                "/api/v1/subcategories/**",
                                "/api/v1/brands/**"
                        )
                        .permitAll()
                        // =================================================
                        // RAZORPAY WEBHOOK (must be permitAll - no JWT from Razorpay)
                        // =================================================
                        .requestMatchers(
                                HttpMethod.POST,
                                "/api/v1/payments/webhook/razorpay"
                        )
                        .permitAll()

                        // =================================================
                        // PRODUCT / IMAGE MUTATIONS (Enforce role before @Valid)
                        // =================================================
                        .requestMatchers(
                                HttpMethod.POST,
                                "/api/v1/products",
                                "/api/v1/product-images"
                        )
                        .hasAnyRole("ADMIN", "SELLER")
                        .requestMatchers(
                                HttpMethod.PUT,
                                "/api/v1/products/**",
                                "/api/v1/product-images/**"
                        )
                        .hasAnyRole("ADMIN", "SELLER")
                        .requestMatchers(
                                HttpMethod.PATCH,
                                "/api/v1/products/**"
                        )
                        .hasAnyRole("ADMIN", "SELLER")
                        .requestMatchers(
                                HttpMethod.DELETE,
                                "/api/v1/products/**",
                                "/api/v1/product-images/**"
                        )
                        .hasAnyRole("ADMIN", "SELLER")

                        // =================================================
                        // ADMIN APIs
                        // =================================================
                        .requestMatchers(
                                "/api/v1/admin/**"
                        )
                        .hasRole("ADMIN")

                        // =================================================
                        // EVERYTHING ELSE
                        // =================================================
                        .anyRequest()
                        .authenticated()
                )

                // =========================================================
                // JSON 401 / 403 AUTHENTICATION & ACCESS HANDLERS
                // =========================================================
                .exceptionHandling(ex -> ex
                        .authenticationEntryPoint((request, response, authException) -> {
                            response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
                            response.setContentType(MediaType.APPLICATION_JSON_VALUE);
                            response.getWriter().write("{\"success\":false,\"message\":\"Authentication required\",\"data\":null,\"errorCode\":\"UNAUTHORIZED\"}");
                        })
                        .accessDeniedHandler((request, response, accessDeniedException) -> {
                            response.setStatus(HttpServletResponse.SC_FORBIDDEN);
                            response.setContentType(MediaType.APPLICATION_JSON_VALUE);
                            response.getWriter().write("{\"success\":false,\"message\":\"Access denied\",\"data\":null,\"errorCode\":\"FORBIDDEN\"}");
                        })
                )

                // =========================================================
                // JWT AUTHENTICATION FILTER
                // =========================================================
                .addFilterBefore(
                        jwtAuthenticationFilter,
                        UsernamePasswordAuthenticationFilter.class
                );

        return http.build();
    }

    // =============================================================
    // CORS CONFIGURATION
    // =============================================================

    @Bean
    public CorsConfigurationSource corsConfigurationSource() {

        CorsConfiguration configuration =
                new CorsConfiguration();

        configuration.setAllowedOrigins(allowedCorsOrigins.stream()
                .map(String::trim)
                .filter(origin -> !origin.isEmpty())
                .distinct()
                .toList());

        configuration.setAllowedMethods(List.of(
                "GET",
                "POST",
                "PUT",
                "PATCH",
                "DELETE",
                "OPTIONS"
        ));

        configuration.setAllowedHeaders(List.of(
                "Authorization",
                "Content-Type",
                "Accept",
                "Origin",
                "X-Requested-With"
        ));

        configuration.setExposedHeaders(List.of(
                "Authorization"
        ));

        configuration.setAllowCredentials(true);

        UrlBasedCorsConfigurationSource source =
                new UrlBasedCorsConfigurationSource();

        source.registerCorsConfiguration(
                "/**",
                configuration
        );

        return source;
    }

    // =============================================================
    // PASSWORD ENCODER
    // =============================================================

    @Bean
    public PasswordEncoder passwordEncoder() {

        return new BCryptPasswordEncoder();
    }

    // =============================================================
    // REST TEMPLATE
    // =============================================================

    @Bean
    public RestTemplate restTemplate() {

        return new RestTemplate();
    }

    // =============================================================
    // OBJECT MAPPER
    // =============================================================

    @Bean
    public ObjectMapper objectMapper() {

        return new ObjectMapper();
    }
}
