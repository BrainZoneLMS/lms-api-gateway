package com.lms.gateway;

import com.github.tomakehurst.wiremock.WireMockServer;
import com.github.tomakehurst.wiremock.client.WireMock;
import com.github.tomakehurst.wiremock.core.WireMockConfiguration;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.reactive.AutoConfigureWebTestClient;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.reactive.server.WebTestClient;

import static com.github.tomakehurst.wiremock.client.WireMock.*;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureWebTestClient
@ActiveProfiles("test")
class RoutePredicatesTest {

    @LocalServerPort
    private int port;

    @Autowired
    private WebTestClient webTestClient;

    @org.junit.jupiter.api.BeforeEach
    void setUp() {
        this.webTestClient = webTestClient.mutate()
            .baseUrl("http://localhost:" + port)
            .defaultHeader("Host", "localhost:" + port)
            .build();
    }

    private static WireMockServer wireMockServer;

    @BeforeAll
    static void startWireMock() {
        wireMockServer = new WireMockServer(WireMockConfiguration.wireMockConfig().dynamicPort());
        wireMockServer.start();
        WireMock.configureFor("localhost", wireMockServer.port());

        // Mock response cho ping các dịch vụ
        stubFor(get(urlEqualTo("/api/v1/auth/ping")).willReturn(ok("AUTH_PONG")));
        stubFor(get(urlEqualTo("/api/v1/user/me")).willReturn(ok("USER_ME_PONG")));
        stubFor(get(urlEqualTo("/api/v1/courses/ping")).willReturn(ok("COURSE_PONG")));
        stubFor(get(urlEqualTo("/api/v1/instructor/chapters/ping")).willReturn(ok("COURSE_CHAPTER_PONG")));
        stubFor(get(urlEqualTo("/api/v1/enrollments/ping")).willReturn(ok("ENROLLMENT_PONG")));
        stubFor(get(urlEqualTo("/api/v1/quizzes/ping")).willReturn(ok("ASSESSMENT_PONG")));
        stubFor(get(urlEqualTo("/api/v1/assessments/ping")).willReturn(ok("ASSESSMENT_PING_PONG")));
        stubFor(get(urlEqualTo("/api/v1/courses/1/reviews/ping")).willReturn(ok("COMMUNITY_PONG")));
        stubFor(get(urlEqualTo("/api/v1/community/ping")).willReturn(ok("COMMUNITY_FORUM_PONG")));
        stubFor(post(urlEqualTo("/api/v1/qa/threads/f1d73e4a-335f-47ca-b3a4-1376c98918d8/answers"))
            .willReturn(ok("QA_ANSWER_CREATED")));
        stubFor(patch(urlEqualTo("/api/v1/instructor/qa/threads/f1d73e4a-335f-47ca-b3a4-1376c98918d8/pin"))
            .willReturn(ok("QA_THREAD_PINNED")));
        stubFor(get(urlEqualTo("/api/v1/notifications/ping")).willReturn(ok("NOTIFICATION_PONG")));
        stubFor(get(urlEqualTo("/actuator/health")).willReturn(okJson("{\"status\":\"UP\"}")));
    }

    @AfterAll
    static void stopWireMock() {
        if (wireMockServer != null) {
            wireMockServer.stop();
        }
    }

    @DynamicPropertySource
    static void configureProperties(DynamicPropertyRegistry registry) {
        registry.add("AUTH_SERVICE_URL", () -> "http://localhost:" + wireMockServer.port());
        registry.add("COURSE_SERVICE_URL", () -> "http://localhost:" + wireMockServer.port());
        registry.add("ENROLLMENT_SERVICE_URL", () -> "http://localhost:" + wireMockServer.port());
        registry.add("ASSESSMENT_SERVICE_URL", () -> "http://localhost:" + wireMockServer.port());
        registry.add("COMMUNITY_SERVICE_URL", () -> "http://localhost:" + wireMockServer.port());
        registry.add("NOTIFICATION_SERVICE_URL", () -> "http://localhost:" + wireMockServer.port());
    }

    @Test
    @DisplayName("Forward chính xác request /api/v1/auth/ping")
    void testAuthRoute() {
        webTestClient.get().uri("/api/v1/auth/ping")
            .exchange()
            .expectStatus().isOk()
            .expectBody(String.class).isEqualTo("AUTH_PONG");
    }

    @Test
    @DisplayName("Forward chính xác request /api/v1/user/me tới Auth Service")
    void testAuthUserMeRoute() {
        webTestClient.get().uri("/api/v1/user/me")
            .exchange()
            .expectStatus().isOk()
            .expectBody(String.class).isEqualTo("USER_ME_PONG");
    }

    @Test
    @DisplayName("Forward chính xác request /api/v1/community/ping tới Community Service")
    void testCommunityForumRoute() {
        webTestClient.get().uri("/api/v1/community/ping")
            .exchange()
            .expectStatus().isOk()
            .expectBody(String.class).isEqualTo("COMMUNITY_FORUM_PONG");
    }

