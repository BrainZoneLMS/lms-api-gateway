---
id: GUIDE-README
type: guide
title: LMS API Gateway — Cửa Ngõ Điều Hướng & Bảo Vệ Tầng Biên Hệ Thống LMS Microservices
status: active
version: 1.0
last_updated: 2026-09-28
relates_to: [DES-005, INDEX, GUIDE-SKILLS]
---

# LMS API Gateway — Spring Cloud Gateway (Reactive Netty)

> **Cửa ngõ Ingress duy nhất (Single Point of Ingress)** tại tầng biên (`lms-edge-net`) của nền tảng Quản lý Học tập Trực tuyến — LMS (Learning Management System). Chịu trách nhiệm tiếp nhận toàn bộ lưu lượng HTTP/HTTPS từ Web Client & Mobile App, thực thi kiểm soát CORS tập trung, chặn đứng các truy cập trái phép vào mạng nội bộ (`/internal/**`), và điều hướng chính xác tới 6 microservices backend qua Reactive Netty EventLoop non-blocking với độ trễ cực thấp.

---

## Mục lục (Table of Contents) {#table-of-contents}

* 1. [Tổng Quan & Bối Cảnh Hệ Thống](#system-overview)
  * 1.1. [Vị trí của API Gateway trong Hệ sinh thái LMS](#gateway-position)
  * 1.2. [Sơ đồ Luồng Lưu Lượng Ingress & Phân Vùng Mạng Zero-Trust](#network-topology)
* 2. [Ma Trận Định Tuyến 6 Microservices (Route Predicates Matrix)](#routing-matrix)
  * 2.1. [Bảng Ma Trận Định Tuyến Tuyến Dịch Vụ](#route-predicates-table)
  * 2.2. [Cơ Chế Thứ Tự Ưu Tiên Tuyến (Route Order Precedence)](#route-order-precedence)
  * 2.3. [Chặn Đứng Tuyệt Đối Tuyến Nội Bộ (/internal/**)](#block-internal-routes)
* 3. [Ngăn Xếp Công Nghệ Chuẩn (Technology Baseline)](#tech-stack)
  * 3.1. [Các Công Nghệ & Thư Viện Cốt Lõi](#core-technologies)
  * 3.2. [Lưu Ý Sống Còn: Phân Biệt WebFlux Reactive vs Spring MVC Servlet](#reactive-vs-mvc-warning)
* 4. [Cấu Trúc Thư Mục Dự Án (Project Structure)](#project-structure)
* 5. [Hướng Dẫn Cài Đặt & Khởi Chạy (Getting Started)](#getting-started)
  * 5.1. [Yêu Cầu Môi Trường Tiên Quyết](#prerequisites)
  * 5.2. [Cấu Hình Môi Trường (Profiles default vs local)](#environment-profiles)
  * 5.3. [Khởi Chạy Trực Tiếp Trên Máy Dev (Local Mode)](#run-local)
  * 5.4. [Đóng Gói & Khởi Chạy Với Docker & Docker Compose](#run-docker)
* 6. [Bảo Mật Tầng Biên & Giám Sát Vận Hành](#security-and-monitoring)
  * 6.1. [Cơ Chế Kiểm Soát CORS Toàn Cục](#cors-management)
  * 6.2. [Giám Sát Sức Khỏe Toàn Sàn (/actuator/health)](#health-monitoring)
* 7. [Kiểm Thử & Tiêu Chí Nghiệm Thu (Acceptance Testing & DoD)](#testing-and-dod)
  * 7.1. [Kịch Bản Đo Kiểm Ping 6 Services Bằng cURL](#curl-scenarios)
  * 7.2. [Ma Trận Nghiệm Thu (Definition of Done)](#acceptance-matrix)
* 8. [Tài Liệu Kỹ Thuật Tham Chiếu](#references)

---

## 1. Tổng Quan & Bối Cảnh Hệ Thống {#system-overview}

### 1.1. Vị trí của API Gateway trong Hệ sinh thái LMS {#gateway-position}

Hệ thống LMS được xây dựng theo kiến trúc Microservices phân tán gồm **6 Bounded Contexts** độc lập:
1. `auth-service` (Port 8081): Quản lý người dùng, đăng ký, đăng nhập JWT/Refresh Token, phân quyền RBAC.
2. `course-service` (Port 8082): Quản lý danh mục, khóa học, chương mục, bài học, quy trình Shadow Draft, MinIO VOD Pre-signed URLs.
3. `enrollment-service` (Port 8083): Ghi danh khóa học, theo dõi tiến độ (ngưỡng 90% thời lượng), Single Active Stream mutex lock, phát hành giấy chứng nhận PDF với UUID bất biến.
4. `assessment-service` (Port 8084): Ngân hàng câu hỏi trắc nghiệm, cấu hình đề thi Quiz, đếm ngược thời gian, xáo trộn câu hỏi/đáp án chống gian lận, tự động chấm điểm.
5. `community-service` (Port 8085): Đánh giá 1-5 sao, hỏi đáp bài giảng (Q&A lồng nhau), bản tin thông báo khóa học.
6. `notification-service` (Port 8086): Trung tâm thông báo in-app và tiêu thụ sự kiện RabbitMQ gửi email bất đồng bộ.

Để bảo vệ toàn bộ 6 dịch vụ này khỏi việc phơi bày cổng ra Internet công cộng, **API Gateway** đóng vai trò là chốt chặn bảo mật biên duy nhất, lắng nghe tại cổng `8080` của mạng biên `lms-edge-net`.

### 1.2. Sơ đồ Luồng Lưu Lượng Ingress & Phân Vùng Mạng Zero-Trust {#network-topology}

```mermaid
flowchart TD
    classDef client fill:#08427b,stroke:#052e56,color:#fff;
    classDef edge fill:#2d3748,stroke:#1a202c,color:#fff;
    classDef app fill:#1168bd,stroke:#0b4884,color:#fff;
    classDef blocked fill:#c53030,stroke:#742a2a,color:#fff;

    WebClient["Web Client (React SPA)<br/>http://localhost:3000 / :5173"]:::client
    MobileClient["Mobile App (React Native)<br/>http://localhost:8080"]:::client

    subgraph EdgeNet["1. Edge Network (lms-edge-net) - Công khai"]
        Gateway["lms-api-gateway<br/>[Spring Cloud Gateway - Netty]<br/>Port Host: 8080 ──► Container: 8080"]:::edge
    end

    subgraph EdgeFilters["Chuỗi Bộ Lọc Biên (Gateway WebFilters)"]
        Cors["CorsWebFilter<br/>(Cho phép Origins hợp lệ)"]
        InternalGuard["InternalAccessBlockFilter<br/>(Chặn đứng /internal/**)"]
        Dispatcher["Netty Route Dispatcher<br/>(Khớp Route Order 1 ──► 50)"]
    end

    subgraph AppNet["2. Microservices App Network (lms-app-net) - Cô lập Zero-Trust"]
        Auth["auth-service:8081<br/>/api/v1/auth/**<br/>/api/v1/users/**"]:::app
        Course["course-service:8082<br/>/api/v1/courses/**<br/>/api/v1/categories/**"]:::app
        Community["community-service:8085<br/>/api/v1/courses/*/reviews/**<br/>/api/v1/lessons/*/qa/**"]:::app
        Enrollment["enrollment-service:8083<br/>/api/v1/enrollments/**<br/>/api/v1/lessons/**"]:::app
        Assessment["assessment-service:8084<br/>/api/v1/quizzes/**"]:::app
        Notification["notification-service:8086<br/>/api/v1/notifications/**"]:::app
    end

    Forbidden403["403 Forbidden RFC 7807<br/>Chặn truy cập API nội bộ từ Internet"]:::blocked

    WebClient -->|HTTP / CORS Preflight| Gateway
    MobileClient -->|HTTP Direct API| Gateway

    Gateway --> Cors
    Cors --> InternalGuard
    InternalGuard -->|Phát hiện /internal/**| Forbidden403
    InternalGuard -->|URI công khai /api/v1/**| Dispatcher

    Dispatcher -->|Order 1-3: Tuyến con ưu tiên cao| Community
    Dispatcher -->|Order 10| Auth
    Dispatcher -->|Order 20| Course
    Dispatcher -->|Order 30| Enrollment
    Dispatcher -->|Order 40| Assessment
    Dispatcher -->|Order 50| Notification
```

---

## 2. Ma Trận Định Tuyến 6 Microservices (Route Predicates Matrix) {#routing-matrix}

### 2.1. Bảng Ma Trận Định Tuyến Tuyến Dịch Vụ {#route-predicates-table}

Mọi API công khai từ client bắt buộc phải có tiền tố `/api/v1/**` theo quyết định kiến trúc [ADR-005](DES-005_API_Gateway_Setup.md#referenced-adrs). Chi tiết cấu hình:

| STT | Route ID | Thứ Tự (Order) | Path Predicate Pattern | HTTP Method | Target Service URI (Docker DNS) | Bounded Context Đảm Nhận |
| :---: | :--- | :---: | :--- | :---: | :--- | :--- |
| **0** | `internal-route-guard` | **0** | `/internal/**` | ALL | `no-route` (Chặn tại Filter) | Bảo vệ endpoint OpenFeign nội bộ |
| **1** | `community-course-reviews` | **1** | `/api/v1/courses/*/reviews/**`,<br>`/api/v1/courses/{id}/reviews/**` | GET, POST, DELETE | `http://community-service:8085` | Đánh giá sao & nhận xét khóa học |
| **2** | `community-course-announcements`| **2** | `/api/v1/courses/*/announcements/**`,<br>`/api/v1/courses/{id}/announcements/**` | GET, POST, DELETE | `http://community-service:8085` | Bản tin thông báo từ Giảng viên |
| **3** | `community-lesson-qa` | **3** | `/api/v1/lessons/*/qa/**`,<br>`/api/v1/lessons/{id}/qa/**` | GET, POST, PUT, DELETE | `http://community-service:8085` | Hỏi đáp thảo luận theo bài học |
| **4** | `community-forum-route` | **4** | `/api/v1/community/**`,<br>`/api/v1/discussions/**` | ALL | `http://community-service:8085` | Diễn đàn cộng đồng & thảo luận chung |
| **5** | `auth-service-route` | **10** | `/api/v1/auth/**`,<br>`/api/v1/users/**`,<br>`/api/v1/user/**`,<br>`/api/v1/admin/users/**`,<br>`/api/v1/admin/audit-logs/**`,<br>`/api/v1/admin/*/roles/**`,<br>`/api/v1/admin/*/status/**`,<br>`/api/v1/admin/delete/**` | ALL | `http://auth-service:8081` | Định danh, JWT, phân quyền, Profile |
| **6** | `course-service-route` | **20** | `/api/v1/courses/**`,<br>`/api/v1/categories/**`,<br>`/api/v1/instructor/courses/**`,<br>`/api/v1/instructor/chapters/**`,<br>`/api/v1/instructor/lessons/**`,<br>`/api/v1/instructor/attachments/**`,<br>`/api/v1/admin/courses/**`,<br>`/api/v1/admin/categories/**` | ALL | `http://course-service:8082` | Quản lý khóa học, đề cương, Shadow Draft |
| **7** | `enrollment-service-route` | **30** | `/api/v1/enrollments/**`,<br>`/api/v1/me/enrollments/**`,<br>`/api/v1/lessons/**`,<br>`/api/v1/certificates/**`,<br>`/api/v1/progress/**` | ALL | `http://enrollment-service:8083` | Ghi danh, tiến độ học, Chứng chỉ PDF |
| **8** | `assessment-service-route` | **40** | `/api/v1/quizzes/**`,<br>`/api/v1/assessments/**`,<br>`/api/v1/instructor/quizzes/**`,<br>`/api/v1/instructor/questions/**`,<br>`/api/v1/instructor/question-banks/**` | ALL | `http://assessment-service:8084` | Ngân hàng câu hỏi, bài thi Quiz, chấm điểm |
| **9** | `notification-service-route` | **50** | `/api/v1/notifications/**` | ALL | `http://notification-service:8086` | Trung tâm thông báo In-app |

### 2.2. Cơ Chế Thứ Tự Ưu Tiên Tuyến (Route Order Precedence) {#route-order-precedence}

> [!IMPORTANT]
> **Hiện Tượng Xung Đột Định Tuyến (Route Shadowing):**  
> Trong Spring Cloud Gateway, nếu đường dẫn tổng quát `/api/v1/courses/**` của `course-service` được đánh giá trước, thì một yêu cầu gửi tới `/api/v1/courses/10/reviews` sẽ bị forward nhầm sang `course-service` thay vì `community-service`, dẫn tới phản hồi `404 Not Found`.

**Biện pháp giải quyết:**
* Thuộc tính `order` được gán rõ ràng: **Giá trị `order` càng nhỏ thì độ ưu tiên so khớp càng cao**.
* Toàn bộ các route con chi tiết của `community-service` được gán `order: 1..3`.
* Các tuyến mang wildcard rộng (`/api/v1/courses/**`, `/api/v1/lessons/**`) được gán `order: 20` và `order: 30`.
* Do đó, Netty Route Dispatcher luôn kiểm tra và khớp các mẫu con chính xác trước khi rơi vào mẫu bao quát.

### 2.3. Chặn Đứng Tuyệt Đối Tuyến Nội Bộ (`/internal/**`) {#block-internal-routes}

Các endpoint có tiền tố `/internal/**` (ví dụ: `/internal/courses/{id}/structure`, `/internal/enrollments/check-active`) được thiết kế riêng cho việc giao tiếp đồng bộ liên microservices bằng Spring Cloud OpenFeign bên trong mạng nội bộ `lms-app-net`.

API Gateway tích hợp bộ lọc phản ứng `InternalAccessBlockFilter` ngắt ngay lập tức mọi kết nối chứa `/internal/**` gửi đến cổng 8080 và trả về cấu trúc lỗi chuẩn RFC 7807:

```json
{
  "type": "https://lms.edu.vn/errors/forbidden",
  "title": "Access Denied",
  "status": 403,
  "detail": "Direct access to internal inter-service endpoints via API Gateway is prohibited.",
  "instance": "/internal/courses/10/structure"
}
```

---

## 3. Ngăn Xếp Công Nghệ Chuẩn (Technology Baseline) {#tech-stack}

### 3.1. Các Công Nghệ & Thư Viện Cốt Lõi {#core-technologies}

* **Ngôn ngữ & Runtime:** **Java 21 LTS** (tối ưu hóa bộ thu gom rác G1GC, hỗ trợ native ZGC).
* **Backend Framework:** **Spring Boot 3.3.x / 4.x** kết hợp **Spring Cloud Gateway (Project Reactor + Netty Engine)**.
* **Mô hình I/O:** **Non-blocking EventLoop (Netty)** cho thông lượng cực lớn với tài nguyên phần cứng tối thiểu.
* **Chuẩn Định Dạng Lỗi:** **RFC 7807 Problem Details** (`application/problem+json`).
* **Giám Sát:** **Spring Boot Actuator** (`/actuator/health`, `/actuator/gateway/routes`).
* **Đóng Gói:** Docker Multi-stage dựa trên nền **Eclipse Temurin 21 Alpine JRE** (`spring:spring` non-root user).
* **Tự Động Hóa:** GitHub Actions CI (`api-gateway-ci.yml`) tự động build, test và smoke test container.

### 3.2. Lưu Ý Sống Còn: Phân Biệt WebFlux Reactive vs Spring MVC Servlet {#reactive-vs-mvc-warning}

> [!CAUTION]
> **Cấm Tuyệt Đối Đưa `spring-boot-starter-web` Vào API Gateway:**  
> API Gateway hoạt động trên nền **Spring WebFlux (Reactive Netty)**. 6 microservices backend sử dụng Spring MVC kết hợp Java 21 Loom Virtual Threads.  
> Nếu bạn vô tình thêm dependency `spring-boot-starter-web` (chứa Tomcat Servlet) vào `pom.xml` của Gateway, ứng dụng sẽ bị xung đột classpath và dừng ngay lập tức khi khởi động kèm lỗi:  
> `Spring MVC found on classpath, which is incompatible with Spring Cloud Gateway.`

---

## 4. Cấu Trúc Thư Mục Dự Án (Project Structure) {#project-structure}

```text
lms-api-gateway/
├── .agents/                                 # Hệ thống tri thức AI & Kỹ năng chuyên biệt
│   ├── rules/                               # Các quy tắc cốt lõi bắt buộc tuân thủ
│   │   ├── documentation-management.md      # Quy chuẩn quản lý tài liệu & chỉ mục
│   │   └── lms-project-context.md           # Ngữ cảnh dự án LMS, 6 microservices & công nghệ
│   └── skills/                              # 9 Kỹ năng lập trình chuyên gia
│       ├── karpathy-guidelines/             # Master guideline 4 trụ cột của Andrej Karpathy
│       ├── think-before-coding/             # Tư duy, làm rõ giả định trước khi viết code
│       ├── simplicity-first/                # Tối giản mã nguồn, chống over-engineering
│       ├── surgical-changes/                # Chỉnh sửa chính xác như phẫu thuật, giữ sạch git diff
│       ├── goal-driven-execution/           # Thực thi hướng mục tiêu & vòng lặp kiểm chứng
│       ├── lms-domain-invariants/           # Bảo vệ bất biến nghiệp vụ LMS (Shadow Draft, Stream Mutex)
│       ├── spring-microservices-architect/  # Kiến trúc Spring Boot 4.x, Gateway, RFC 7807
│       ├── flyway-database-engineer/        # Database-per-service, PostgreSQL & Redis caching
│       └── rabbitmq-event-driven/           # Kiến trúc hướng sự kiện RabbitMQ & Outbox pattern
├── .github/
│   └── workflows/
│       └── api-gateway-ci.yml               # Đường ống CI/CD GitHub Actions
├── src/
│   ├── main/
│   │   ├── java/
│   │   │   └── com/
│   │   │       └── lms/
│   │   │           └── gateway/
│   │   │               ├── ApiGatewayApplication.java         # Lớp khởi động Spring Boot Gateway
│   │   │               ├── config/
│   │   │               │   ├── CorsConfig.java                # Cấu hình CorsWebFilter phản ứng
│   │   │               │   └── GatewayRouteConfig.java        # Định nghĩa Route bằng Java DSL
│   │   │               ├── filter/
│   │   │               │   ├── InternalAccessBlockFilter.java # Chặn 403 cho tuyến /internal/**
│   │   │               │   └── RequestLoggingFilter.java      # Ghi vết Ingress Request & latency
│   │   │               └── health/
│   │   │                   └── DownstreamServicesHealthIndicator.java # Ping kiểm tra 6 services
│   │   └── resources/
│   │       ├── application.yml              # Cấu hình chuẩn Docker Compose mạng nội bộ
│   │       ├── application-local.yml        # Cấu hình chạy trên máy host (localhost:8081..8086)
│   │       └── logback-spring.xml           # Cấu hình log định dạng chuẩn
│   └── test/
│       ├── java/
│       │   └── com/
│       │       └── lms/
│       │           └── gateway/
│       │               ├── ApiGatewayApplicationTests.java    # Kiểm tra ngữ cảnh Spring Boot
│       │               ├── RoutePredicatesTest.java           # Kiểm thử Route Predicates & Forwarding
│       │               ├── InternalBlockFilterTest.java       # Kiểm thử chặn 403 /internal/**
│       │               └── CorsPreflightTest.java             # Kiểm thử OPTIONS Preflight CORS
│       └── resources/
│           └── application-test.yml         # Cấu hình WireMock phục vụ kiểm thử
├── .dockerignore                            # Danh sách tệp loại trừ khi build Docker
├── Dockerfile                               # Multi-stage Dockerfile dựa trên Temurin 21 JRE
├── pom.xml                                  # Quản lý phụ thuộc Maven (Java 21, Spring Cloud Gateway)
├── DES-005_API_Gateway_Setup.md             # Tài liệu thiết kế chi tiết & SOP triển khai
├── skills_guide.md                          # Cẩm nang khai thác hệ thống AI Skills
├── INDEX.md                                 # Bản đồ chỉ mục toàn bộ tài liệu dự án
└── README.md                                # Tài liệu hướng dẫn này
```

---

## 5. Hướng Dẫn Cài Đặt & Khởi Chạy (Getting Started) {#getting-started}

### 5.1. Yêu Cầu Môi Trường Tiên Quyết {#prerequisites}

* **Java Development Kit (JDK):** **OpenJDK / Eclipse Temurin 21 LTS** trở lên (`java -version`).
* **Apache Maven:** Phiên bản **3.9.0+** (`mvn -v`).
* **Docker Engine & Docker Compose:** Docker Engine 24.0+ (`docker compose version`).
* **Git:** Quản lý mã nguồn.

### 5.2. Cấu Hình Môi Trường (Profiles `default` vs `local`) {#environment-profiles}

Dự án cung cấp sẵn hai profiles cấu hình:
* **`default` (`application.yml`):** Vận hành trong mạng Docker Compose `lms-app-net`, phân giải tên miền dịch vụ qua Docker DNS nội bộ:
  * `AUTH_SERVICE_URL: http://auth-service:8081`
  * `COURSE_SERVICE_URL: http://course-service:8082`
  * `ENROLLMENT_SERVICE_URL: http://enrollment-service:8083`
  * `ASSESSMENT_SERVICE_URL: http://assessment-service:8084`
  * `COMMUNITY_SERVICE_URL: http://community-service:8085`
  * `NOTIFICATION_SERVICE_URL: http://notification-service:8086`
* **`local` (`application-local.yml`):** Dành cho lập trình viên chạy trực tiếp các dịch vụ trên máy tính cá nhân mà không qua container: các URL trỏ về `http://localhost:8081` đến `8086`.

### 5.3. Khởi Chạy Trực Tiếp Trên Máy Dev (Local Mode) {#run-local}

1. **Biên dịch và kiểm thử mã nguồn:**
   ```bash
   mvn clean test
   ```

2. **Khởi chạy Gateway với profile `local`:**
   ```bash
   mvn spring-boot:run -Dspring-boot.run.profiles=local
   ```
   *Gateway sẽ khởi động và sẵn sàng lắng nghe tại:* `http://localhost:8080`.

### 5.4. Đóng Gói & Khởi Chạy Với Docker & Docker Compose {#run-docker}

1. **Build Docker Image đa tầng cục bộ:**
   ```bash
   docker build -t lms-api-gateway:1.0.0 .
   ```

2. **Khởi chạy container độc lập kết nối mạng `lms-edge-net` và `lms-app-net`:**
   ```bash
   docker run -d \
     --name lms-api-gateway \
     -p 8080:8080 \
     --network lms-edge-net \
     -e SPRING_PROFILES_ACTIVE=default \
     lms-api-gateway:1.0.0
   ```

3. **Kiểm tra nhật ký khởi động:**
   ```bash
   docker logs -f lms-api-gateway
   ```

---

## 6. Bảo Mật Tầng Biên & Giám Sát Vận Hành {#security-and-monitoring}

### 6.1. Cơ Chế Kiểm Soát CORS Toàn Cục {#cors-management}

API Gateway xử lý toàn bộ các yêu cầu Preflight `OPTIONS` từ trình duyệt Web. Không cần cấu hình CORS lặp lại ở 6 microservices backend:
* **Allowed Origins:** `http://localhost:3000`, `http://localhost:5173`, `http://localhost:80`, `http://localhost`, `https://lms.edu.vn`.
* **Allowed Methods:** `GET`, `POST`, `PUT`, `DELETE`, `PATCH`, `OPTIONS`, `HEAD`.
* **Allowed Headers:** `Authorization`, `Content-Type`, `X-Requested-With`, `Accept`, `Origin`, `Access-Control-Request-Method`, `Access-Control-Request-Headers`, `Idempotency-Key`, `X-Device-Id`.
* **Allow Credentials:** `true` (cho phép gửi Cookie và Authentication token).
* **Max Age:** `3600` giây (trình duyệt đệm kết quả Preflight trong 1 giờ để giảm tải mạng).

### 6.2. Giám Sát Sức Khỏe Toàn Sàn (`/actuator/health`) {#health-monitoring}

Endpoint `/actuator/health` phơi bày trạng thái sẵn sàng của Gateway và 6 microservices hạ nguồn:
```bash
curl -s http://localhost:8080/actuator/health | jq .
```

Phản hồi mẫu khi hệ thống hoạt động ổn định:
```json
{
  "status": "UP",
  "components": {
    "gateway": {
      "status": "UP"
    },
    "downstreamServices": {
      "status": "UP",
      "details": {
        "auth-service": "UP (http://auth-service:8081/actuator/health)",
        "course-service": "UP (http://course-service:8082/actuator/health)",
        "enrollment-service": "UP (http://enrollment-service:8083/actuator/health)",
        "assessment-service": "UP (http://assessment-service:8084/actuator/health)",
        "community-service": "UP (http://community-service:8085/actuator/health)",
        "notification-service": "UP (http://notification-service:8086/actuator/health)"
      }
    }
  }
}
```

---

## 7. Kiểm Thử & Tiêu Chí Nghiệm Thu (Acceptance Testing & DoD) {#testing-and-dod}

### 7.1. Kịch Bản Đo Kiểm Ping 6 Services Bằng cURL {#curl-scenarios}

| Mục Tiêu Đo Kiểm | Lệnh cURL Thực Thi | Kết Quả Mong Đợi |
| :--- | :--- | :--- |
| **Ping Auth Service** | `curl -i http://localhost:8080/api/v1/auth/ping` | HTTP `200 OK`, chuyển tiếp về cổng 8081 |
| **Ping Course Service** | `curl -i http://localhost:8080/api/v1/courses/ping` | HTTP `200 OK`, chuyển tiếp về cổng 8082 |
| **Ping Enrollment Service** | `curl -i http://localhost:8080/api/v1/enrollments/ping` | HTTP `200 OK`, chuyển tiếp về cổng 8083 |
| **Ping Assessment Service** | `curl -i http://localhost:8080/api/v1/quizzes/ping` | HTTP `200 OK`, chuyển tiếp về cổng 8084 |
| **Ping Community Service** | `curl -i http://localhost:8080/api/v1/courses/1/reviews/ping` | HTTP `200 OK`, chuyển tiếp về cổng 8085 |
| **Ping Notification Service** | `curl -i http://localhost:8080/api/v1/notifications/ping` | HTTP `200 OK`, chuyển tiếp về cổng 8086 |
| **Chặn Tuyến Nội Bộ** | `curl -i http://localhost:8080/internal/courses/1/structure` | HTTP `403 Forbidden`, RFC 7807 problem payload |
| **CORS Preflight** | `curl -i -X OPTIONS http://localhost:8080/api/v1/auth/login -H "Origin: http://localhost:3000" -H "Access-Control-Request-Method: POST"` | HTTP `200 OK`, có `Access-Control-Allow-Origin: http://localhost:3000` |
| **Actuator Health** | `curl -i http://localhost:8080/actuator/health` | HTTP `200 OK`, `{"status": "UP"}` |

### 7.2. Ma Trận Nghiệm Thu (Definition of Done) {#acceptance-matrix}

* [x] **AC-1:** Gateway khởi động trên cổng `8080`, runtime Netty Reactive sẵn sàng.
* [x] **AC-2:** Chuyển tiếp thành công các request ping tới 6 microservices nội bộ.
* [x] **AC-3:** Chặn đứng 100% các request truy cập `/internal/**` từ Internet với mã lỗi HTTP 403 RFC 7807.
* [x] **AC-4:** Phản hồi thông suốt các yêu cầu CORS Preflight `OPTIONS` từ Web và Mobile origins.
* [x] **AC-5:** Endpoint `/actuator/health` phản ánh trạng thái chính xác của Gateway và hạ tầng liên quan.
* [x] **AC-6:** Dockerfile đa tầng build ra image nhẹ (< 180MB) chạy non-root user và pipeline GitHub Actions test pass 100%.

---

## 8. Tài Liệu Kỹ Thuật Tham Chiếu {#references}

* **[DES-005: Thiết Kế & SOP Triển Khai API Gateway](DES-005_API_Gateway_Setup.md):** Bản đặc tả kỹ thuật chi tiết 1.600 dòng bao gồm đầy đủ mã nguồn Java, YAML, Dockerfile, GitHub Actions và hướng dẫn từng bước.
* **[INDEX.md: Bản Đồ Chỉ Mục Tài Liệu Toàn Dự Án](INDEX.md):** Danh mục phân loại và tra cứu toàn bộ tài liệu trong hệ sinh thái LMS.
* **[skills_guide.md: Cẩm Nang Vận Hành AI Skills](skills_guide.md):** Hướng dẫn chi tiết 9 kỹ năng AI chuyên gia (`karpathy-guidelines`, `lms-domain-invariants`, `spring-microservices-architect`,...).
* **[lms-project-context.md](.agents/rules/lms-project-context.md):** Quy tắc ngữ cảnh nền tảng đồ án LMS Microservices.
* **[documentation-management.md](.agents/rules/documentation-management.md):** Tiêu chuẩn quản lý tài liệu, siêu dữ liệu frontmatter và liên kết hồi quy.
