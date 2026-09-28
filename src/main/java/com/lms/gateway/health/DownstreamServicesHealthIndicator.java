package com.lms.gateway.health;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.actuate.health.Health;
import org.springframework.boot.actuate.health.ReactiveHealthIndicator;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.time.Duration;
import java.util.Map;

@Component
public class DownstreamServicesHealthIndicator implements ReactiveHealthIndicator {

    private final WebClient webClient;

    @Value("${AUTH_SERVICE_URL:http://auth-service:8081}")
    private String authUrl;

    @Value("${COURSE_SERVICE_URL:http://course-service:8082}")
    private String courseUrl;

    @Value("${ENROLLMENT_SERVICE_URL:http://enrollment-service:8083}")
    private String enrollmentUrl;

    @Value("${ASSESSMENT_SERVICE_URL:http://assessment-service:8084}")
    private String assessmentUrl;

    @Value("${COMMUNITY_SERVICE_URL:http://community-service:8085}")
    private String communityUrl;

    @Value("${NOTIFICATION_SERVICE_URL:http://notification-service:8086}")
    private String notificationUrl;

    public DownstreamServicesHealthIndicator(WebClient.Builder webClientBuilder) {
        this.webClient = webClientBuilder.build();
    }

    @Override
    public Mono<Health> health() {
        Map<String, String> services = Map.of(
            "auth-service", authUrl,
            "course-service", courseUrl,
            "enrollment-service", enrollmentUrl,
            "assessment-service", assessmentUrl,
            "community-service", communityUrl,
            "notification-service", notificationUrl
        );

        return Flux.fromIterable(services.entrySet())
            .flatMap(entry -> pingService(entry.getKey(), entry.getValue()))
            .collectMap(ServicePingResult::serviceName, ServicePingResult::status)
            .map(results -> {
                boolean allUp = results.values().stream().allMatch("UP"::equals);
                Health.Builder builder = allUp ? Health.up() : Health.down();
                builder.withDetail("downstreamServices", results);
                return builder.build();
            })
            .onErrorResume(ex -> Mono.just(Health.down(ex).build()));
    }

    private Mono<ServicePingResult> pingService(String name, String baseUrl) {
        return webClient.get()
            .uri(baseUrl + "/actuator/health")
            .retrieve()
            .toBodilessEntity()
            .timeout(Duration.ofMillis(1500))
            .map(res -> new ServicePingResult(name, res.getStatusCode().is2xxSuccessful() ? "UP" : "DEGRADED"))
            .onErrorReturn(new ServicePingResult(name, "DOWN"));
    }

    private record ServicePingResult(String serviceName, String status) {}
}
