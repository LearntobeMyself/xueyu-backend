FROM eclipse-temurin:21-jre-alpine
WORKDIR /app

RUN addgroup -S xueyu && adduser -S xueyu -G xueyu

COPY xueyu-0.0.1-SNAPSHOT.jar app.jar

# 内置默认头像，同时作为运行时头像上传目录（/api/uploads/** 静态访问）
COPY uploads/ /app/uploads/

RUN chown -R xueyu:xueyu /app

EXPOSE 8080

USER xueyu

HEALTHCHECK --interval=30s --timeout=10s --start-period=60s --retries=5 \
  CMD wget --no-verbose --tries=1 --spider http://localhost:8080/api/actuator/health || exit 1

ENTRYPOINT ["java", "-jar", "-Djava.security.egd=file:/dev/./urandom", "app.jar"]
