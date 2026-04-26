@echo off
chcp 65001 >nul
cls
echo ========================================
echo   思泮博客后台管理系统 - 启动程序
echo ========================================
echo.

cd /d %~dp0

echo [1/3] 检查 Node.js 安装...
node --version >nul 2>&1
if errorlevel 1 (
    echo ❌ 未检测到 Node.js，请先安装 Node.js
    echo    下载地址：https://nodejs.org/
    pause
    exit /b 1
)
for /f "tokens=2 delims=v" %%i in ('node --version') do set NODE_VERSION=%%i
echo ✅ Node.js 版本：v%NODE_VERSION%

echo.
echo [2/3] 检查 node_modules...
if not exist "node_modules" (
    echo 📦 首次运行，正在安装依赖...
    call npm install
    if errorlevel 1 (
        echo.
        echo ❌ 依赖安装失败，请检查网络连接
        echo    可尝试使用淘宝镜像：npm install --registry=https://registry.npmmirror.com
        pause
        exit /b 1
    )
    echo ✅ 依赖安装完成
) else (
    echo ✅ node_modules 已存在
)

echo.
echo [3/3] 启动开发服务器...
echo.
echo ========================================
echo   🚀 正在启动...
echo ========================================
echo.
echo 💡 提示:
echo    - 访问地址：http://localhost:5173
echo    - 默认账号：admin / admin123
echo    - 按 Ctrl+C 可停止服务
echo.
echo ========================================
echo.

call npm run dev

pause
