# 可复用API网关项目

基于 Spring Cloud Gateway 构建的企业级可复用API网关，提供用户认证、角色权限控制、业务分流、请求限流等核心功能。

## 项目特性

- **用户认证**: JWT Token 认证，支持自定义密钥、过期时间
- **角色控制**: 基于 RBAC 的细粒度权限控制，支持角色-路径匹配
- **业务分流**: 根据请求头按业务区域路由到不同的后端服务
- **请求限流**: 基于令牌桶算法的限流，支持按IP或用户维度限流
- **可复用设计**: 核心功能封装为独立模块，可直接引入其他项目
- **一键验证**: 提供完整的模拟数据和一键验证脚本

## 项目结构

```
reusable-gateway-parent/
├── gateway-core/          # 网关核心模块（可复用）
│   ├── src/main/java/com/gateway/core/
│   │   ├── config/        # 配置类
│   │   ├── filter/        # 核心过滤器
│   │   ├── context/       # 用户上下文
│   │   └── util/          # 工具类
│   └── src/main/resources/
│       └── META-INF/spring/  # 自动配置
├── gateway-app/           # 网关应用（可运行实例）
│   ├── src/main/java/com/gateway/app/
│   └── src/main/resources/
│       └── application.yml
├── mock-services/         # 模拟后端服务（用于测试）
│   ├── src/main/java/com/gateway/mock/
│   └── src/main/resources/
│       └── application-*.yml
├── start-all.bat          # 一键启动脚本（Windows）
├── verify-all.bat         # 一键验证脚本（Windows）
└── stop-all.bat           # 停止服务脚本（Windows）
```

## 技术栈

- Java 17
- Spring Boot 3.2.5
- Spring Cloud Gateway 2023.0.1
- JJWT 0.12.5 (JWT 处理)
- Caffeine (本地缓存)
- Lombok

## 快速开始

### 环境要求

- JDK 17+
- Maven 3.6+

### 一键启动（推荐）

Windows 环境直接运行：

```bash
start-all.bat
```

脚本会自动：
1. 编译项目
2. 启动6个模拟服务（华北/华南用户服务、华北/华南订单服务、管理服务）
3. 启动网关服务

### 手动启动

1. 编译项目：
```bash
mvn clean package -DskipTests
```

2. 启动模拟服务（多个终端）：
```bash
# 用户服务 - 华北区
java -jar mock-services/target/mock-services-1.0.0.jar --spring.profiles.active=user-north

# 订单服务 - 华北区
java -jar mock-services/target/mock-services-1.0.0.jar --spring.profiles.active=order-north

# 管理服务
java -jar mock-services/target/mock-services-1.0.0.jar --spring.profiles.active=admin

# 用户服务 - 华南区
java -jar mock-services/target/mock-services-1.0.0.jar --spring.profiles.active=user-south

# 订单服务 - 华南区
java -jar mock-services/target/mock-services-1.0.0.jar --spring.profiles.active=order-south
```

3. 启动网关：
```bash
java -jar gateway-app/target/gateway-app-1.0.0.jar
```

### 一键验证

启动后运行验证脚本：

```bash
verify-all.bat
```

或直接访问一键验证接口：

```
GET http://localhost:8080/api/auth/verify
```

## 功能详解

### 1. 用户认证 (JWT)

网关使用 JWT Token 进行用户认证。

**配置说明**:
```yaml
gateway:
  auth:
    enabled: true                    # 是否启用认证
    token-header: Authorization      # Token 请求头
    token-prefix: "Bearer "          # Token 前缀
    secret-key: your-secret-key      # JWT 密钥（生产环境务必修改）
    token-expire-time: 86400000      # Token过期时间(毫秒)
    exclude-paths:                   # 白名单路径
      - /api/auth/login
      - /api/auth/health
```

**内置测试用户**:

| 用户名 | 密码 | 角色 |
|--------|------|------|
| admin | admin123 | ADMIN, USER |
| user1 | user123 | USER |
| guest | guest123 | GUEST |

