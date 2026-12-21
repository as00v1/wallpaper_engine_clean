@echo off
chcp 65001 >nul
title Wallpaper Engine Clean 🖼️
setlocal enabledelayedexpansion

REM ============================================================
REM  Wallpaper Engine Clean - Windows 启动脚本
REM  功能：自动检测 JDK → 打包 → 启动 Spring Boot → 打开浏览器
REM ============================================================

set "APP_PORT=18080"
set "APP_JAR=target\wallpaper-engine-clean.jar"
set "APP_URL=http://localhost:%APP_PORT%"

echo.
echo  ╔══════════════════════════════════════════════╗
echo  ║   🖼️  Wallpaper Engine Clean  启动中...      ║
echo  ╚══════════════════════════════════════════════╝
echo.

REM ---------- 1. 定位 JDK ----------
set "JAVA_CMD="

REM 优先用 JAVA_HOME
if defined JAVA_HOME (
    if exist "%JAVA_HOME%\bin\java.exe" (
        set "JAVA_CMD=%JAVA_HOME%\bin\java.exe"
        echo  [OK] 使用 JAVA_HOME: %JAVA_HOME%
    )
)

REM 再试 PATH
if not defined JAVA_CMD (
    where java >nul 2>&1
    if !errorlevel! equ 0 (
        for /f "delims=" %%i in ('where java') do (
            set "JAVA_CMD=%%i"
            echo  [OK] 使用 PATH 中的 Java: %%i
            goto :java_found
        )
    )
)

REM 再试常见安装路径
if not defined JAVA_CMD (
    for %%p in (
        "C:\Program Files\Java\jdk1.8.0_361\bin\java.exe"
        "C:\Program Files\Java\jdk1.8.0_371\bin\java.exe"
        "C:\Program Files\Java\jdk-17\bin\java.exe"
        "C:\Program Files\Java\jdk-21\bin\java.exe"
        "C:\Program Files\Eclipse Adoptium\jdk-17*\bin\java.exe"
    ) do (
        if exist %%p (
            for %%f in (%%p) do set "JAVA_CMD=%%f"
            echo  [OK] 发现 JDK: %%p
            goto :java_found
        )
    )
)

if not defined JAVA_CMD (
    echo  [X] 未找到 JDK，请先安装 Java 8+ 并配置 JAVA_HOME
    echo      下载地址: https://adoptium.net/
    pause
    exit /b 1
)

:java_found

"%JAVA_CMD%" -version >nul 2>&1
if errorlevel 1 (
    echo  [X] Java 不可执行: %JAVA_CMD%
    pause
    exit /b 1
)

REM ---------- 2. 切到脚本所在目录 ----------
cd /d "%~dp0"

REM ---------- 3. 检查 jar 是否存在 ----------
if not exist "%APP_JAR%" (
    echo.
    echo  [!] 未找到 %APP_JAR%，开始 Maven 打包...
    where mvn >nul 2>&1
    if errorlevel 1 (
        echo  [X] 未安装 Maven，且 jar 不存在，无法启动
        echo      请先执行: mvn clean package -DskipTests
        pause
        exit /b 1
    )
    call mvn clean package -DskipTests -q
    if errorlevel 1 (
        echo  [X] Maven 打包失败
        pause
        exit /b 1
    )
    echo  [OK] 打包完成
)

REM ---------- 4. 杀掉可能占用 8080 的旧进程 ----------
for /f "tokens=5" %%a in ('netstat -ano ^| findstr ":%APP_PORT% " ^| findstr "LISTENING"') do (
    echo  [!] 端口 %APP_PORT% 被占用，结束进程 PID=%%a
    taskkill /F /PID %%a >nul 2>&1
)

REM ---------- 5. 启动 Spring Boot ----------
echo.
echo  ▶ 启动 Wallpaper Engine Clean (端口 %APP_PORT%)...
echo    进程 PID:
start "WallpaperEngineClean" "%JAVA_CMD%" -jar "%APP_JAR%" --server.port=%APP_PORT%

REM ---------- 6. 等待就绪 ----------
echo  ⏳ 等待服务启动...
set /a WAIT=0
:wait_loop
if %WAIT% geq 20 (
    echo  [!] 等待超时，请手动访问 %APP_URL%
    goto :open_browser
)
curl -s -o nul -w "" http://localhost:%APP_PORT%/api/defaults >nul 2>&1
if errorlevel 1 (
    set /a WAIT+=1
    timeout /t 1 /nobreak >nul
    goto wait_loop
)

echo  [OK] 服务就绪！

:open_browser
echo.
echo  ╔══════════════════════════════════════════════╗
echo  ║   ✅ 启动成功！正在打开浏览器...             ║
echo  ║   若未自动打开，请手动访问:                  ║
echo  ║   %APP_URL%
echo  ╚══════════════════════════════════════════════╝
echo.
start "" "%APP_URL%"
