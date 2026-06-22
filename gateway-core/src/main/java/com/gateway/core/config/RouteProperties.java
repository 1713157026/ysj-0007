package com.gateway.core.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Data
@Configuration
@ConfigurationProperties(prefix = "gateway.route")
public class RouteProperties {

    private boolean enabled = true;

    private String businessHeader = "X-Business-Region";

    private Map<String, BusinessRoute> businessRoutes = new HashMap<>();

    private List<RolePermission> rolePermissions = new ArrayList<>();

    @Data
    public static class BusinessRoute {
        private String name;
        private String uri;
        private List<String> pathPatterns = new ArrayList<>();
        private List<String> regions = new ArrayList<>();
    }

    @Data
    public static class RolePermission {
        private String role;
        private List<String> allowedPaths = new ArrayList<>();
        private List<String> deniedPaths = new ArrayList<>();
    }
}
