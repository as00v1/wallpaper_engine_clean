#!/usr/bin/env bash
# ============================================================
#  Wallpaper Engine Clean - Linux / macOS 启动脚本
# ============================================================
set -euo pipefail

APP_PORT=18080
APP_JAR="target/wallpaper-engine-clean.jar"
APP_URL="http://localhost:${APP_PORT}"

echo ""
echo "  ╔══════════════════════════════════════════════╗"
echo "  ║   🖼️  Wallpaper Engine Clean  启动中...      ║"
echo "  ╚══════════════════════════════════════════════╝"
echo ""

# ---------- 1. 定位 Java ----------
if command -v java >/dev/null 2>&1; then
    JAVA_CMD=$(command -v java)
    echo "  [OK] 使用 Java: ${JAVA_CMD}"
elif [ -n "${JAVA_HOME:-}" ] && [ -x "${JAVA_HOME}/bin/java" ]; then
    JAVA_CMD="${JAVA_HOME}/bin/java"
    echo "  [OK] 使用 JAVA_HOME: ${JAVA_HOME}"
else
    echo "  [X] 未找到 JDK，请安装 Java 8+"
    exit 1
fi

# ---------- 2. 切到脚本所在目录 ----------
cd "$(dirname "$0")"

# ---------- 3. 检查 jar ----------
if [ ! -f "${APP_JAR}" ]; then
    echo "  [!] 未找到 ${APP_JAR}，开始 Maven 打包..."
    if ! command -v mvn >/dev/null 2>&1; then
        echo "  [X] 未安装 Maven"
        exit 1
    fi
    mvn clean package -DskipTests -q
    echo "  [OK] 打包完成"
fi

# ---------- 4. 杀旧进程 ----------
if command -v lsof >/dev/null 2>&1; then
    OLD_PID=$(lsof -ti:${APP_PORT} 2>/dev/null || true)
    if [ -n "${OLD_PID}" ]; then
        echo "  [!] 端口 ${APP_PORT} 被占用，结束 PID=${OLD_PID}"
        kill -9 ${OLD_PID} 2>/dev/null || true
        sleep 1
    fi
fi

# ---------- 5. 启动 ----------
echo "  ▶ 启动中..."
nohup "${JAVA_CMD}" -jar "${APP_JAR}" --server.port=${APP_PORT} > wec.log 2>&1 &
APP_PID=$!

# ---------- 6. 等待就绪 ----------
echo "  ⏳ 等待服务启动..."
for i in $(seq 1 20); do
    if curl -sf "http://localhost:${APP_PORT}/api/defaults" >/dev/null 2>&1; then
        echo "  [OK] 服务就绪！"
        break
    fi
    sleep 1
done

echo ""
echo "  ╔══════════════════════════════════════════════╗"
echo "  ║   ✅ 启动成功！                               ║"
echo "  ║   进程 PID: ${APP_PID}"
echo "  ║   访问地址: ${APP_URL}"
echo "  ║   日志文件: wec.log"
echo "  ╚══════════════════════════════════════════════╝"
echo ""

# 自动打开浏览器
if command -v xdg-open >/dev/null 2>&1; then
    xdg-open "${APP_URL}" &
elif command -v open >/dev/null 2>&1; then
    open "${APP_URL}"
fi
