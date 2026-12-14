package com.lms.gateway.controller;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.time.Duration;
import java.time.Instant;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Endpoint WebFlux tại Gateway trả về trạng thái sống và độ trễ đo trực tiếp của từng microservice.
 */
@RestController
public class GatewayServicesSummaryController {

    private final WebClient webClient;

    @Value("${AUTH_SERVICE_URL:http://localhost:8081}")
    private String authUrl;

    @Value("${COURSE_SERVICE_URL:http://localhost:8082}")
    private String courseUrl;

    @Value("${ENROLLMENT_SERVICE_URL:http://localhost:8083}")
    private String enrollmentUrl;

    @Value("${ASSESSMENT_SERVICE_URL:http://localhost:8084}")
    private String assessmentUrl;

    @Value("${COMMUNITY_SERVICE_URL:http://localhost:8085}")
    private String communityUrl;

    @Value("${NOTIFICATION_SERVICE_URL:http://localhost:8086}")
    private String notificationUrl;

    @Value("${RECOMMENDATION_SERVICE_URL:http://localhost:8087}")
    private String recommendationUrl;

    public GatewayServicesSummaryController(WebClient.Builder webClientBuilder) {
        this.webClient = webClientBuilder.build();
    }

    private record ServiceTarget(
            int order,
            String key,
            String name,
            String port,
            String baseUrl,
            String healthPath,
            String stack,
            boolean optional
    ) {}

    @GetMapping("/actuator/services-summary")
    public Mono<ResponseEntity<Map<String, Object>>> getServicesSummary() {
        List<ServiceTarget> targets = List.of(
                new ServiceTarget(1, "auth-service", "Xác Thực & Người Dùng", ":8081", authUrl, "/actuator/health", "Java 21 • Spring Boot 3.3 • PostgreSQL 16 • Redis 7", false),
                new ServiceTarget(2, "course-service", "Khóa Học & Nội Dung", ":8082", courseUrl, "/actuator/health", "Java 21 • Spring Boot 3.3 • PostgreSQL 16 • MinIO S3", false),
                new ServiceTarget(3, "enrollment-service", "Ghi Danh & Tiến Độ", ":8083", enrollmentUrl, "/actuator/health", "Java 21 • Spring Boot 3.3 • PostgreSQL 16 • Redis Mutex • RabbitMQ", false),
                new ServiceTarget(4, "assessment-service", "Kiểm Tra & Đánh Giá", ":8084", assessmentUrl, "/actuator/health", "Java 21 • Spring Boot 3.3 • PostgreSQL 16 • RabbitMQ", false),
                new ServiceTarget(5, "community-service", "Cộng Đồng & Thảo Luận", ":8085", communityUrl, "/actuator/health", "Java 21 • Spring Boot 3.3 • PostgreSQL 16 • RabbitMQ", false),
                new ServiceTarget(6, "notification-service", "Thông Báo & Email", ":8086", notificationUrl, "/actuator/health", "Java 21 • Spring Boot 3.3 • PostgreSQL 16 • RabbitMQ • Mailpit SMTP", false),
                new ServiceTarget(7, "recommendation-service", "Gợi Ý Khóa Học AI", ":8087", recommendationUrl, "/health", "Python 3.12 • FastAPI • TF-IDF + Implicit ALS", true)
        );

        return Flux.fromIterable(targets)
                .flatMap(this::probeService)
                .collectList()
                .map(results -> {
                    List<Map<String, Object>> sorted = results.stream()
                            .sorted(Comparator.comparingInt(m -> (Integer) m.get("order")))
                            .map(m -> {
                                Map<String, Object> clean = new LinkedHashMap<>(m);
                                clean.remove("order");
                                return clean;
                            })
                            .toList();

                    long coreTotal = targets.stream().filter(t -> !t.optional()).count();
                    long coreUp = results.stream()
                            .filter(r -> !Boolean.TRUE.equals(r.get("optional")) && "UP".equals(r.get("status")))
                            .count();

                    Map<String, Object> payload = new LinkedHashMap<>();
                    payload.put("gatewayStatus", coreUp == coreTotal ? "UP" : (coreUp > 0 ? "DEGRADED" : "DOWN"));
                    payload.put("healthyCoreCount", coreUp);
                    payload.put("totalCoreServices", coreTotal);
                    payload.put("checkedAt", Instant.now().toString());
                    payload.put("services", sorted);
                    return ResponseEntity.ok(payload);
                });
    }

    private Mono<Map<String, Object>> probeService(ServiceTarget target) {
        long startNanos = System.nanoTime();
        return webClient.get()
                .uri(target.baseUrl() + target.healthPath())
                .retrieve()
                .toBodilessEntity()
                .timeout(Duration.ofMillis(1800))
                .map(res -> {
                    long latencyMs = Math.max(1L, (System.nanoTime() - startNanos) / 1_000_000L);
                    String status = res.getStatusCode().is2xxSuccessful() ? "UP" : "DEGRADED";
                    return buildResult(target, status, latencyMs);
                })
                .onErrorResume(ex -> {
                    long latencyMs = Math.max(1L, (System.nanoTime() - startNanos) / 1_000_000L);
                    return Mono.just(buildResult(target, "DOWN", latencyMs));
                });
    }

    private Map<String, Object> buildResult(ServiceTarget target, String status, long latencyMs) {
        Map<String, Object> item = new LinkedHashMap<>();
        item.put("order", target.order());
        item.put("serviceKey", target.key());
        item.put("name", target.name());
        item.put("port", target.port());
        item.put("status", status);
        item.put("latencyMs", "UP".equals(status) ? latencyMs : null);
        item.put("stack", target.stack());
        item.put("optional", target.optional());
        return item;
    }
}
