package com.ithelpdesk.config;

import jakarta.servlet.*;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.security.SecurityProperties;
import org.springframework.core.annotation.Order;
import org.springframework.security.web.util.matcher.IpAddressMatcher;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Simple in-memory rate limiter. Per minute, a client may send a number of requests
 * and, as a smaller part of them, a number of sign-in attempts.
 * Runs before Spring Security: that filter answers POST /login itself, so a later filter never sees the attempt.
 */
@Component
@Order(SecurityProperties.DEFAULT_FILTER_ORDER - 10)
public class RateLimitFilter implements Filter {

    private static final long WINDOW_MS = 60_000; // 1 minute
    private static final long CLEANUP_INTERVAL_MS = 300_000; // 5 minutes

    private final int maxRequests;
    private final int maxLoginAttempts;
    private final List<IpAddressMatcher> trustedProxies;

    private final Map<String, RateBucket> requests = new ConcurrentHashMap<>();
    private final Map<String, RateBucket> loginAttempts = new ConcurrentHashMap<>();
    private volatile long lastCleanup = System.currentTimeMillis();

    public RateLimitFilter(@Value("${helpdesk.rate-limit.max-requests:100}") int maxRequests,
                           @Value("${helpdesk.rate-limit.login-attempts:10}") int maxLoginAttempts,
                           @Value("${helpdesk.rate-limit.trusted-proxies:}") List<String> trustedProxies) {
        this.maxRequests = maxRequests;
        this.maxLoginAttempts = maxLoginAttempts;
        this.trustedProxies = trustedProxies.stream().map(String::strip).filter(address -> !address.isEmpty())
                .map(IpAddressMatcher::new).toList();
    }

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {

        // Periodically remove stale buckets to prevent memory leak
        evictStaleBuckets();

        HttpServletRequest httpRequest = (HttpServletRequest) request;
        String clientIp = getClientIp(httpRequest);

        if (isStaticFile(httpRequest) || isAllowed(httpRequest, clientIp)) {
            chain.doFilter(request, response);
        } else {
            HttpServletResponse httpResponse = (HttpServletResponse) response;
            httpResponse.setStatus(429);
            httpResponse.setContentType("text/html;charset=UTF-8");
            httpResponse.getWriter().write(
                    "<html><body><h1>429 - Çok Fazla İstek</h1>" +
                    "<p>Lütfen bir dakika bekleyip tekrar deneyin.</p></body></html>");
        }
    }

    private boolean isAllowed(HttpServletRequest request, String clientIp) {
        if (isLoginAttempt(request)
                && !loginAttempts.computeIfAbsent(clientIp, k -> new RateBucket()).isAllowed(maxLoginAttempts)) {
            return false;
        }
        return requests.computeIfAbsent(clientIp, k -> new RateBucket()).isAllowed(maxRequests);
    }

    private boolean isLoginAttempt(HttpServletRequest request) {
        return "POST".equals(request.getMethod()) && "/login".equals(path(request));
    }

    /** Every page loads its style sheet and script; counting them would block normal use. */
    private boolean isStaticFile(HttpServletRequest request) {
        String path = path(request);
        return "GET".equals(request.getMethod()) && (path.startsWith("/css/") || path.startsWith("/js/"));
    }

    private String path(HttpServletRequest request) {
        return request.getRequestURI().substring(request.getContextPath().length());
    }

    /**
     * Removes rate-limit buckets that have been idle for more than
     * two window periods.  Runs at most once every CLEANUP_INTERVAL_MS
     * to avoid lock contention.
     */
    private void evictStaleBuckets() {
        long now = System.currentTimeMillis();
        if (now - lastCleanup < CLEANUP_INTERVAL_MS) {
            return;
        }
        lastCleanup = now;
        long cutoff = now - (WINDOW_MS * 2);
        requests.values().removeIf(bucket -> bucket.windowStart < cutoff);
        loginAttempts.values().removeIf(bucket -> bucket.windowStart < cutoff);
    }

    /**
     * Anyone can send X-Forwarded-For, so it counts only when the request comes from a trusted proxy.
     * A proxy appends the address it sees: the last entry that is not a trusted proxy is the client.
     */
    private String getClientIp(HttpServletRequest request) {
        String address = request.getRemoteAddr();
        String forwardedFor = request.getHeader("X-Forwarded-For");
        if (forwardedFor == null || !isTrustedProxy(address)) {
            return address;
        }
        String[] entries = forwardedFor.split(",");
        for (int i = entries.length - 1; i >= 0; i--) {
            String entry = entries[i].strip();
            if (!entry.isEmpty() && !isTrustedProxy(entry)) {
                return entry;
            }
        }
        return address;
    }

    private boolean isTrustedProxy(String address) {
        try {
            return trustedProxies.stream().anyMatch(proxy -> proxy.matches(address));
        } catch (IllegalArgumentException notAnAddress) {
            return false;
        }
    }

    private static class RateBucket {
        private final AtomicInteger count = new AtomicInteger(0);
        private volatile long windowStart = System.currentTimeMillis();

        boolean isAllowed(int max) {
            long now = System.currentTimeMillis();
            if (now - windowStart > WINDOW_MS) {
                // Reset window
                synchronized (this) {
                    if (now - windowStart > WINDOW_MS) {
                        count.set(0);
                        windowStart = now;
                    }
                }
            }
            return count.incrementAndGet() <= max;
        }
    }
}
