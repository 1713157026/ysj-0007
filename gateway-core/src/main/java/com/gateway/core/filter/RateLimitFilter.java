package com.gateway.core.filter;

import com.gateway.core.config.RateLimitProperties;
import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.http.HttpStatus;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.stereotype.Component;
import org.springframework.util.AntPathMatcher;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLong;

@Slf4j
@Component
public class RateLimitFilter implements GlobalFilter, Ordered {

    private final RateLimitProperties rateLimitProperties;
    private final AntPathMatcher pathMatcher = new AntPathMatcher();
    private final Cache<String, TokenBucket> bucketCache;

    public RateLimitFilter(RateLimitProperties rateLimitProperties) {
        this.rateLimitProperties = rateLimitProperties;
        this.bucketCache = Caffeine.newBuilder()
                .expireAfterAccess(5, TimeUnit.MINUTES)
                .maximumSize(10000)
                .build();
    }

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        if (!rateLimitProperties.isEnabled()) {
            return chain.filter(exchange);
        }

        ServerHttpRequest request = exchange.getRequest();
        String path = request.getURI().getPath();

        if (isExcludedPath(path)) {
            return chain.filter(exchange);
        }

        RateLimitProperties.RateLimitRule rule = getRuleForPath(path);
        String key = resolveKey(request, rule.getKeyResolver());

        TokenBucket bucket = bucketCache.get(key, k -> createBucket(rule));

        if (bucket.tryAcquire(rule.getRequestedTokens())) {
            return chain.filter(exchange);
        } else {
            log.warn("请求被限流: path={}, key={}", path, key);
            return rateLimited(exchange);
        }
    }

    private boolean isExcludedPath(String path) {
        for (String excludePath : rateLimitProperties.getExcludePaths()) {
            if (pathMatcher.match(excludePath, path)) {
                return true;
            }
        }
        return false;
    }

    private RateLimitProperties.RateLimitRule getRuleForPath(String path) {
        for (var entry : rateLimitProperties.getRules().entrySet()) {
            if (pathMatcher.match(entry.getKey(), path)) {
                return entry.getValue();
            }
        }
        RateLimitProperties.RateLimitRule defaultRule = new RateLimitProperties.RateLimitRule();
        defaultRule.setReplenishRate(rateLimitProperties.getDefaultReplenishRate());
        defaultRule.setBurstCapacity(rateLimitProperties.getDefaultBurstCapacity());
        defaultRule.setRequestedTokens(rateLimitProperties.getDefaultRequestedTokens());
        return defaultRule;
    }

    private String resolveKey(ServerHttpRequest request, String resolver) {
        if ("ip".equalsIgnoreCase(resolver)) {
            return getClientIp(request);
        } else if ("user".equalsIgnoreCase(resolver)) {
            String userId = request.getHeaders().getFirst("X-User-Id");
            return userId != null ? userId : getClientIp(request);
        }
        return getClientIp(request);
    }

    private String getClientIp(ServerHttpRequest request) {
        String xForwardedFor = request.getHeaders().getFirst("X-Forwarded-For");
        if (xForwardedFor != null && !xForwardedFor.isEmpty()) {
            return xForwardedFor.split(",")[0].trim();
        }
        String xRealIp = request.getHeaders().getFirst("X-Real-IP");
        if (xRealIp != null && !xRealIp.isEmpty()) {
            return xRealIp;
        }
        return request.getRemoteAddress() != null
                ? request.getRemoteAddress().getAddress().getHostAddress()
                : "unknown";
    }

    private TokenBucket createBucket(RateLimitProperties.RateLimitRule rule) {
        return new TokenBucket(rule.getBurstCapacity(), rule.getReplenishRate());
    }

    private Mono<Void> rateLimited(ServerWebExchange exchange) {
        exchange.getResponse().setStatusCode(HttpStatus.TOO_MANY_REQUESTS);
        exchange.getResponse().getHeaders().add("Content-Type", "application/json;charset=UTF-8");
        String body = "{\"code\":429,\"message\":\"请求过于频繁，请稍后再试\",\"data\":null}";
        return exchange.getResponse().writeWith(
                Mono.just(exchange.getResponse().bufferFactory().wrap(body.getBytes()))
        );
    }

    @Override
    public int getOrder() {
        return -30;
    }

    private static class TokenBucket {
        private final long capacity;
        private final long refillRate;
        private final AtomicLong tokens;
        private long lastRefillTime;

        public TokenBucket(long capacity, long refillRate) {
            this.capacity = capacity;
            this.refillRate = refillRate;
            this.tokens = new AtomicLong(capacity);
            this.lastRefillTime = System.currentTimeMillis();
        }

        public synchronized boolean tryAcquire(int requested) {
            refill();
            long currentTokens = tokens.get();
            if (currentTokens >= requested) {
                tokens.addAndGet(-requested);
                return true;
            }
            return false;
        }

        private void refill() {
            long now = System.currentTimeMillis();
            long elapsed = now - lastRefillTime;
            if (elapsed > 0) {
                long tokensToAdd = (elapsed * refillRate) / 1000;
                if (tokensToAdd > 0) {
                    long newTokens = Math.min(capacity, tokens.get() + tokensToAdd);
                    tokens.set(newTokens);
                    lastRefillTime = now;
                }
            }
        }
    }
}
