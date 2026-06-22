package com.gateway.core.filter;

import com.gateway.core.config.RouteProperties;
import com.gateway.core.context.UserContext;
import com.gateway.core.context.UserContextHolder;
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

import java.util.List;

@Slf4j
@Component
public class RolePermissionFilter implements GlobalFilter, Ordered {

    private final RouteProperties routeProperties;
    private final AntPathMatcher pathMatcher = new AntPathMatcher();

    public RolePermissionFilter(RouteProperties routeProperties) {
        this.routeProperties = routeProperties;
    }

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        if (!routeProperties.isEnabled()) {
            return chain.filter(exchange);
        }

        ServerHttpRequest request = exchange.getRequest();
        String path = request.getURI().getPath();

        UserContext userContext = UserContextHolder.getUserContext(exchange);
        if (userContext == null) {
            log.warn("用户上下文为空，无法进行权限校验: {}", path);
            return chain.filter(exchange);
        }

        List<String> userRoles = userContext.getRoles();
        if (userRoles == null || userRoles.isEmpty()) {
            log.warn("用户无角色，拒绝访问: {}", path);
            return forbidden(exchange, "用户无访问权限");
        }

        if (hasPermission(userRoles, path)) {
            return chain.filter(exchange);
        }

        log.warn("用户角色无权限访问: path={}, roles={}", path, userRoles);
        return forbidden(exchange, "权限不足");
    }

    private boolean hasPermission(List<String> userRoles, String path) {
        for (RouteProperties.RolePermission rolePermission : routeProperties.getRolePermissions()) {
            if (userRoles.contains(rolePermission.getRole())) {
                if (isAllowed(rolePermission.getAllowedPaths(), path)
                        && !isDenied(rolePermission.getDeniedPaths(), path)) {
                    return true;
                }
            }
        }
        return false;
    }

    private boolean isAllowed(List<String> allowedPaths, String path) {
        if (allowedPaths == null || allowedPaths.isEmpty()) {
            return false;
        }
        for (String allowed : allowedPaths) {
            if (pathMatcher.match(allowed, path)) {
                return true;
            }
        }
        return false;
    }

    private boolean isDenied(List<String> deniedPaths, String path) {
        if (deniedPaths == null || deniedPaths.isEmpty()) {
            return false;
        }
        for (String denied : deniedPaths) {
            if (pathMatcher.match(denied, path)) {
                return true;
            }
        }
        return false;
    }

    private Mono<Void> forbidden(ServerWebExchange exchange, String message) {
        exchange.getResponse().setStatusCode(HttpStatus.FORBIDDEN);
        exchange.getResponse().getHeaders().add("Content-Type", "application/json;charset=UTF-8");
        String body = String.format("{\"code\":403,\"message\":\"%s\",\"data\":null}", message);
        return exchange.getResponse().writeWith(
                Mono.just(exchange.getResponse().bufferFactory().wrap(body.getBytes()))
        );
    }

    @Override
    public int getOrder() {
        return -50;
    }
}
