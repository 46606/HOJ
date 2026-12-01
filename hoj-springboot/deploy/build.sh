#!/usr/bin/env bash
# 一键构建部署站后端镜像（源码 -> jar -> docker 镜像）
# 用法: bash deploy/build.sh [tag]   默认 tag: hoj-backend:4.6-hunau-slim
set -euo pipefail
cd "$(dirname "$0")/.."
TAG="${1:-hoj-backend:4.6-hunau-slim}"

# 1. Maven 打包（跳过测试）
if command -v mvn >/dev/null 2>&1; then MVN=mvn; else MVN=/home/ub/acm/hoj/tools/maven/bin/mvn; fi
export JAVA_HOME="${JAVA_HOME:-/home/ub/acm/hoj/tools/jdk8}"
"$MVN" -s /home/ub/acm/hoj/tools/settings.xml -q -DskipTests -pl DataBackup -am package

# 2. 组装构建上下文（Dockerfile 需要相对路径 rootfs/ 与 jar），再构建镜像
CTX=deploy/.buildctx
rm -rf "$CTX" && mkdir -p "$CTX"
cp -r deploy/rootfs "$CTX/rootfs"
cp DataBackup/target/hoj-backend-4.6.jar "$CTX/"
docker build -f deploy/Dockerfile -t "$TAG" "$CTX"
rm -rf "$CTX"
echo "完成: $TAG"
docker images --format '{{.Repository}}:{{.Tag}}  {{.Size}}  {{.CreatedSince}}' | grep -E "^hoj-backend|^himitzh/hoj_backend|^eclipse-temurin"
