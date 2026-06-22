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
@ConfigurationProperties(prefix = "gateway.rate-limit")
public class RateLimitProperties {

    private boolean enabled = true;

    private int defaultReplenishRate = 10;

    private int defaultBurstCapacity = 20;

    private int defaultRequestedTokens = 1;

    private Map<String, RateLimitRule> rules = new HashMap<>();

    private List<String> excludePaths = new ArrayList<>();

    @Data
    public static class RateLimitRule {
        private int replenishRate;
        private int burstCapacity;
        private int requestedTokens = 1;
        private String keyResolver = "ip";
    }
}
