# 部署站后端镜像（净基底版）：不再依赖官方 himitzh/hoj_backend
#
# 官方镜像实测含 261MB 未使用的 JDK17 与 125MB 旧 jar，且我们自维护全部源码，
# 故直接基于 Eclipse Temurin JRE8 重建：glibc 2.31（与官方 Debian11 运行环境同代，
# jna/argon2 原生库兼容），体积小 ~450MB。
#
# 构建：bash deploy/build.sh（脚本会准备构建上下文：本文件 + rootfs 脚本 + 打好的 jar）
FROM eclipse-temurin:8-jre-focal

RUN apt-get update \
    && apt-get install -y --no-install-recommends curl tzdata \
    && ln -snf /usr/share/zoneinfo/Asia/Shanghai /etc/localtime \
    && echo Asia/Shanghai > /etc/timezone \
    && rm -rf /var/lib/apt/lists/*

# 启动链沿用官方语义：等 nacos 就绪(curl 200) -> java -jar（支持 JAVA_OPTS 环境变量）
COPY rootfs/check_nacos.sh rootfs/run.sh /
COPY hoj-backend-4.6.jar /app.jar

ENV TZ=Asia/Shanghai
EXPOSE 6688
CMD ["bash", "/check_nacos.sh"]
