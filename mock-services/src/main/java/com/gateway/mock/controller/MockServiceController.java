package com.gateway.mock.controller;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.*;

import java.util.*;

@RestController
public class MockServiceController {

    @Value("${server.port:8080}")
    private int serverPort;

    @Value("${mock.service.name:mock-service}")
    private String serviceName;

    @Value("${mock.service.region:default}")
    private String serviceRegion;

    @GetMapping("/info")
    public Map<String, Object> getUserInfo(HttpServletRequest request) {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("code", 200);
        result.put("message", "success");
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("service", serviceName);
        data.put("region", serviceRegion);
        data.put("port", serverPort);
        data.put("userId", request.getHeader("X-User-Id"));
        data.put("username", request.getHeader("X-Username"));
        data.put("userRoles", request.getHeader("X-User-Roles"));
        data.put("path", request.getRequestURI());
        data.put("timestamp", System.currentTimeMillis());
        result.put("data", data);
        return result;
    }

    @GetMapping("/list")
    public Map<String, Object> getList(HttpServletRequest request) {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("code", 200);
        result.put("message", "success");
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("service", serviceName);
        data.put("region", serviceRegion);
        data.put("port", serverPort);
        data.put("total", 3);
        List<Map<String, Object>> items = new ArrayList<>();
        for (int i = 1; i <= 3; i++) {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("id", i);
            item.put("name", serviceName + "-item-" + i + "-" + serviceRegion);
            items.add(item);
        }
        data.put("items", items);
        result.put("data", data);
        return result;
    }

    @PostMapping("/create")
    public Map<String, Object> create(@RequestBody Map<String, Object> body, HttpServletRequest request) {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("code", 200);
        result.put("message", "创建成功");
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("service", serviceName);
        data.put("region", serviceRegion);
        data.put("port", serverPort);
        data.put("receivedData", body);
        data.put("id", System.currentTimeMillis());
        result.put("data", data);
        return result;
    }

    @GetMapping("/detail/{id}")
    public Map<String, Object> getDetail(@PathVariable Long id, HttpServletRequest request) {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("code", 200);
        result.put("message", "success");
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("service", serviceName);
        data.put("region", serviceRegion);
        data.put("port", serverPort);
        data.put("id", id);
        data.put("name", serviceName + "-detail-" + id + "-" + serviceRegion);
        data.put("description", "这是" + serviceRegion + "区域的" + serviceName + "详情数据");
        result.put("data", data);
        return result;
    }

    @DeleteMapping("/{id}")
    public Map<String, Object> delete(@PathVariable Long id, HttpServletRequest request) {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("code", 200);
        result.put("message", "删除成功");
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("service", serviceName);
        data.put("region", serviceRegion);
        data.put("port", serverPort);
        data.put("deletedId", id);
        result.put("data", data);
        return result;
    }

    @GetMapping("/health")
    public Map<String, Object> health() {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("code", 200);
        result.put("message", "success");
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("status", "UP");
        data.put("service", serviceName);
        data.put("region", serviceRegion);
        data.put("port", serverPort);
        data.put("timestamp", System.currentTimeMillis());
        result.put("data", data);
        return result;
    }
}
