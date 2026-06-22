@echo off
chcp 65001 >nul
echo ========================================
echo    API网关 - 一键验证脚本
echo ========================================
echo.

echo [1/8] 检查网关健康状态...
curl -s http://localhost:8080/api/auth/health
echo.
echo.

echo [2/8] 管理员登录...
for /f "delims=" %%a in ('curl -s -X POST http://localhost:8080/api/auth/login -H "Content-Type: application/json" -d "{\"username\":\"admin\",\"password\":\"admin123\"}"') do set adminResponse=%%a
echo %adminResponse%
echo.

set adminToken=
for /f "tokens=2 delims=:" %%a in ('echo %adminResponse% ^| findstr /r /c:"\"token\":\"[^\"]*\""') do (
    for /f "delims=, tokens=1" %%b in ("%%a") do set adminToken=%%b
)
set adminToken=%adminToken:"=%
echo.

echo [3/8] 管理员访问用户服务...
curl -s -H "Authorization: Bearer %adminToken%" http://localhost:8080/api/user/info
echo.
echo.

echo [4/8] 管理员访问订单服务...
curl -s -H "Authorization: Bearer %adminToken%" http://localhost:8080/api/order/list
echo.
echo.

echo [5/8] 管理员访问管理服务...
curl -s -H "Authorization: Bearer %adminToken%" http://localhost:8080/api/admin/info
echo.
echo.

echo [6/8] 普通用户登录并测试权限...
for /f "delims=" %%a in ('curl -s -X POST http://localhost:8080/api/auth/login -H "Content-Type: application/json" -d "{\"username\":\"user1\",\"password\":\"user123\"}"') do set userResponse=%%a
echo %userResponse%
echo.

set userToken=
for /f "tokens=2 delims=:" %%a in ('echo %userResponse% ^| findstr /r /c:"\"token\":\"[^\"]*\""') do (
    for /f "delims=, tokens=1" %%b in ("%%a") do set userToken=%%b
)
set userToken=%userToken:"=%

echo 普通用户访问用户服务（应该成功）:
curl -s -H "Authorization: Bearer %userToken%" http://localhost:8080/api/user/info
echo.
echo 普通用户访问管理服务（应该403）:
curl -s -H "Authorization: Bearer %userToken%" http://localhost:8080/api/admin/info
echo.
echo.

echo [7/8] 测试业务分流（华南区）...
curl -s -H "Authorization: Bearer %adminToken%" -H "X-Business-Region: south" http://localhost:8080/api/user/info
echo.
echo.

echo [8/8] 测试请求限流（连续发送15次请求）...
echo 发送15次请求，前10次成功，后5次应该返回429...
for /l %%i in (1,1,15) do (
    <nul set /p =Request %%i: 
    curl -s -o nul -w "%%{http_code}" -H "Authorization: Bearer %userToken%" http://localhost:8080/api/user/info
    echo.
)
echo.

echo ========================================
echo    验证完成！
echo ========================================
echo.
pause
