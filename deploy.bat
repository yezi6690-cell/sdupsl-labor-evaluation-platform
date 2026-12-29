@echo off
chcp 65001 >nul
echo ============================================================================
echo   山东政法学院 - 大学生劳动教育修养评价与实践管理平台 (全栈一键部署启动脚本)
echo ============================================================================
echo.

where docker >nul 2>nul
if errorlevel 1 (
  echo [错误] 未检测到 Docker，请先安装并启动 Docker Desktop 后再运行本脚本。
  pause
  exit /b 1
)

echo [1/2] 正在构建并启动 MySQL + Redis + MinIO + 后端服务 + 前端 Nginx 工作台...
docker compose up -d --build
if errorlevel 1 (
  echo.
  echo [错误] 容器编排启动失败，请确认 Docker Desktop 处于运行状态。
  pause
  exit /b 1
)

echo.
echo [2/2] 全栈服务已成功拉起！
echo   - 平台 Web 访问地址 : http://localhost:5173
echo   - 后端 Swagger 文档 : http://localhost:8080/swagger-ui.html
echo   - 预置体验账号      : 登录页支持一键点击填入 [管理员 / 张老师 / 李老师 / 学生] 账号
echo ============================================================================
start "" "http://localhost:5173"
pause
