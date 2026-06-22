package com.gateway.core.filter;

import com.gateway.core.config.RouteProperties;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.cloud.gateway.route.Route;
import org.springframework.cloud.gateway.support.ServerWebExchangeUtils;
import org.springframework.core.Ordered;
import org.springframework.http.HttpStatus;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.stereotype.Component;
import org.springframework.util.AntPathMatcher;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.net.URI;
import java.util.Map;

@Slf4j
@Component
public class BusinessRouteFilter implements GlobalFilter, Ordered {

    private final RouteProperties routeProperties;
    private final AntPathMatcher pathMatcher = new AntPathMatcher();

    public BusinessRouteFilter(RouteProperties routeProperties) {
        this.routeProperties = routeProperties;
    }

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        if (!routeProperties.isEnabled()) {
            return chain.filter(exchange);
        }

        ServerHttpRequest request = exchange.getRequest();
        String path = request.getURI().getPath();
        String businessRegion = request.getHeaders().getFirst(routeProperties.getBusinessHeader());

        if (businessRegion == null || businessRegion.isEmpty()) {
            log.debug("请求未指定业务区域，使用默认路由: {}", path);
            return chain.filter(exchange);
        }

        String targetUri = findBusinessUri(path, businessRegion);
        if (targetUri == null) {
            log.warn("未找到匹配的业务路由: path={}, region={}", path, businessRegion);
            return notFound(exchange, "未找到匹配的业务区域路由");
        }

        Route originalRoute = exchange.getAttribute(ServerWebExchangeUtils.GATEWAY_ROUTE_ATTR);
        if (originalRoute != null) {
            URI newUri = URI.create(targetUri);
            Route newRoute = Route.async()
                    .id(originalRoute.getId() + "-" + businessRegion)
                    .uri(newUri)
                    .order(originalRoute.getOrder())
                    .predicate(ex -> true)
                    .filters(originalRoute.getFilters())
                    .metadata(originalRoute.getMetadata())
                    .build();
            exchange.getAttributes().put(ServerWebExchangeUtils.GATEWAY_ROUTE_ATTR, newRoute);
            log.info("业务分流: path={}, region={}, target={}", path, businessRegion, targetUri);
        }

        return chain.filter(exchange);
    }

    private String findBusinessUri(String path, String region) {
        for (Map.Entry<String, RouteProperties.BusinessRoute> entry : routeProperties.getBusinessRoutes().entrySet()) {
            RouteProperties.BusinessRoute route = entry.getValue();
            if (matchesPath(route, path) && matchesRegion(route, region)) {
                return route.getUri();
            }
        }
        return null;
    }

    private boolean matchesPath(RouteProperties.BusinessRoute route, String path) {
        if (route.getPathPatterns() == null || route.getPathPatterns().isEmpty()) {
            return false;
        }
        for (String pattern : route.getPathPatterns()) {
            if (pathMatcher.match(pattern, path)) {
                return true;
            }
        }
        return false;
    }

    private boolean matchesRegion(RouteProperties.BusinessRoute route, String region) {
        if (route.getRegions() == null || route.getRegions().isEmpty()) {
            return false;
        }
        return route.getRegions().contains(region);
    }

    private Mono<Void> notFound(ServerWebExchange exchange, String message) {
        exchange.getResponse().setStatusCode(HttpStatus.NOT_FOUND);
        exchange.getResponse().getHeaders().add("Content-Type", "application/json;charset=UTF-8");
        String body = String.format("{\"code\":404,\"message\":\"%s\",\"data\":null}", message);
        return exchange.getResponse().writeWith(
                Mono.just(exchange.getResponse().bufferFactory().wrap(body.getBytes()))
        );
    }

    @Override
    public int getOrder() {
        return -20;
    }
}
