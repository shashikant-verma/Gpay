package com.flowpay.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

@Component
public class RateLimitingFilter extends OncePerRequestFilter {

    private static final long WINDOW_MILLIS = 60_000L;

    private record WindowCounter(long windowStartMs, AtomicInteger count) {
    }

    private final ObjectMapper objectMapper;
    private final boolean enabled;
    private final int authPerMinute;
    private final int transferPerMinute;
    private final ConcurrentHashMap<String, WindowCounter> counters = new ConcurrentHashMap<>();

    public RateLimitingFilter(
            ObjectMapper objectMapper,
            @Value("${app.security.rate-limit.enabled:true}") boolean enabled,
            @Value("${app.security.rate-limit.auth-per-minute:20}") int authPerMinute,
            @Value("${app.security.rate-limit.transfer-per-minute:30}") int transferPerMinute
    ) {
        this.objectMapper = objectMapper;
        this.enabled = enabled;
        this.authPerMinute = authPerMinute;
        this.transferPerMinute = transferPerMinute;
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain
    ) throws ServletException, IOException {
        if (!enabled) {
            filterChain.doFilter(request, response);
            return;
        }

        String path = request.getRequestURI();
        int limit = resolveLimit(path, request.getMethod());
        if (limit <= 0) {
            filterChain.doFilter(request, response);
            return;
        }

        String bucketKey = resolveBucketKey(path, request);
        if (!tryAcquire(bucketKey, limit)) {
            response.setStatus(HttpStatus.TOO_MANY_REQUESTS.value());
            response.setContentType(MediaType.APPLICATION_JSON_VALUE);

            Map<String, Object> body = new LinkedHashMap<>();
            body.put("success", false);
            body.put("error", "TOO_MANY_REQUESTS");
            body.put("message", "Too many requests. Please try again later.");
            body.put("timestamp", Instant.now().toString());
            objectMapper.writeValue(response.getOutputStream(), body);
            return;
        }

        filterChain.doFilter(request, response);
    }

    private int resolveLimit(String path, String method) {
        if ("POST".equalsIgnoreCase(method) && path.startsWith("/api/v1/auth/")) {
            return authPerMinute;
        }
        if ("POST".equalsIgnoreCase(method) && "/api/v1/transactions/transfer".equals(path)) {
            return transferPerMinute;
        }
        return -1;
    }

    private String resolveBucketKey(String path, HttpServletRequest request) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.getPrincipal() instanceof FlowPayUserPrincipal principal) {
            return "user:" + principal.userId() + ":" + path;
        }
        return "ip:" + request.getRemoteAddr() + ":" + path;
    }

    private boolean tryAcquire(String key, int limit) {
        long now = System.currentTimeMillis();
        WindowCounter counter = counters.compute(key, (k, existing) -> {
            if (existing == null || now - existing.windowStartMs() >= WINDOW_MILLIS) {
                return new WindowCounter(now, new AtomicInteger(1));
            }
            existing.count().incrementAndGet();
            return existing;
        });
        return counter.count().get() <= limit;
    }

    public void resetCounters() {
        counters.clear();
    }
}
