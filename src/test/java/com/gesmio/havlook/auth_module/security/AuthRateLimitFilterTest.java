package com.gesmio.havlook.auth_module.security;

import jakarta.servlet.FilterChain;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("AuthRateLimitFilter Tests")
class AuthRateLimitFilterTest {

    @Test
    @DisplayName("11th login attempt from same IP -> 429 with Retry-After")
    void login_exceedsLimit_shouldReturn429() throws Exception {
        AuthRateLimitFilter filter = new AuthRateLimitFilter();

        MockHttpServletResponse last = null;
        for (int i = 0; i < 11; i++) {
            MockHttpServletRequest req = new MockHttpServletRequest("POST", "/api/v1/auth/login");
            req.setRemoteAddr("10.0.0.1");
            MockHttpServletResponse res = new MockHttpServletResponse();
            FilterChain chain = new MockFilterChain();
            filter.doFilter(req, res, chain);
            last = res;
        }

        assertThat(last.getStatus()).isEqualTo(429);
        assertThat(last.getHeader("Retry-After")).isNotNull();
    }

    @Test
    @DisplayName("Non-auth path is not rate limited")
    void nonAuthPath_shouldNotBeLimited() throws Exception {
        AuthRateLimitFilter filter = new AuthRateLimitFilter();

        for (int i = 0; i < 50; i++) {
            MockHttpServletRequest req = new MockHttpServletRequest("POST", "/api/v1/cart");
            req.setRemoteAddr("10.0.0.2");
            MockHttpServletResponse res = new MockHttpServletResponse();
            filter.doFilter(req, res, new MockFilterChain());
            assertThat(res.getStatus()).isEqualTo(200);
        }
    }
}