# 部署站定制后端镜像：官方基础镜像 + 自构建 jar（含 argon2 密码哈希等 hunau 定制）
# 构建（在 hoj-springboot 目录下）：
#   bash deploy/build.sh
# 基础镜像选择官方 himitzh/hoj_backend（自带 JDK8 与启动入口），只替换 /app.jar
FROM himitzh/hoj_backend:latest
COPY hoj-backend-4.6.jar /app.jar
