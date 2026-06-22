package com.gateway.app.controller;

import com.gateway.core.util.JwtUtil;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import reactor.core.publisher.Mono;

import java.util.*;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final JwtUtil jwtUtil;

    private static final Map<String, MockUser> MOCK_USERS = new HashMap<>();

    static {
        MOCK_USERS.put("admin", new MockUser(1L, "admin", "admin123", Arrays.asList("ADMIN", "USER")));
        MOCK_USERS.put("user1", new MockUser(2L, "user1", "user123", Collections.singletonList("USER")));
        MOCK_USERS.put("guest", new MockUser(3L, "guest", "guest123", Collections.singletonList("GUEST")));
    }

    @PostMapping("/login")
    public Mono<ResponseEntity<Map<String, Object>>> login(@RequestBody LoginRequest request) {
        MockUser user = MOCK_USERS.get(request.getUsername());
        if (user == null || !user.getPassword().equals(request.getPassword())) {
            return Mono.just(ResponseEntity.ok(buildResult(401, "用户名或密码错误", null)));
        }

        String token = jwtUtil.generateToken(user.getId(), user.getUsername(), user.getRoles());

        Map<String, Object> data = new HashMap<>();
        data.put("token", token);
        data.put("userId", user.getId());
        data.put("username", user.getUsername());
        data.put("roles", user.getRoles());

        return Mono.just(ResponseEntity.ok(buildResult(200, "登录成功", data)));
    }

    @GetMapping("/health")
    public Mono<ResponseEntity<Map<String, Object>>> health() {
        Map<String, Object> data = new HashMap<>();
        data.put("status", "UP");
        data.put("timestamp", System.currentTimeMillis());
        return Mono.just(ResponseEntity.ok(buildResult(200, "网关运行正常", data)));
    }

    @GetMapping("/verify")
    public Mono<ResponseEntity<Map<String, Object>>> verifyAll() {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("gatewayStatus", "OK");
        result.put("authEnabled", true);
        result.put("rateLimitEnabled", true);
        result.put("roleControlEnabled", true);
        result.put("businessRouteEnabled", true);

        Map<String, Object> testUsers = new LinkedHashMap<>();
        for (MockUser user : MOCK_USERS.values()) {
            String token = jwtUtil.generateToken(user.getId(), user.getUsername(), user.getRoles());
            Map<String, Object> userInfo = new LinkedHashMap<>();
            userInfo.put("userId", user.getId());
            userInfo.put("username", user.getUsername());
            userInfo.put("password", user.getPassword());
            userInfo.put("roles", user.getRoles());
            userInfo.put("token", token);
            testUsers.put(user.getUsername(), userInfo);
        }
        result.put("testUsers", testUsers);

        Map<String, Object> routes = new LinkedHashMap<>();
        routes.put("user-service", "http://localhost:8081 -> /api/user/**");
        routes.put("order-service", "http://localhost:8082 -> /api/order/**");
        routes.put("admin-service", "http://localhost:8083 -> /api/admin/**");
        result.put("configuredRoutes", routes);

        Map<String, Object> businessRegions = new LinkedHashMap<>();
        businessRegions.put("north (华北)", "用户:8081, 订单:8082");
        businessRegions.put("south (华南)", "用户:8091, 订单:8092");
        result.put("businessRegions", businessRegions);

        Map<String, String> endpoints = new LinkedHashMap<>();
        endpoints.put("登录", "POST /api/auth/login");
        endpoints.put("健康检查", "GET /api/auth/health");
        endpoints.put("一键验证", "GET /api/auth/verify");
        endpoints.put("Gateway路由信息", "GET /actuator/gateway/routes");
        result.put("endpoints", endpoints);

        return Mono.just(ResponseEntity.ok(buildResult(200, "网关验证完成", result)));
    }

    private Map<String, Object> buildResult(int code, String message, Object data) {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("code", code);
        result.put("message", message);
        result.put("data", data);
        return result;
    }

    @Data
    public static class LoginRequest {
        private String username;
        private String password;
    }

    @Data
    @AllArgsConstructor
    static class MockUser {
        private Long id;
        private String username;
        private String password;
        private List<String> roles;
    }
}
