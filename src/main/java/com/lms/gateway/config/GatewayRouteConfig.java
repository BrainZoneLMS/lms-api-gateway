package com.lms.gateway.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.gateway.route.RouteLocator;
import org.springframework.cloud.gateway.route.builder.RouteLocatorBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Duration;

@Configuration
public class GatewayRouteConfig {

    @Value("${AUTH_SERVICE_URL:http://auth-service:8081}")
    private String authServiceUrl;

    @Value("${COURSE_SERVICE_URL:http://course-service:8082}")
    private String courseServiceUrl;

    @Value("${ENROLLMENT_SERVICE_URL:http://enrollment-service:8083}")
    private String enrollmentServiceUrl;

    @Value("${ASSESSMENT_SERVICE_URL:http://assessment-service:8084}")
    private String assessmentServiceUrl;

    @Value("${COMMUNITY_SERVICE_URL:http://community-service:8085}")
    private String communityServiceUrl;

    @Value("${NOTIFICATION_SERVICE_URL:http://notification-service:8086}")
    private String notificationServiceUrl;

    @Bean
    public RouteLocator customRouteLocator(RouteLocatorBuilder builder) {
        return builder.routes()
            // 1. Community Service Sub-routes (High Priority: Order 1, 2, 3)
            .route("community-reviews-dsl", r -> r
                .order(1)
                .path("/api/v1/courses/*/reviews/**", "/api/v1/courses/{id}/reviews/**")
                .metadata("response-timeout", Duration.ofSeconds(5))
                .uri(communityServiceUrl))
            
            .route("community-announcements-dsl", r -> r
                .order(2)
                .path("/api/v1/courses/*/announcements/**", "/api/v1/courses/{id}/announcements/**")
                .metadata("response-timeout", Duration.ofSeconds(5))
                .uri(communityServiceUrl))

            .route("community-qa-dsl", r -> r
                .order(3)
                .path("/api/v1/lessons/*/qa/**", "/api/v1/lessons/{id}/qa/**")
                .metadata("response-timeout", Duration.ofSeconds(5))
                .uri(communityServiceUrl))

            // 2. Auth Service (Order: 10)
            .route("auth-service-dsl", r -> r
                .order(10)
                .path("/api/v1/auth/**", "/api/v1/users/**", "/api/v1/admin/users/**", "/api/v1/admin/audit-logs/**")
                .metadata("response-timeout", Duration.ofSeconds(5))
                .uri(authServiceUrl))

            // 3. Course Service (Order: 20)
            .route("course-service-dsl", r -> r
                .order(20)
                .path("/api/v1/courses/**", "/api/v1/categories/**", "/api/v1/instructor/courses/**", 
                      "/api/v1/admin/courses/**", "/api/v1/admin/categories/**")
                .metadata("response-timeout", Duration.ofSeconds(8))
                .uri(courseServiceUrl))

            // 4. Enrollment Service (Order: 30)
            .route("enrollment-service-dsl", r -> r
                .order(30)
                .path("/api/v1/enrollments/**", "/api/v1/me/enrollments/**", "/api/v1/lessons/**", 
                      "/api/v1/certificates/**", "/api/v1/progress/**")
                .metadata("response-timeout", Duration.ofSeconds(5))
                .uri(enrollmentServiceUrl))

            // 5. Assessment Service (Order: 40)
            .route("assessment-service-dsl", r -> r
                .order(40)
                .path("/api/v1/quizzes/**", "/api/v1/instructor/quizzes/**", "/api/v1/instructor/questions/**")
                .metadata("response-timeout", Duration.ofSeconds(5))
                .uri(assessmentServiceUrl))

            // 6. Notification Service (Order: 50)
            .route("notification-service-dsl", r -> r
                .order(50)
                .path("/api/v1/notifications/**")
                .metadata("response-timeout", Duration.ofSeconds(5))
                .uri(notificationServiceUrl))
            .build();
    }
}
