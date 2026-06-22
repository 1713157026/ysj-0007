@echo off
chcp 65001 >nul
echo ========================================
echo    可复用API网关 - 一键启动脚本
echo ========================================
echo.

echo [1/6] 正在编译项目...
call mvn clean package -DskipTests -q
if %errorlevel% neq 0 (
    echo 编译失败！
    pause
    exit /b 1
)
echo 编译完成！
echo.

echo [2/6] 启动用户服务（华北区-8081）...
start "user-service-north" cmd /c "cd /d %~dp0 && java -jar mock-services/target/mock-services-1.0.0.jar --spring.profiles.active=user-north"

echo [3/6] 启动订单服务（华北区-8082）...
start "order-service-north" cmd /c "cd /d %~dp0 && java -jar mock-services/target/mock-services-1.0.0.jar --spring.profiles.active=order-north"

echo [4/6] 启动管理服务（8083）...
start "admin-service" cmd /c "cd /d %~dp0 && java -jar mock-services/target/mock-services-1.0.0.jar --spring.profiles.active=admin"

echo [5/6] 启动用户服务（华南区-8091）...
start "user-service-south" cmd /c "cd /d %~dp0 && java -jar mock-services/target/mock-services-1.0.0.jar --spring.profiles.active=user-south"

echo [6/6] 启动订单服务（华南区-8092）...
start "order-service-south" cmd /c "cd /d %~dp0 && java -jar mock-services/target/mock-services-1.0.0.jar --spring.profiles.active=order-south"

echo.
echo 等待服务启动...
timeout /t 5 /nobreak >nul

echo.
echo 启动网关服务（8080）...
start "gateway-app" cmd /c "cd /d %~dp0 && java -jar gateway-app/target/gateway-app-1.0.0.jar"

echo.
echo 等待网关启动...
timeout /t 8 /nobreak >nul

echo.
echo ========================================
echo    所有服务启动完成！
echo ========================================
echo.
echo 服务列表:
echo   - 网关服务:     http://localhost:8080
echo   - 用户服务(华北): http://localhost:8081
echo   - 订单服务(华北): http://localhost:8082
echo   - 管理服务:     http://localhost:8083
echo   - 用户服务(华南): http://localhost:8091
echo   - 订单服务(华南): http://localhost:8092
echo.
echo 一键验证: http://localhost:8080/api/auth/verify
echo 健康检查: http://localhost:8080/api/auth/health
echo.
pause
