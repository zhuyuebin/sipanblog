@echo off
chcp 65001 >nul
echo ========================================
echo   丝盘博客系统 - Maven 打包工具
echo ========================================
echo.

REM 检查 Maven 是否安装
where mvn >nul 2>&1
if %errorlevel% neq 0 (
    echo [错误] 未找到 Maven，请确保已安装并配置环境变量
    pause
    exit /b 1
)

echo [信息] 开始清理旧的构建文件...
call mvn clean

echo.
echo [信息] 开始打包（跳过测试）...
call mvn package -DskipTests

echo.
if exist "target\sipanBlogSystem-1.2.0.jar" (
    echo ========================================
    echo   打包成功！
    echo ========================================
    echo.
    echo JAR 文件位置: target\sipanBlogSystem-1.2.0.jar
    echo 文件大小: 
    for %%A in ("target\sipanBlogSystem-1.2.0.jar") do echo   %%~zA 字节
    echo.
    echo 下一步操作:
    echo 1. 修改 src\main\resources\application-prod.properties 中的生产环境配置
    echo 2. 将 JAR 文件和配置文件上传到云服务器
    echo 3. 在云服务器上运行: bash deploy.sh start
    echo.
) else (
    echo ========================================
    echo   打包失败！请检查错误信息
    echo ========================================
)

pause
