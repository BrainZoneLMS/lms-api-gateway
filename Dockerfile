# ==============================================================================
# STAGE 1: Build Application & Extract Dependencies
# ==============================================================================
FROM maven:3.9.8-eclipse-temurin-21-alpine AS builder
WORKDIR /workspace

# Tận dụng Docker layer cache cho Maven dependencies
COPY pom.xml .
RUN mvn dependency:go-offline -B

# Copy toàn bộ mã nguồn và biên dịch ứng dụng
COPY src src
RUN mvn clean package -DskipTests -B

# Trích xuất dependencies và application jar theo chuẩn Spring Boot 3.3+
RUN java -Djarmode=tools -jar target/*.jar extract --destination extracted

# ==============================================================================
# STAGE 2: Minimal Production Runtime
# ==============================================================================
FROM eclipse-temurin:21-jre-alpine AS runtime
WORKDIR /app

# Cài đặt wget và dumb-init phục vụ healthcheck và quản lý tín hiệu POSIX
RUN apk add --no-cache wget dumb-init

# Tạo user và group riêng biệt, không chạy dưới quyền root
RUN addgroup -g 10001 -S spring && \
    adduser -u 10001 -S spring -G spring

# Copy dependencies và application jar từ builder stage (tối ưu Docker caching)
COPY --from=builder --chown=spring:spring /workspace/extracted/lib/ ./lib/
COPY --from=builder --chown=spring:spring /workspace/extracted/*.jar ./app.jar

USER spring:spring

EXPOSE 8080

# Cấu hình Healthcheck định kỳ 15 giây
HEALTHCHECK --interval=15s --timeout=3s --start-period=20s --retries=3 \
  CMD wget --no-verbose --tries=1 --spider http://localhost:8080/actuator/health/liveness || exit 1

# Khởi chạy ứng dụng qua java -jar với JVM Container Tuning
ENTRYPOINT ["/usr/bin/dumb-init", "--", "java", \
  "-XX:+UseContainerSupport", \
  "-XX:MaxRAMPercentage=75.0", \
  "-XX:+ExitOnOutOfMemoryError", \
  "-Djava.security.egd=file:/dev/./urandom", \
  "-jar", "app.jar"]