**登录接口**:
```bash
POST http://localhost:8080/api/auth/login
Content-Type: application/json

{
  "username": "admin",
  "password": "admin123"
}
```

### 2. 角色权限控制

基于 RBAC 的角色权限控制，支持路径匹配和拒绝列表。

**配置说明**:
```yaml
gateway:
  route:
    role-permissions:
      - role: ADMIN
        allowed-paths:
          - /**
      - role: USER
        allowed-paths:
          - /api/user/**
          - /api/order/**
        denied-paths:
          - /api/admin/**
      - role: GUEST
        allowed-paths:
          - /api/user/info
```

**权限验证逻辑**:
- 用户角色匹配任一配置角色
- 请求路径匹配 `allowed-paths` 中的任一项
- 请求路径不匹配 `denied-paths` 中的任一项

### 3. 业务分流

根据请求头 `X-Business-Region` 将请求路由到不同区域的后端服务。

**配置说明**:
```yaml
gateway:
  route:
    business-header: X-Business-Region
    business-routes:
      user-north:
        name: 用户服务-华北区
        uri: http://localhost:8081
        path-patterns:
          - /api/user/**
        regions:
          - north
          - beijing
      user-south:
        name: 用户服务-华南区
        uri: http://localhost:8091
        path-patterns:
          - /api/user/**
        regions:
          - south
          - guangzhou
```

**使用示例**:
```bash
# 路由到华北区用户服务
curl -H "X-Business-Region: north" http://localhost:8080/api/user/info

# 路由到华南区用户服务
curl -H "X-Business-Region: south" http://localhost:8080/api/user/info
```

### 4. 请求限流

基于令牌桶算法的限流，支持按 IP 或用户维度限流。

**配置说明**:
```yaml
gateway:
  rate-limit:
    enabled: true
    default-replenish-rate: 10       # 默认每秒生成令牌数
    default-burst-capacity: 20       # 默认桶容量
    default-requested-tokens: 1      # 默认每次请求消耗令牌数
    exclude-paths:                   # 限流白名单
      - /api/auth/health
    rules:                           # 路径级限流规则
      /api/user/**:
        replenish-rate: 5
        burst-capacity: 10
        key-resolver: ip             # ip 或 user
```

**限流算法**: 令牌桶算法
- 每秒按 `replenishRate` 速率往桶里放令牌
- 桶的最大容量为 `burstCapacity`
- 每个请求消耗 `requestedTokens` 个令牌
- 桶中令牌不足时，返回 429 状态码

## 复用到其他项目

### 方式一：引入 gateway-core 模块

1. 将 `gateway-core` 模块复制到你的项目中
2. 在你的网关项目 pom.xml 中添加依赖：

```xml
<dependency>
    <groupId>com.gateway</groupId>
    <artifactId>gateway-core</artifactId>
    <version>1.0.0</version>
</dependency>
```

3. 在 `application.yml` 中配置相关参数
4. Spring Boot 自动配置会自动加载所有过滤器

### 方式二：独立部署

将 `gateway-app` 作为模板，修改配置后直接部署。

## API 接口说明

### 网关内置接口

| 方法 | 路径 | 说明 | 是否需要认证 |
|------|------|------|-------------|
| POST | /api/auth/login | 用户登录获取Token | 否 |
| GET | /api/auth/health | 网关健康检查 | 否 |
| GET | /api/auth/verify | 一键验证（返回测试Token等） | 否 |
| GET | /actuator/gateway/routes | 网关路由列表 | 否 |

### 模拟服务接口

| 方法 | 路径 | 说明 |
|------|------|------|
| GET | /info | 获取服务信息（返回服务名、区域、端口等） |
| GET | /list | 获取列表数据 |
| GET | /detail/{id} | 获取详情 |
| POST | /create | 创建（回传请求体） |
| DELETE | /{id} | 删除 |
| GET | /health | 健康检查 |

