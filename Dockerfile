# ==============================================================================
# STAGE 1: Build Application
# ==============================================================================
FROM maven:3.9.8-eclipse-temurin-21-alpine AS builder
WORKDIR /workspace

# Copy cấu hình Maven và mã nguồn
COPY pom.xml .
COPY src src

# Biên dịch ứng dụng và đóng gói file JAR
RUN mvn clean package -DskipTests -B

# ==============================================================================
# STAGE 2: Minimal Production Runtime
# ==============================================================================
FROM eclipse-temurin:21-jre-alpine AS runtime
WORKDIR /app

# Cài đặt wget, curl và dumb-init phục vụ healthcheck và quản lý tín hiệu POSIX
RUN apk add --no-cache wget curl dumb-init

# Tạo user và group riêng biệt, không chạy dưới quyền root (Bảo mật container)
RUN addgroup -g 10001 -S spring && \
    adduser -u 10001 -S spring -G spring

# Copy file JAR ứng dụng từ builder stage
COPY --from=builder --chown=spring:spring /workspace/target/api-gateway-*.jar ./app.jar

USER spring:spring

EXPOSE 8080

# Cấu hình Healthcheck qua endpoint /ping siêu nhẹ (< 1ms)
HEALTHCHECK --interval=15s --timeout=3s --start-period=20s --retries=3 \
  CMD wget --no-verbose --tries=1 --spider http://localhost:8080/ping || exit 1

# Khởi chạy ứng dụng qua java -jar với JVM Container Tuning
ENTRYPOINT ["/usr/bin/dumb-init", "--", "java", \
  "-XX:+UseContainerSupport", \
  "-XX:MaxRAMPercentage=75.0", \
  "-XX:+ExitOnOutOfMemoryError", \
  "-Djava.security.egd=file:/dev/./urandom", \
  "-jar", "app.jar"]
