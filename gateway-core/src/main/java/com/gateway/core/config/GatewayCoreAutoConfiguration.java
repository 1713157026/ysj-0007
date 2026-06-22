package com.gateway.core.config;

import com.gateway.core.filter.AuthGlobalFilter;
import com.gateway.core.filter.BusinessRouteFilter;
import com.gateway.core.filter.RateLimitFilter;
import com.gateway.core.filter.RolePermissionFilter;
import com.gateway.core.util.JwtUtil;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
@EnableConfigurationProperties({AuthProperties.class, RateLimitProperties.class, RouteProperties.class})
public class GatewayCoreAutoConfiguration {

    @Bean
    public JwtUtil jwtUtil(AuthProperties authProperties) {
        return new JwtUtil(authProperties);
    }

    @Bean
    public AuthGlobalFilter authGlobalFilter(AuthProperties authProperties, JwtUtil jwtUtil) {
        return new AuthGlobalFilter(authProperties, jwtUtil);
    }

    @Bean
    public RolePermissionFilter rolePermissionFilter(RouteProperties routeProperties) {
        return new RolePermissionFilter(routeProperties);
    }

    @Bean
    public RateLimitFilter rateLimitFilter(RateLimitProperties rateLimitProperties) {
        return new RateLimitFilter(rateLimitProperties);
    }

    @Bean
    public BusinessRouteFilter businessRouteFilter(RouteProperties routeProperties) {
        return new BusinessRouteFilter(routeProperties);
    }
}
