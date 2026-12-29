#!/usr/bin/env bash
set -euo pipefail

echo "============================================================================"
echo "  山东政法学院 - 大学生劳动教育修养评价与实践管理平台 (全栈一键部署启动脚本)"
echo "============================================================================"

if ! command -v docker >/dev/null 2>&1; then
  echo "[错误] 未检测到 docker 命令，请先安装 Docker 与 Docker Compose 插件。" >&2
  exit 1
fi

echo "[1/2] 正在构建并启动全栈容器 (MySQL 8.0 + Redis 7.2 + MinIO + Spring Boot + Nginx Web)..."
docker compose up -d --build

WEB_PORT="${WEB_PORT:-5173}"
BACKEND_PORT="${BACKEND_PORT:-8080}"

echo ""
echo "[2/2] 全栈部署完成！"
echo "  - 平台 Web 工作台 : http://localhost:${WEB_PORT} (云服务器请将 localhost 替换为服务器公网 IP)"
echo "  - Swagger 接口文档: http://localhost:${BACKEND_PORT}/swagger-ui.html"
echo "  - 预置测试账号    : 登录页内置一键快捷填入按钮（admin / T2026001 / 2024010101 等）"
echo "============================================================================"
