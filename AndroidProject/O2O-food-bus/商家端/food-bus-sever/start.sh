#!/usr/bin/env bash
# 启动商家后端服务（Git Bash / Linux / macOS）
set -e
cd "$(dirname "$0")"

export JWT_SECRET="${JWT_SECRET:-dev-bus-secret-change-me-to-a-strong-random-32chars}"
export SERVER_PORT="${SERVER_PORT:-8081}"
export CORS_ALLOWED_ORIGINS="${CORS_ALLOWED_ORIGINS:-*}"
export FOOD_DB_PATH="${FOOD_DB_PATH:-data/food.db}"
export JAVA_HOME="${JAVA_HOME:-D:/LessonUse/IdeaSetting/IntelliJ IDEA Community Edition 2024.2.0.2/jdk}"

echo "启动商家后端: http://localhost:${SERVER_PORT}"
echo "健康检查: http://localhost:${SERVER_PORT}/api/health"
./gradlew bootRun --no-daemon --console=plain