通过网关访问时需要添加对应前缀：
- 用户服务: `/api/user/**`
- 订单服务: `/api/order/**`
- 管理服务: `/api/admin/**`

## 服务端口列表

| 服务 | 端口 | 区域 |
|------|------|------|
| 网关 | 8080 | - |
| 用户服务 | 8081 | 华北 |
| 订单服务 | 8082 | 华北 |
| 管理服务 | 8083 | 全局 |
| 用户服务 | 8091 | 华南 |
| 订单服务 | 8092 | 华南 |

## 测试示例

### 1. 用户登录
```bash
curl -X POST http://localhost:8080/api/auth/login \
  -H "Content-Type: application/json" \
  -d '{"username":"admin","password":"admin123"}'
```

### 2. 访问受保护接口
```bash
curl -H "Authorization: Bearer <your-token>" \
  http://localhost:8080/api/user/info
```

### 3. 测试角色权限（USER角色访问管理接口，应返回403）
```bash
# 先获取普通用户token
curl -X POST http://localhost:8080/api/auth/login \
  -H "Content-Type: application/json" \
  -d '{"username":"user1","password":"user123"}'

# 用普通用户token访问管理接口
curl -H "Authorization: Bearer <user-token>" \
  http://localhost:8080/api/admin/info
```

### 4. 测试业务分流
```bash
# 华北区
curl -H "Authorization: Bearer <token>" \
  -H "X-Business-Region: north" \
  http://localhost:8080/api/user/info

# 华南区
curl -H "Authorization: Bearer <token>" \
  -H "X-Business-Region: south" \
  http://localhost:8080/api/user/info
```

### 5. 测试限流
```bash
# 连续快速发送多次请求，观察429返回
for i in {1..15}; do
  curl -s -o /dev/null -w "%{http_code}\n" \
    -H "Authorization: Bearer <token>" \
    http://localhost:8080/api/user/info
done
```

## 配置说明

### 完整配置示例

```yaml
gateway:
  auth:
    enabled: true
    token-header: Authorization
    token-prefix: "Bearer "
    secret-key: your-secret-key
    token-expire-time: 86400000
    exclude-paths:
      - /api/auth/**
      - /actuator/**

  rate-limit:
    enabled: true
    default-replenish-rate: 10
    default-burst-capacity: 20
    exclude-paths:
      - /actuator/**
    rules:
      /api/user/**:
        replenish-rate: 5
        burst-capacity: 10
        key-resolver: ip

  route:
    enabled: true
    business-header: X-Business-Region
    business-routes:
      service-north:
        name: 服务-北区
        uri: http://north-service:8080
        path-patterns:
          - /api/service/**
        regions:
          - north
    role-permissions:
      - role: ADMIN
        allowed-paths:
          - /**
```

## 扩展开发

### 自定义过滤器

继承 `GlobalFilter` 并实现自定义逻辑：

```java
@Component
public class CustomFilter implements GlobalFilter, Ordered {
    
    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        // 自定义逻辑
        return chain.filter(exchange);
    }
    
    @Override
    public int getOrder() {
        return -10;
    }
}
```

### 自定义限流 Key 解析器

修改 `RateLimitFilter` 中的 `resolveKey` 方法，支持更多维度限流。

## 常见问题

### 1. 如何关闭某个功能？

在配置中设置 `enabled: false` 即可：
```yaml
gateway:
  auth:
    enabled: false  # 关闭认证
  rate-limit:
    enabled: false  # 关闭限流
```

### 2. 如何添加新的业务区域？

在 `gateway.route.business-routes` 下添加新的路由配置。

### 3. 生产环境注意事项

- 修改 `gateway.auth.secret-key` 为强密钥
- 建议将限流存储改为 Redis（默认使用本地 Caffeine 缓存）
- 配置合理的限流策略
- 启用 HTTPS
- 配置日志脱敏

## License

MIT License
