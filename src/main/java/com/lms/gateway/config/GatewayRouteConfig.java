package com.lms.gateway.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.cloud.gateway.route.RouteLocator;
import org.springframework.cloud.gateway.route.builder.RouteLocatorBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Duration;

@Configuration
@ConditionalOnProperty(name = "spring.cloud.gateway.routes.use-dsl", havingValue = "true")
public class GatewayRouteConfig {

    private static final String GATEWAY_FORWARDED_HEADER = "X-Gateway-Forwarded";
    private static final String GATEWAY_FORWARDED_VALUE = "lms-api-gateway";

    @Value("${AUTH_SERVICE_URL:http://localhost:8081}")
    private String authServiceUrl;

    @Value("${COURSE_SERVICE_URL:http://localhost:8082}")
    private String courseServiceUrl;

    @Value("${ENROLLMENT_SERVICE_URL:http://localhost:8083}")
    private String enrollmentServiceUrl;

    @Value("${ASSESSMENT_SERVICE_URL:http://localhost:8084}")
    private String assessmentServiceUrl;

    @Value("${COMMUNITY_SERVICE_URL:http://localhost:8085}")
    private String communityServiceUrl;

    @Value("${NOTIFICATION_SERVICE_URL:http://localhost:8086}")
    private String notificationServiceUrl;

