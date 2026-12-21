@echo off
chcp 65001 >nul
title Stop Wallpaper Engine Clean

echo  🛑 正在停止 Wallpaper Engine Clean...

REM 找到 8080 端口监听进程并 kill
for /f "tokens=5" %%a in ('netstat -ano ^| findstr ":18080 " ^| findstr "LISTENING"') do (
    echo  发现进程 PID=%%a，正在结束...
    taskkill /F /PID %%a >nul 2>&1
)

echo  ✅ 已停止
pause
