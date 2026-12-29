package com.ithelpdesk.config;

import jakarta.servlet.*;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Simple in-memory rate limiter filter.
 * Limits each IP to a maximum number of requests per time window.
 */
@Component
public class RateLimitFilter implements Filter {

    private static final long WINDOW_MS = 60_000; // 1 minute

    private final int maxRequestsPerWindow;
    private final Map<String, RateBucket> buckets = new ConcurrentHashMap<>();
    private volatile long lastCleanup = System.currentTimeMillis();
    private static final long CLEANUP_INTERVAL_MS = 300_000; // 5 minutes

    public RateLimitFilter(@Value("${helpdesk.rate-limit.max-requests:100}") int maxRequestsPerWindow) {
        this.maxRequestsPerWindow = maxRequestsPerWindow;
    }

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {

        // Periodically remove stale buckets to prevent memory leak
        evictStaleBuckets();

        HttpServletRequest httpRequest = (HttpServletRequest) request;
        String clientIp = getClientIp(httpRequest);

        RateBucket bucket = buckets.computeIfAbsent(clientIp, k -> new RateBucket());

        if (bucket.isAllowed(maxRequestsPerWindow)) {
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
        buckets.entrySet().removeIf(e -> e.getValue().windowStart < cutoff);
    }

    private String getClientIp(HttpServletRequest request) {
        String xff = request.getHeader("X-Forwarded-For");
        if (xff != null && !xff.isEmpty()) {
            return xff.split(",")[0].trim();
        }
        return request.getRemoteAddr();
    }

    private static class RateBucket {
        private final AtomicInteger count = new AtomicInteger(0);
        private volatile long windowStart = System.currentTimeMillis();

        boolean isAllowed(int maxRequests) {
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
            return count.incrementAndGet() <= maxRequests;
        }
    }
}