    @Bean
    public RouteLocator customRouteLocator(RouteLocatorBuilder builder) {
        return builder.routes()
            // -------------------------------------------------------------------
            // ROUTE 1: Community Service - Course Reviews (Order: 1)
            // -------------------------------------------------------------------
            .route("community-course-reviews-route", r -> r
                .order(1)
                .path("/api/v1/courses/{courseId}/reviews/**")
                .filters(f -> f.addRequestHeader(GATEWAY_FORWARDED_HEADER, GATEWAY_FORWARDED_VALUE)
                               .preserveHostHeader())
                .metadata("response-timeout", Duration.ofSeconds(5))
                .uri(communityServiceUrl))

            // -------------------------------------------------------------------
            // ROUTE 2: Community Service - Course Announcements (Order: 2)
            // -------------------------------------------------------------------
            .route("community-course-announcements-route", r -> r
                .order(2)
                .path("/api/v1/courses/{courseId}/announcements/**")
                .filters(f -> f.addRequestHeader(GATEWAY_FORWARDED_HEADER, GATEWAY_FORWARDED_VALUE)
                               .preserveHostHeader())
                .metadata("response-timeout", Duration.ofSeconds(5))
                .uri(communityServiceUrl))

            // -------------------------------------------------------------------
            // ROUTE 3: Community Service - Lesson Q&A Discussions (Order: 3)
            // -------------------------------------------------------------------
            .route("community-lesson-qa-route", r -> r
                .order(3)
                .path("/api/v1/lessons/{lessonId}/qa/**",
                      "/api/v1/qa/**",
                      "/api/v1/instructor/qa/**")
                .filters(f -> f.addRequestHeader(GATEWAY_FORWARDED_HEADER, GATEWAY_FORWARDED_VALUE)
                               .preserveHostHeader())
                .metadata("response-timeout", Duration.ofSeconds(5))
                .uri(communityServiceUrl))

            // -------------------------------------------------------------------
            // ROUTE 4: Community Service - General Discussions & Forum (Order: 4)
            // -------------------------------------------------------------------
            .route("community-forum-route", r -> r
                .order(4)
                .path("/api/v1/community/**", "/api/v1/discussions/**")
                .filters(f -> f.addRequestHeader(GATEWAY_FORWARDED_HEADER, GATEWAY_FORWARDED_VALUE)
                               .preserveHostHeader())
                .metadata("response-timeout", Duration.ofSeconds(5))
                .uri(communityServiceUrl))

            // -------------------------------------------------------------------
            // ROUTE 5: Enrollment Service - Course Contract Route (Order: 5)
            // -------------------------------------------------------------------
            .route("enrollment-courses-contract-route", r -> r
                .order(5)
                .path("/api/v1/courses/{courseId}/enroll",
                      "/api/v1/courses/{courseId}/enrollment-status",
                      "/api/v1/courses/{courseId}/progress",
                      "/api/v1/courses/lessons/**",
                      "/api/v1/courses/progress/sync")
                .filters(f -> f.addRequestHeader(GATEWAY_FORWARDED_HEADER, GATEWAY_FORWARDED_VALUE)
                               .preserveHostHeader())
                .metadata("response-timeout", Duration.ofSeconds(5))
                .uri(enrollmentServiceUrl))

            // -------------------------------------------------------------------
            // ROUTE 6: Enrollment Service - Me Contract Route (Order: 6)
            // -------------------------------------------------------------------
            .route("enrollment-me-contract-route", r -> r
                .order(6)
                .path("/api/v1/me/enrollments", "/api/v1/me/enrollments/**", "/api/v1/me/notes", "/api/v1/me/notes/**")
                .filters(f -> f.addRequestHeader(GATEWAY_FORWARDED_HEADER, GATEWAY_FORWARDED_VALUE)
                               .preserveHostHeader())
                .metadata("response-timeout", Duration.ofSeconds(5))
                .uri(enrollmentServiceUrl))

            // -------------------------------------------------------------------
            // ROUTE 7: Assessment Service - Instructor Contract Route (Order: 7)
            // -------------------------------------------------------------------
            .route("assessment-instructor-contract-route", r -> r
                .order(7)
                .path("/api/v1/instructor/question-banks/**",
                      "/api/v1/instructor/questions/**",
                      "/api/v1/instructor/quizzes/**")
                .filters(f -> f.addRequestHeader(GATEWAY_FORWARDED_HEADER, GATEWAY_FORWARDED_VALUE)
                               .preserveHostHeader())
                .metadata("response-timeout", Duration.ofSeconds(5))
                .uri(assessmentServiceUrl))

            // -------------------------------------------------------------------
            // ROUTE 8: Auth & Identity Service (Order: 10)
            // -------------------------------------------------------------------
            .route("auth-service-route", r -> r
                .order(10)
                .path("/api/v1/auth/**", "/api/v1/users/**", "/api/v1/user/**", "/api/v1/me/**",
                      "/api/v1/admin/users/**", "/api/v1/admin/audit-logs/**",
                      "/api/v1/admin/*/roles/**", "/api/v1/admin/*/status/**", "/api/v1/admin/delete/**")
                .filters(f -> f.addRequestHeader(GATEWAY_FORWARDED_HEADER, GATEWAY_FORWARDED_VALUE)
                               .preserveHostHeader())
                .metadata("response-timeout", Duration.ofSeconds(5))
                .uri(authServiceUrl))

            // -------------------------------------------------------------------
            // ROUTE 9: Course & Content Service (Order: 20)
            // -------------------------------------------------------------------
            .route("course-service-route", r -> r
                .order(20)
                .path("/api/v1/courses/**", "/api/v1/categories/**",
                      "/api/v1/instructor/courses/**", "/api/v1/instructor/chapters/**",
                      "/api/v1/instructor/lessons/**", "/api/v1/instructor/attachments/**",
                      "/api/v1/admin/courses/**", "/api/v1/admin/categories/**")
                .filters(f -> f.addRequestHeader(GATEWAY_FORWARDED_HEADER, GATEWAY_FORWARDED_VALUE)
                               .preserveHostHeader())
                .metadata("response-timeout", Duration.ofSeconds(8))
                .uri(courseServiceUrl))

            // -------------------------------------------------------------------
            // ROUTE 10: Enrollment & Progress Service (Order: 30)
            // -------------------------------------------------------------------
            .route("enrollment-service-route", r -> r
                .order(30)
                .path("/api/v1/enrollments/**", "/api/v1/lessons/**",
                      "/api/v1/certificates/**", "/api/v1/progress/**")
                .filters(f -> f.addRequestHeader(GATEWAY_FORWARDED_HEADER, GATEWAY_FORWARDED_VALUE)
                               .preserveHostHeader())
                .metadata("response-timeout", Duration.ofSeconds(5))
                .uri(enrollmentServiceUrl))

            // -------------------------------------------------------------------
            // ROUTE 11: Assessment Service (Order: 40)
            // -------------------------------------------------------------------
            .route("assessment-service-route", r -> r
                .order(40)
                .path("/api/v1/quizzes/**", "/api/v1/assessments/**")
                .filters(f -> f.addRequestHeader(GATEWAY_FORWARDED_HEADER, GATEWAY_FORWARDED_VALUE)
                               .preserveHostHeader())
                .metadata("response-timeout", Duration.ofSeconds(5))
                .uri(assessmentServiceUrl))

            // -------------------------------------------------------------------
            // ROUTE 12: Notification Service (Order: 50)
            // -------------------------------------------------------------------
            .route("notification-service-route", r -> r
                .order(50)
                .path("/api/v1/notifications/**")
                .filters(f -> f.addRequestHeader(GATEWAY_FORWARDED_HEADER, GATEWAY_FORWARDED_VALUE)
                               .preserveHostHeader())
                .metadata("response-timeout", Duration.ofSeconds(5))
                .uri(notificationServiceUrl))
            .build();
    }
}
