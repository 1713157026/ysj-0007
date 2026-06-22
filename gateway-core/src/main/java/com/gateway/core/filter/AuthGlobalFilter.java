package com.gateway.core.filter;

import com.gateway.core.config.AuthProperties;
import com.gateway.core.context.UserContext;
import com.gateway.core.context.UserContextHolder;
import com.gateway.core.util.JwtUtil;
import io.jsonwebtoken.Claims;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.stereotype.Component;
import org.springframework.util.AntPathMatcher;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

@Slf4j
@Component
public class AuthGlobalFilter implements GlobalFilter, Ordered {

    private final AuthProperties authProperties;
    private final JwtUtil jwtUtil;
    private final AntPathMatcher pathMatcher = new AntPathMatcher();

    public AuthGlobalFilter(AuthProperties authProperties, JwtUtil jwtUtil) {
        this.authProperties = authProperties;
        this.jwtUtil = jwtUtil;
    }

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        if (!authProperties.isEnabled()) {
            return chain.filter(exchange);
        }

        ServerHttpRequest request = exchange.getRequest();
        String path = request.getURI().getPath();

        if (isExcludedPath(path)) {
            log.debug("路径在白名单中，跳过认证: {}", path);
            return chain.filter(exchange);
        }

        String token = extractToken(request);
        if (token == null || token.isEmpty()) {
            log.warn("请求未携带Token: {}", path);
            return unauthorized(exchange, "未提供认证令牌");
        }

        try {
            Claims claims = jwtUtil.parseToken(token);
            UserContext userContext = UserContext.builder()
                    .userId(jwtUtil.getUserId(claims))
                    .username(jwtUtil.getUsername(claims))
                    .roles(jwtUtil.getRoles(claims))
                    .token(token)
                    .build();

            UserContextHolder.setUserContext(exchange, userContext);

            ServerHttpRequest mutatedRequest = request.mutate()
                    .header("X-User-Id", String.valueOf(userContext.getUserId()))
                    .header("X-Username", userContext.getUsername())
                    .header("X-User-Roles", String.join(",", userContext.getRoles()))
                    .build();

            return chain.filter(exchange.mutate().request(mutatedRequest).build());
        } catch (Exception e) {
            log.warn("Token验证失败: {}", e.getMessage());
            return unauthorized(exchange, e.getMessage());
        }
    }

    private boolean isExcludedPath(String path) {
        for (String excludePath : authProperties.getExcludePaths()) {
            if (pathMatcher.match(excludePath, path)) {
                return true;
            }
        }
        for (String pattern : authProperties.getExcludePathPatterns()) {
            if (pathMatcher.match(pattern, path)) {
                return true;
            }
        }
        return false;
    }

    private String extractToken(ServerHttpRequest request) {
        String header = request.getHeaders().getFirst(authProperties.getTokenHeader());
        if (header != null && header.startsWith(authProperties.getTokenPrefix())) {
            return header.substring(authProperties.getTokenPrefix().length());
        }
        return header;
    }

    private Mono<Void> unauthorized(ServerWebExchange exchange, String message) {
        exchange.getResponse().setStatusCode(HttpStatus.UNAUTHORIZED);
        exchange.getResponse().getHeaders().add("Content-Type", "application/json;charset=UTF-8");
        String body = String.format("{\"code\":401,\"message\":\"%s\",\"data\":null}", message);
        return exchange.getResponse().writeWith(
                Mono.just(exchange.getResponse().bufferFactory().wrap(body.getBytes()))
        );
    }

    @Override
    public int getOrder() {
        return -100;
    }
}
