package com.gateway.core.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

import java.util.ArrayList;
import java.util.List;

@Data
@Configuration
@ConfigurationProperties(prefix = "gateway.auth")
public class AuthProperties {

    private boolean enabled = true;

    private String tokenHeader = "Authorization";

    private String tokenPrefix = "Bearer ";

    private String secretKey = "gateway-default-secret-key-please-change-it-in-production-env-2024";

    private long tokenExpireTime = 86400000L;

    private List<String> excludePaths = new ArrayList<>();

    private List<String> excludePathPatterns = new ArrayList<>();
}
