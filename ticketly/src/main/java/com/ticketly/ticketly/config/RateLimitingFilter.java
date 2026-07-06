package com.ticketly.ticketly.config;

import io.github.bucket4j.Bandwidth;
import io.github.bucket4j.Bucket;
import io.github.bucket4j.Refill;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.jspecify.annotations.NonNull;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

@Component
@Order(1)
public class RateLimitingFilter extends OncePerRequestFilter {

    private static final Logger log = LoggerFactory.getLogger(RateLimitingFilter.class);

    private static final Duration CLEANUP_INTERVAL = Duration.ofMinutes(1);
    private static final Duration BUCKET_TTL = Duration.ofMinutes(5);

    private final Map<String, BucketEntry> aiShowSearchBuckets = new ConcurrentHashMap<>();
    private final Map<String, BucketEntry> paymentIntentBuckets = new ConcurrentHashMap<>();
    private final Map<String, BucketEntry> showSearchBuckets = new ConcurrentHashMap<>();
    private final ScheduledExecutorService scheduler = Executors.newSingleThreadScheduledExecutor();

    private static final int AI_SEARCH_LIMIT = 10;
    private static final int PAYMENT_INTENT_LIMIT = 5;
    private static final int SEARCH_BUCKET_LIMIT = 10;

    public RateLimitingFilter() {
        scheduler.scheduleAtFixedRate(this::cleanupStaleBuckets,
            CLEANUP_INTERVAL.toMinutes(), CLEANUP_INTERVAL.toMinutes(), TimeUnit.MINUTES);
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, @NonNull HttpServletResponse response,
                                    @NonNull FilterChain filterChain) throws ServletException, IOException {
        String path = request.getRequestURI();
        String method = request.getMethod();
        String clientIp = getClientIp(request);
        Instant now = Instant.now();

        Bucket bucket = null;

        if (method.equals("GET") && path.equals("/api/ai-search/search")) {
            bucket = aiShowSearchBuckets.compute(clientIp, (k, v) -> {
                BucketEntry entry = v != null ? v.touch(now)
                    : new BucketEntry(createBucket(AI_SEARCH_LIMIT, Duration.ofMinutes(1)), now);
                return entry;
            }).bucket();
        } else if (method.equals("POST") && path.equals("/api/payments/create-intent")) {
            bucket = paymentIntentBuckets.compute(clientIp, (k, v) -> {
                BucketEntry entry = v != null ? v.touch(now)
                    : new BucketEntry(createBucket(PAYMENT_INTENT_LIMIT, Duration.ofMinutes(1)), now);
                return entry;
            }).bucket();
        } else if (method.equals("GET") && path.equals("/api/shows/search")) {
            bucket = showSearchBuckets.compute(clientIp, (k, v) -> {
                BucketEntry entry = v != null ? v.touch(now)
                    : new BucketEntry(createBucket(SEARCH_BUCKET_LIMIT, Duration.ofMinutes(1)), now);
                return entry;
            }).bucket();
        }

        if (bucket != null) {
            if (bucket.tryConsume(1)) {
                filterChain.doFilter(request, response);
            } else {
                log.warn("Rate limit exceeded for IP: {} on path: {}", clientIp, path);
                response.setStatus(429);
                response.setContentType("application/json");
                response.getWriter().write("{\"error\":\"Too many requests. Please try again later.\"}");
            }
        } else {
            filterChain.doFilter(request, response);
        }
    }

    private void cleanupStaleBuckets() {
        Instant cutoff = Instant.now().minus(BUCKET_TTL);
        aiShowSearchBuckets.values().removeIf(e -> e.lastAccess().isBefore(cutoff));
        paymentIntentBuckets.values().removeIf(e -> e.lastAccess().isBefore(cutoff));
        showSearchBuckets.values().removeIf(e -> e.lastAccess().isBefore(cutoff));
    }

    private Bucket createBucket(int capacity, Duration duration) {
        Bandwidth limit = Bandwidth.classic(capacity, Refill.greedy(capacity, duration));
        return Bucket.builder().addLimit(limit).build();
    }

    private String getClientIp(HttpServletRequest request) {
        String xf = request.getHeader("X-Forwarded-For");
        if (xf != null && !xf.isBlank()) {
            return xf.split(",")[0].trim();
        }
        return request.getRemoteAddr();
    }

    private record BucketEntry(Bucket bucket, Instant lastAccess) {
        public BucketEntry touch(Instant now) {
            return new BucketEntry(bucket, now);
        }
    }
}
