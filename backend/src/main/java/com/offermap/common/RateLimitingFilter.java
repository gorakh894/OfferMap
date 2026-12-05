package com.offermap.common;

import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

@Component
@RequiredArgsConstructor
public class RateLimitingFilter extends OncePerRequestFilter {

    private static final long WINDOW_MS = 60_000L;
    private static final int MAX_BUCKETS = 10_000;

    private final ObjectMapper objectMapper;
    private final ConcurrentHashMap<String, WindowCounter> buckets = new ConcurrentHashMap<>();

    @Value("${app.rate-limit.enabled:true}")
    private boolean enabled;

    @Value("${app.rate-limit.auth-per-minute:30}")
    private int authLimitPerMinute;

    @Value("${app.rate-limit.upload-per-minute:20}")
    private int uploadLimitPerMinute;

    @Value("${app.rate-limit.track-per-minute:60}")
    private int trackLimitPerMinute;

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {
        if (!enabled) {
            filterChain.doFilter(request, response);
            return;
        }

        String path = request.getRequestURI();
        String method = request.getMethod();
        int limit = resolveLimit(path, method);
        if (limit <= 0) {
            filterChain.doFilter(request, response);
            return;
        }

        if (buckets.size() > MAX_BUCKETS) {
            long cutoff = System.currentTimeMillis() - WINDOW_MS;
            buckets.entrySet().removeIf(e -> e.getValue().windowStart < cutoff);
        }

        String bucketKey = resolveBucketPrefix(path) + ":" + resolveClientIp(request);
        long now = System.currentTimeMillis();
        WindowCounter counter = buckets.compute(bucketKey, (k, existing) -> {
            if (existing == null || now - existing.windowStart >= WINDOW_MS) {
                return new WindowCounter(now);
            }
            return existing;
        });

        int count = counter.count.incrementAndGet();
        if (count > limit) {
            long retryAfterSec = Math.max(1, (WINDOW_MS - (now - counter.windowStart)) / 1000);
            response.setStatus(HttpStatus.TOO_MANY_REQUESTS.value());
            response.setHeader("Retry-After", String.valueOf(retryAfterSec));
            response.setContentType(MediaType.APPLICATION_JSON_VALUE);
            response.getWriter().write(objectMapper.writeValueAsString(
                    ApiResponse.error("Too many requests. Please try again in " + retryAfterSec + " seconds.")
            ));
            return;
        }

        filterChain.doFilter(request, response);
    }

    private int resolveLimit(String path, String method) {
        if ("POST".equalsIgnoreCase(method)) {
            if (path.startsWith("/api/v1/auth/login")
                    || path.startsWith("/api/v1/auth/register")
                    || path.startsWith("/api/v1/auth/forgot-password")
                    || path.startsWith("/api/v1/auth/reset-password")
                    || path.startsWith("/api/v1/auth/refresh")) {
                return authLimitPerMinute;
            }
            if (path.startsWith("/api/v1/uploads/")) {
                return uploadLimitPerMinute;
            }
            if (path.matches("^/api/v1/offers/[^/]+/track$")) {
                return trackLimitPerMinute;
            }
        }
        return 0;
    }

    private String resolveBucketPrefix(String path) {
        if (path.startsWith("/api/v1/auth/")) return "auth";
        if (path.startsWith("/api/v1/uploads/")) return "upload";
        return "track";
    }

    private String resolveClientIp(HttpServletRequest request) {
        String forwarded = request.getHeader("X-Forwarded-For");
        if (forwarded != null && !forwarded.isBlank()) {
            return forwarded.split(",")[0].trim();
        }
        return request.getRemoteAddr() != null ? request.getRemoteAddr() : "unknown";
    }

    private static final class WindowCounter {
        final long windowStart;
        final AtomicInteger count = new AtomicInteger(0);

        WindowCounter(long windowStart) {
            this.windowStart = windowStart;
        }
    }
}
