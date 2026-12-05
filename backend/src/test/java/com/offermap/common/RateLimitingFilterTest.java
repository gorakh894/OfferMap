package com.offermap.common;

import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.FilterChain;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.util.ReflectionTestUtils;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

class RateLimitingFilterTest {

    private RateLimitingFilter createFilter() {
        RateLimitingFilter filter = new RateLimitingFilter(new ObjectMapper().findAndRegisterModules());
        ReflectionTestUtils.setField(filter, "enabled", true);
        ReflectionTestUtils.setField(filter, "authLimitPerMinute", 30);
        ReflectionTestUtils.setField(filter, "uploadLimitPerMinute", 20);
        ReflectionTestUtils.setField(filter, "trackLimitPerMinute", 60);
        return filter;
    }

    @Test
    void authLogin_exceedingLimitReturns429WithRetryAfter() throws Exception {
        RateLimitingFilter filter = createFilter();
        FilterChain chain = mock(FilterChain.class);

        for (int i = 0; i < 30; i++) {
            MockHttpServletRequest req = new MockHttpServletRequest("POST", "/api/v1/auth/login");
            req.setRemoteAddr("198.51.100.10");
            MockHttpServletResponse res = new MockHttpServletResponse();
            filter.doFilter(req, res, chain);
            assertThat(res.getStatus()).isEqualTo(200);
        }

        MockHttpServletRequest blockedReq = new MockHttpServletRequest("POST", "/api/v1/auth/login");
        blockedReq.setRemoteAddr("198.51.100.10");
        MockHttpServletResponse blockedRes = new MockHttpServletResponse();
        filter.doFilter(blockedReq, blockedRes, chain);

        assertThat(blockedRes.getStatus()).isEqualTo(429);
        assertThat(blockedRes.getHeader("Retry-After")).isNotBlank();
        assertThat(blockedRes.getContentAsString()).contains("Too many requests");
        verify(chain, times(30)).doFilter(any(), any());
    }

    @Test
    void publicGetRequests_areNotRateLimitedAsAuth() throws Exception {
        RateLimitingFilter filter = createFilter();
        FilterChain chain = mock(FilterChain.class);

        for (int i = 0; i < 40; i++) {
            MockHttpServletRequest req = new MockHttpServletRequest("GET", "/api/v1/offers/nearby");
            req.setRemoteAddr("198.51.100.20");
            MockHttpServletResponse res = new MockHttpServletResponse();
            filter.doFilter(req, res, chain);
            assertThat(res.getStatus()).isEqualTo(200);
        }
        verify(chain, times(40)).doFilter(any(), any());
    }
}
