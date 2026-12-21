#!/usr/bin/env bash
# 停止 Wallpaper Engine Clean
echo "  🛑 正在停止..."

APP_PORT=18080
if command -v lsof >/dev/null 2>&1; then
    PID=$(lsof -ti:${APP_PORT} 2>/dev/null || true)
    if [ -n "${PID}" ]; then
        echo "  发现 PID=${PID}，结束中..."
        kill -9 ${PID}
    else
        echo "  端口 ${APP_PORT} 无进程"
    fi
else
    pkill -f "wallpaper-engine-clean.jar" || true
fi
echo "  ✅ 已停止"