    @Test
    @DisplayName("Forward chính xác request POST /api/v1/qa/threads/{threadId}/answers tới Community Service")
    void testCommunityQaAnswerRoute() {
        webTestClient.post().uri("/api/v1/qa/threads/f1d73e4a-335f-47ca-b3a4-1376c98918d8/answers")
            .exchange()
            .expectStatus().isOk()
            .expectBody(String.class).isEqualTo("QA_ANSWER_CREATED");

        verify(postRequestedFor(urlEqualTo("/api/v1/qa/threads/f1d73e4a-335f-47ca-b3a4-1376c98918d8/answers"))
            .withHeader("X-Gateway-Forwarded", equalTo("lms-api-gateway")));
    }

    @Test
    @DisplayName("Forward chính xác request PATCH /api/v1/instructor/qa/threads/{threadId}/pin tới Community Service")
    void testCommunityInstructorQaRoute() {
        webTestClient.patch().uri("/api/v1/instructor/qa/threads/f1d73e4a-335f-47ca-b3a4-1376c98918d8/pin")
            .exchange()
            .expectStatus().isOk()
            .expectBody(String.class).isEqualTo("QA_THREAD_PINNED");

        verify(patchRequestedFor(urlEqualTo("/api/v1/instructor/qa/threads/f1d73e4a-335f-47ca-b3a4-1376c98918d8/pin"))
            .withHeader("X-Gateway-Forwarded", equalTo("lms-api-gateway")));
    }

    @Test
    @DisplayName("Forward chính xác request /api/v1/assessments/ping tới Assessment Service")
    void testAssessmentPingRoute() {
        webTestClient.get().uri("/api/v1/assessments/ping")
            .exchange()
            .expectStatus().isOk()
            .expectBody(String.class).isEqualTo("ASSESSMENT_PING_PONG");
    }

    @Test
    @DisplayName("Forward chính xác request /api/v1/instructor/chapters/ping tới Course Service")
    void testInstructorChapterRoute() {
        webTestClient.get().uri("/api/v1/instructor/chapters/ping")
            .exchange()
            .expectStatus().isOk()
            .expectBody(String.class).isEqualTo("COURSE_CHAPTER_PONG");
    }

    @Test
    @DisplayName("Forward chính xác request /api/v1/courses/1/reviews/ping tới Community Service")
    void testCommunityReviewRoutePriority() {
        webTestClient.get().uri("/api/v1/courses/1/reviews/ping")
            .exchange()
            .expectStatus().isOk()
            .expectBody(String.class).isEqualTo("COMMUNITY_PONG");
    }

    @Test
    @DisplayName("Chặn đứng truy cập /internal/** với mã lỗi 403 Forbidden")
    void testBlockInternalRoute() {
        webTestClient.get().uri("/internal/courses/123/structure")
            .exchange()
            .expectStatus().isForbidden()
            .expectHeader().contentType("application/problem+json")
            .expectBody()
            .jsonPath("$.status").isEqualTo(403)
            .jsonPath("$.title").isEqualTo("Access Denied");
    }

    @Test
    @DisplayName("Xử lý thành công CORS Preflight OPTIONS Request")
    void testCorsPreflight() {
        webTestClient.options().uri("http://localhost:" + port + "/api/v1/courses/ping")
            .header("Origin", "http://localhost:3000")
            .header("Access-Control-Request-Method", "GET")
            .exchange()
            .expectStatus().isOk()
            .expectHeader().valueEquals("Access-Control-Allow-Origin", "http://localhost:3000")
            .expectHeader().valueEquals("Access-Control-Allow-Credentials", "true");
    }

    @Test
    @DisplayName("Kiểm tra liveness endpoint /ping của Gateway")
    void testGatewayPing() {
        webTestClient.get().uri("/ping")
            .exchange()
            .expectStatus().isOk()
            .expectBody()
            .jsonPath("$.service").isEqualTo("lms-api-gateway")
            .jsonPath("$.status").isEqualTo("PONG");
    }

    @Test
    @DisplayName("Kiểm tra endpoint /actuator/gateway/routes trả về đúng 12 routes chuẩn theo contract application.yml")
    void testActuatorGatewayRoutes() {
        webTestClient.get().uri("/actuator/gateway/routes")
            .exchange()
            .expectStatus().isOk()
            .expectBody()
            .jsonPath("$.length()").isEqualTo(12)
            .jsonPath("$[?(@.route_id == 'community-course-reviews-route')]").exists()
            .jsonPath("$[?(@.route_id == 'community-course-announcements-route')]").exists()
            .jsonPath("$[?(@.route_id == 'community-lesson-qa-route')]").exists()
            .jsonPath("$[?(@.route_id == 'community-forum-route')]").exists()
            .jsonPath("$[?(@.route_id == 'enrollment-courses-contract-route')]").exists()
            .jsonPath("$[?(@.route_id == 'enrollment-me-contract-route')]").exists()
            .jsonPath("$[?(@.route_id == 'assessment-instructor-contract-route')]").exists()
            .jsonPath("$[?(@.route_id == 'auth-service-route')]").exists()
            .jsonPath("$[?(@.route_id == 'course-service-route')]").exists()
            .jsonPath("$[?(@.route_id == 'enrollment-service-route')]").exists()
            .jsonPath("$[?(@.route_id == 'assessment-service-route')]").exists()
            .jsonPath("$[?(@.route_id == 'notification-service-route')]").exists()
            .jsonPath("$[?(@.route_id =~ /.*-dsl/)]").doesNotExist();
    }
}
