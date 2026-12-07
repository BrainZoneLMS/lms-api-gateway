---
id: DES-005
type: design
title: Thiết kế Kỹ thuật & Quy trình Triển khai API Gateway & Route Predicates (Spring Cloud Gateway)
status: active
version: 1.0
last_updated: 2026-09-28
relates_to: [DES-001, DES-003, DES-004, ADR-005, ADR-007, ADR-008, ADR-009, REQ-001]
---

# DES-005 — THIẾT KẾ KỸ THUẬT & QUY TRÌNH TRIỂN KHAI API GATEWAY & ROUTE PREDICATES (SPRING CLOUD GATEWAY)

> **Tài liệu tham chiếu:** [DES-001](DES-001.md), [DES-003](DES-003_Infrastructure_Deployment.md), [DES-004](DES-004_Common_Library_Setup.md), [ADR-005](adr/ADR-005.md), [ADR-007](adr/ADR-007.md), [ADR-008](adr/ADR-008.md), [ADR-009](adr/ADR-009.md), [REQ-001](../requirements/02_SRS.md).  
> **Mục tiêu:** Cung cấp tài liệu thiết kế kỹ thuật toàn diện và quy trình thực hiện từng bước (step-by-step Standard Operating Procedure - SOP) để khởi tạo dự án **API Gateway** trên nền tảng **Spring Cloud Gateway (Java 21 LTS, Reactive Netty, Port 8080)**, cấu hình bộ Route Predicates điều hướng lưu lượng chính xác tới 6 dịch vụ lõi, thiết lập cơ chế kiểm soát CORS đa tầng, phơi bày endpoint giám sát `/actuator/health`, đóng gói Dockerfile đa tầng chuẩn Production và tích hợp đường ống CI GitHub Actions tự động kiểm thử.

---

## Mục lục (Table of Contents) {#table-of-contents}

* 1. [Tổng quan & Mục tiêu Thiết kế (Overview & Objectives)](#overview-objectives)
  * 1.1. [Bối cảnh & Vai trò của API Gateway trong Hệ thống LMS](#system-context)
  * 1.2. [Mục tiêu Kỹ thuật & Tiêu chuẩn Chất lượng](#design-goals)
  * 1.3. [Các Quyết định Kiến trúc Tham chiếu (Referenced ADRs)](#referenced-adrs)
  * 1.4. [Tiêu chí Nghiệm thu (Acceptance Criteria)](#acceptance-criteria)
* 2. [Kiến trúc Hạ tầng Mạng & Bản đồ Định tuyến 6 Microservices (Routing Architecture)](#routing-architecture)
  * 2.1. [Sơ đồ Luồng Ingress & Phân vùng Mạng Zero-Trust](#network-topology)
  * 2.2. [Bảng Ma trận Định tuyến Tuyến Dịch vụ (Route Predicates Mapping Matrix)](#route-matrix)
  * 2.3. [Cơ chế Thứ tự Ưu tiên (Route Order Precedence) & Chống Đè Route Con](#route-precedence)
  * 2.4. [Chiến lược Chặn Tuyệt đối Tuyến Nội bộ (/internal/**)](#block-internal-routes)
* 3. [Cấu trúc Dự án & Cấu hình Maven pom.xml (Project Structure & Dependencies)](#project-structure)
  * 3.1. [Cấu trúc Cây Thư mục Dự án Chuẩn (api-gateway)](#folder-structure)
  * 3.2. [Tệp Cấu hình pom.xml Đầy đủ (Java 21 LTS & Reactive Netty)](#pom-xml-spec)
  * 3.3. [Cảnh báo & Biện pháp Ngăn ngừa Xung đột Runtime (Spring MVC vs WebFlux)](#webflux-conflict-prevention)
* 4. [Đặc tả Cấu hình Route Predicates & Gateway Filters (application.yml)](#gateway-configuration)
  * 4.1. [Cấu hình Đa môi trường (application.yml & application-local.yml)](#multi-env-config)
  * 4.2. [Đặc tả Cấu hình Tuyến 6 Dịch vụ & Timeouts](#service-routes-spec)
  * 4.3. [Cấu hình Netty Connection Pool & Tối ưu I/O Non-blocking](#netty-tuning)
  * 4.4. [Hiện thực hóa Tuyến bằng Java DSL RouteLocator (GatewayRouteConfig.java)](#java-dsl-routes)
* 5. [Thiết kế Cơ chế CORS & Lọc Bảo vệ Ingress (CORS & Ingress Security)](#cors-and-security)
  * 5.1. [Nguyên lý Xử lý CORS trong Kiến trúc Phản ứng Reactive Netty](#cors-principles)
  * 5.2. [Cấu hình Khai báo CORS (Declarative YAML CORS)](#declarative-cors)
  * 5.3. [Cấu hình CORS Tùy biến bằng Lớp WebFilter (CorsConfig.java)](#cors-webfilter)
  * 5.4. [Bộ Lọc Chặn Tuyến Nội bộ & Chuẩn hóa Lỗi RFC 7807 (InternalAccessBlockFilter.java)](#internal-block-filter)
* 6. [Giám sát Sức Khỏe & Endpoint /actuator/health (Health Monitoring)](#health-monitoring)
  * 6.1. [Cấu hình Phơi bày Spring Boot Actuator An toàn](#actuator-config)
  * 6.2. [Bộ Chỉ báo Sức khỏe Dịch vụ Hạ nguồn (DownstreamServicesHealthIndicator.java)](#downstream-health-indicator)
  * 6.3. [Endpoint Ping Trọng lượng nhẹ cho Liveness Probe](#ping-endpoint)
* 7. [Thiết kế Dockerfile Đa Tầng Chuẩn Production (Multi-Stage Dockerfile)](#dockerfile-design)
  * 7.1. [Chiến lược Tối ưu hóa Lớp (Layered JAR Extraction)](#dockerfile-strategy)
  * 7.2. [Nội dung Tệp Dockerfile Chuẩn Eclipse Temurin 21 JRE](#dockerfile-content)
  * 7.3. [Tệp Cấu hình Bỏ qua .dockerignore](#dockerignore-content)
  * 7.4. [Tích hợp vào docker-compose.yml Tầng lms-edge-net & lms-app-net](#docker-compose-integration)
* 8. [Đường ống Tự Động Hóa CI/CD GitHub Actions (CI Workflow)](#cicd-workflow)
  * 8.1. [Sơ đồ Luồng Thực thi Workflow CI](#ci-flow-diagram)
  * 8.2. [Đặc tả Chi tiết Workflow .github/workflows/api-gateway-ci.yml](#ci-workflow-yaml)
  * 8.3. [Kịch bản Kiểm thử Container Tự động Trong Môi trường CI](#ci-container-testing)
* 9. [Quy trình Thực Hiện Từng Bước (Step-by-Step Implementation SOP)](#step-by-step-guide)
  * 9.1. [Bước 1: Khởi tạo Repository & Cấu trúc Thư mục](#step-1-init)
  * 9.2. [Bước 2: Thiết lập pom.xml & Xác minh Dependencies](#step-2-pom)
  * 9.3. [Bước 3: Soạn thảo Cấu hình application.yml & application-local.yml](#step-3-yaml)
  * 9.4. [Bước 4: Viết Mã Nguồn Java Core (Application, Config, Filters, Health)](#step-4-java-code)
  * 9.5. [Bước 5: Viết Bộ Test Tự Động Với WebTestClient](#step-5-tests)
  * 9.6. [Bước 6: Đóng gói Docker Image Đa Tầng & Test Cục Bộ](#step-6-docker)
  * 9.7. [Bước 7: Thiết lập GitHub Actions & Kích hoạt Pipeline](#step-7-ci)
  * 9.8. [Bước 8: Kiểm thử Chuyển tiếp Request Ping tới 6 Services (Acceptance Test)](#step-8-acceptance-test)
* 10. [Kế hoạch Kiểm Thử, Nghiệm Thu & Quản trị Rủi ro (Testing, DoD & Troubleshooting)](#testing-dod-risks)
  * 10.1. [Ma trận Tiêu chí Nghiệm thu (Definition of Done Verification Matrix)](#acceptance-matrix)
  * 10.2. [Kịch bản Đo kiểm Thực tế Bằng cURL & Postman](#curl-test-scenarios)
  * 10.3. [Bảng Xử lý Sự cố & Khắc phục Lỗi Thường gặp (Troubleshooting Guide)](#troubleshooting-guide)

---

## 1. Tổng quan & Mục tiêu Thiết kế (Overview & Objectives) {#overview-objectives}

### 1.1. Bối cảnh & Vai trò của API Gateway trong Hệ thống LMS {#system-context}

Hệ thống Quản lý Học tập LMS vận hành theo kiến trúc Microservices phân tán gồm **6 Bounded Contexts** độc lập (`auth-service`, `course-service`, `enrollment-service`, `assessment-service`, `community-service`, `notification-service`) triển khai trong mạng Docker nội bộ cô lập ([DES-001](DES-001.md), [DES-003](DES-003_Infrastructure_Deployment.md)).

Để bảo vệ các dịch vụ nội bộ khỏi nguy cơ bị rò rỉ cổng ra Internet, ngăn chặn các cuộc tấn công quét cổng, kiểm soát đồng nhất phiên bản API và cung cấp điểm tiếp nhận tập trung cho các ứng dụng khách (Web Client React SPA & Mobile App React Native), thành phần **API Gateway** đóng vai trò là **Cửa ngõ Ingress duy nhất (Single Point of Ingress)** tại tầng biên (`lms-edge-net`):

```text
+-----------------------------------------------------------------------------------+
|                            INTERNET CLIENT TIER                                   |
|   [ Browser: React SPA (Port 80) ]         [ Mobile App: React Native (Direct) ] |
+-----------------------------------------------------------------------------------+
                                         │
                 HTTPS / HTTP :8080      │
                                         ▼
+-----------------------------------------------------------------------------------+
|               EDGE NETWORK (lms-edge-net) - API GATEWAY (Port 8080)               |
|   - Non-blocking Reactive EventLoop (Netty)                                       |
|   - URI Versioning Predicates (/api/v1/**)                                        |
|   - Route Order Precedence Management                                             |
|   - Global Cross-Origin Resource Sharing (CORS) Filter                            |
|   - Internal API Route Blocker (/internal/** -> 403 Forbidden RFC 7807)            |
|   - Dynamic System & Downstream Health Indicator (/actuator/health)               |
+-----------------------------------------------------------------------------------+
                                         │
             Internal Docker Bridge Network (lms-app-net - DNS Resolution)
     ┌──────────────┬──────────────┬──────────────┬──────────────┬──────────────┐
     ▼              ▼              ▼              ▼              ▼              ▼
[auth-service] [course-srv] [enroll-srv]   [assess-srv]   [comm-srv]   [notif-srv]
  Port: 8081     Port: 8082   Port: 8083     Port: 8084    Port: 8085   Port: 8086
```

### 1.2. Mục tiêu Kỹ thuật & Tiêu chuẩn Chất lượng {#design-goals}

Dự án API Gateway được thiết kế với các chuẩn mực công nghệ cao nhất:
1. **Thông lượng I/O Non-blocking Cực đại:** Xây dựng trên **Spring Cloud Gateway (Spring Boot 3.3.x/4.x, Project Reactor, Netty Runtime)**. Khác với 6 microservices backend sử dụng Spring MVC kết hợp Virtual Threads (Project Loom - [ADR-007](adr/ADR-007.md)), API Gateway vận hành thuần túy trên mô hình Reactive EventLoop phi phong tỏa (Non-blocking I/O), xử lý hàng chục nghìn kết nối đồng thời với mức tiêu hao bộ nhớ thấp (`-Xms128m -Xmx256m`).
2. **Định tuyến Chính xác & Tránh Xung đột Tuyến:** Phân định rõ ràng ma trận Route Predicates, áp dụng thứ tự ưu tiên (`order`) chặt chẽ nhằm giải quyết triệt để vấn đề xung đột đường dẫn giữa các dịch vụ có tài nguyên phân cấp lồng nhau (ví dụ: route đánh giá khóa học `/api/v1/courses/*/reviews/**` thuộc về `community-service` thay vì `course-service`).
3. **Bảo mật Biên & Chặn Truy cập Bất hợp lệ (Zero-Trust Edge):** Tự động phát hiện và chặn đứng mọi yêu cầu gửi từ Internet có tiền tố `/internal/**` với mã lỗi `403 Forbidden` tuân thủ chuẩn quốc tế RFC 7807 Problem Details ([ADR-009](adr/ADR-009.md)), bảo vệ toàn diện các endpoint nội bộ chỉ dành riêng cho OpenFeign.
4. **Cấu hình CORS Toàn diện:** Hỗ trợ xử lý thông suốt các yêu cầu Preflight `OPTIONS` từ trình duyệt Web (Port 80/3000/5173) mà không cần cấu hình lặp lại ở từng microservice phía sau.
5. **Giám sát Sức khỏe Toàn sàn Tức thì:** Phơi bày `/actuator/health` tổng hợp trạng thái sẵn sàng (Readiness/Liveness) của Gateway và kiểm tra kết nối tới 6 microservices hạ nguồn theo cơ chế phản ứng không chặn (Reactive WebClient).
6. **Đóng gói Nhẹ & Tự động hóa CI/CD:** Sử dụng Dockerfile đa tầng (Multi-Stage Build) trên base image Eclipse Temurin 21 Alpine JRE siêu nhẹ, phân quyền non-root user và tích hợp quy trình GitHub Actions tự động kiểm thử, build và đo kiểm container.

### 1.3. Các Quyết định Kiến trúc Tham chiếu (Referenced ADRs) {#referenced-adrs}

* **[ADR-005](adr/ADR-005.md) — API Versioning Strategy:** Chuẩn hóa URI Versioning `/api/v1/**` tại Gateway, cấm phơi bày các endpoint `/internal/**` ra môi trường bên ngoài.
* **[ADR-007](adr/ADR-007.md) — Concurrency Model (Virtual Threads vs. Reactive):** Gateway bắt buộc sử dụng Reactive Netty EventLoop để đạt hiệu năng chuyển tiếp gói tin tối ưu (< 5ms), trong khi 6 microservices I/O backend sử dụng Spring MVC với Java 21 Loom Virtual Threads.
* **[ADR-008](adr/ADR-008.md) — Three-Tier Network Isolation & Zero-Trust:** API Gateway là container duy nhất thuộc cả hai mạng `lms-edge-net` và `lms-app-net`, chuyển tiếp lưu lượng từ bên ngoài vào bên trong mạng microservices.
* **[ADR-009](adr/ADR-009.md) — RFC 7807 Problem Details:** Toàn bộ phản hồi lỗi sinh ra từ Gateway (404 Not Found, 403 Forbidden, 502 Bad Gateway, 504 Gateway Timeout) đều phải có định dạng `application/problem+json`.

### 1.4. Tiêu chí Nghiệm thu (Acceptance Criteria) {#acceptance-criteria}

Tài liệu thiết kế và mã nguồn triển khai phải thỏa mãn đầy đủ các điều kiện tiên quyết sau:
* **AC-1 (Khởi động Gateway):** Project Spring Cloud Gateway khởi động thành công trên cổng `8080`, hiển thị log Netty non-blocking server sẵn sàng tiếp nhận request.
* **AC-2 (Forward Request Ping):** Khi gửi HTTP request ping tới Gateway tại cổng `8080`, Gateway chuyển tiếp chính xác tới cổng dịch vụ tương ứng trong mạng nội bộ:
  * `GET /api/v1/auth/ping` $\rightarrow$ Forward sang `auth-service` (Port 8081).
  * `GET /api/v1/courses/ping` $\rightarrow$ Forward sang `course-service` (Port 8082).
  * `GET /api/v1/enrollments/ping` $\rightarrow$ Forward sang `enrollment-service` (Port 8083).
  * `GET /api/v1/quizzes/ping` $\rightarrow$ Forward sang `assessment-service` (Port 8084).
  * `GET /api/v1/courses/1/reviews/ping` $\rightarrow$ Forward sang `community-service` (Port 8085).
  * `GET /api/v1/notifications/ping` $\rightarrow$ Forward sang `notification-service` (Port 8086).
* **AC-3 (Bảo vệ Tuyến Nội bộ):** Mọi request gửi tới `/internal/**` qua cổng 8080 của Gateway bị chặn đứng ngay lập tức với HTTP `403 Forbidden` và payload lỗi chuẩn RFC 7807, không được phép chạm tới mạng nội bộ.
* **AC-4 (Xử lý CORS Preflight):** Request `OPTIONS` từ trình duyệt mang origin `http://localhost:3000` hoặc `http://localhost:5173` được Gateway phản hồi mã `200 OK` kèm đầy đủ các headers: `Access-Control-Allow-Origin`, `Access-Control-Allow-Methods`, `Access-Control-Allow-Headers`, `Access-Control-Allow-Credentials`.
* **AC-5 (Giám sát Actuator Health):** Endpoint `GET /actuator/health` trả về HTTP `200 OK` với trạng thái `{"status": "UP"}` kèm thông tin chi tiết của Gateway và các downstream services khi được cấu hình.
* **AC-6 (Đóng gói Docker & Tự động hóa CI):** Dockerfile build thành công image chạy dưới quyền non-root `spring:spring`, kích thước tối ưu (< 180MB) và luồng CI GitHub Actions (`api-gateway-ci.yml`) chạy kiểm thử tự động, build image và smoke test thành công 100%.

---

## 2. Kiến trúc Hạ tầng Mạng & Bản đồ Định tuyến 6 Microservices (Routing Architecture) {#routing-architecture}

### 2.1. Sơ đồ Luồng Ingress & Phân vùng Mạng Zero-Trust {#network-topology}

```mermaid
flowchart TD
    classDef client fill:#08427b,stroke:#052e56,color:#fff;
    classDef edge fill:#2d3748,stroke:#1a202c,color:#fff;
    classDef app fill:#1168bd,stroke:#0b4884,color:#fff;
    classDef blocked fill:#c53030,stroke:#742a2a,color:#fff;

    ClientWeb["Web Client (Browser SPA)<br/>http://localhost:80 / :3000"]:::client
    ClientMobile["Mobile Client (React Native)<br/>http://localhost:8080"]:::client

    subgraph EdgeNet["1. Edge Network (lms-edge-net)"]
        Gateway["lms-api-gateway<br/>[Spring Cloud Gateway - Netty]<br/>Port Host: 8080 -> Container: 8080"]:::edge
    end

    subgraph SecurityChecks["Gateway Filters & Route Predicates"]
        CorsFilter["CorsWebFilter<br/>(Allow Web/Mobile Origins)"]
        InternalGuard["InternalRouteBlocker<br/>(Block /internal/**)"]
        RouteDispatcher["Netty Route Dispatcher<br/>(Order 1 -> 100)"]
    end

    subgraph AppNet["2. Microservices App Network (lms-app-net - Isolated)"]
        Auth["auth-service:8081<br/>/api/v1/auth/**<br/>/api/v1/users/**"]:::app
        Course["course-service:8082<br/>/api/v1/courses/**<br/>/api/v1/categories/**"]:::app
        Community["community-service:8085<br/>/api/v1/courses/*/reviews/**<br/>/api/v1/lessons/*/qa/**"]:::app
        Enrollment["enrollment-service:8083<br/>/api/v1/enrollments/**<br/>/api/v1/lessons/**"]:::app
        Assessment["assessment-service:8084<br/>/api/v1/quizzes/**<br/>/api/v1/instructor/quizzes/**"]:::app
        Notification["notification-service:8086<br/>/api/v1/notifications/**"]:::app
    end

    ForbiddenEndpoint["403 Forbidden RFC 7807<br/>Block /internal/** from Internet"]:::blocked

    ClientWeb -->|HTTP / CORS Preflight| Gateway
    ClientMobile -->|HTTP Direct API| Gateway

    Gateway --> CorsFilter
    CorsFilter --> InternalGuard
    InternalGuard -->|Match /internal/**| ForbiddenEndpoint
    InternalGuard -->|Public URI /api/v1/**| RouteDispatcher

    RouteDispatcher -->|Order 1: Specific Sub-routes| Community
    RouteDispatcher -->|Order 10: Wildcard /api/v1/auth/**| Auth
    RouteDispatcher -->|Order 20: Wildcard /api/v1/courses/**| Course
    RouteDispatcher -->|Order 30: Wildcard /api/v1/enrollments/**| Enrollment
    RouteDispatcher -->|Order 40: Wildcard /api/v1/quizzes/**| Assessment
    RouteDispatcher -->|Order 50: Wildcard /api/v1/notifications/**| Notification
```

### 2.2. Bảng Ma trận Định tuyến Tuyến Dịch vụ (Route Predicates Mapping Matrix) {#route-matrix}

Toàn bộ các yêu cầu HTTP công khai đều phải tuân thủ tiền tố `/api/v1/**` ([ADR-005](adr/ADR-005.md)). Bảng dưới đây định nghĩa chi tiết các Route ID, thứ tự ưu tiên (`order`), mẫu đường dẫn (Path Pattern) và đích đến (Target Service URI) trong mạng Docker nội bộ:

| STT | Route ID | Thứ Tự (Order) | Predicate (Path Pattern) | Phương Thức HTTP | Đích Đến Nội Bộ (Target URI) | Bounded Context Đảm Nhận |
| :---: | :--- | :---: | :--- | :---: | :--- | :--- |
| **0** | `block-internal-route` | **0** | `/internal/**` | ALL | `no-route` (Chặn đứng tại Filter) | Bảo vệ API OpenFeign nội bộ |
| **1** | `community-course-reviews` | **1** | `/api/v1/courses/*/reviews/**`,<br>`/api/v1/courses/{id}/reviews/**` | GET, POST, DELETE | `http://community-service:8085` | Đánh giá sao & nhận xét khóa học |
| **2** | `community-course-announcements`| **2** | `/api/v1/courses/*/announcements/**`,<br>`/api/v1/courses/{id}/announcements/**` | GET, POST, DELETE | `http://community-service:8085` | Bản tin thông báo từ Giảng viên |
| **3** | `community-lesson-qa` | **3** | `/api/v1/lessons/*/qa/**`,<br>`/api/v1/lessons/{id}/qa/**` | GET, POST, PUT, DELETE | `http://community-service:8085` | Thảo luận Q&A theo bài giảng |
| **4** | `community-forum-route` | **4** | `/api/v1/community/**`,<br>`/api/v1/discussions/**` | ALL | `http://community-service:8085` | Diễn đàn cộng đồng & thảo luận chung |
| **5** | `auth-service-route` | **10** | `/api/v1/auth/**`,<br>`/api/v1/users/**`,<br>`/api/v1/user/**`,<br>`/api/v1/admin/users/**`,<br>`/api/v1/admin/audit-logs/**`,<br>`/api/v1/admin/*/roles/**`,<br>`/api/v1/admin/*/status/**`,<br>`/api/v1/admin/delete/**` | ALL | `http://auth-service:8081` | Định danh, JWT, RBAC, Profile, Audit |
| **6** | `course-service-route` | **20** | `/api/v1/courses/**`,<br>`/api/v1/categories/**`,<br>`/api/v1/instructor/courses/**`,<br>`/api/v1/instructor/chapters/**`,<br>`/api/v1/instructor/lessons/**`,<br>`/api/v1/instructor/attachments/**`,<br>`/api/v1/admin/courses/**`,<br>`/api/v1/admin/categories/**` | ALL | `http://course-service:8082` | Khóa học, đề cương, duyệt, Shadow Draft |
| **7** | `enrollment-service-route` | **30** | `/api/v1/enrollments/**`,<br>`/api/v1/me/enrollments/**`,<br>`/api/v1/lessons/**`,<br>`/api/v1/certificates/**`,<br>`/api/v1/progress/**` | ALL | `http://enrollment-service:8083` | Ghi danh, tiến độ, Single Stream, Chứng chỉ |
| **8** | `assessment-service-route` | **40** | `/api/v1/quizzes/**`,<br>`/api/v1/assessments/**`,<br>`/api/v1/instructor/quizzes/**`,<br>`/api/v1/instructor/questions/**`,<br>`/api/v1/instructor/question-banks/**` | ALL | `http://assessment-service:8084` | Ngân hàng câu hỏi, bài thi Quiz, chấm điểm |
| **9** | `notification-service-route` | **50** | `/api/v1/notifications/**` | ALL | `http://notification-service:8086` | In-app Notification Center |

### 2.3. Cơ chế Thứ tự Ưu tiên (Route Order Precedence) & Chống Đè Route Con {#route-precedence}

> [!IMPORTANT]
> **Vấn đề Xung đột Định tuyến (Route Shadowing / Wildcard Collision):**  
> Trong Spring Cloud Gateway, nếu đường dẫn tổng quát `/api/v1/courses/**` của `course-service` được đánh giá trước, thì một request tới `/api/v1/courses/10/reviews` sẽ bị forward nhầm sang `course-service` thay vì `community-service`, dẫn tới lỗi `404 Not Found`.

**Quy tắc giải quyết:**
* Thuộc tính `order` quyết định thứ tự thực thi của Route Predicates trong Spring Cloud Gateway: **Giá trị `order` càng nhỏ thì độ ưu tiên càng cao**.
* Toàn bộ các route con cụ thể (Sub-resources) thuộc về `community-service` (`/reviews`, `/announcements`, `/qa`) bắt buộc phải được gán `order: 1..3`.
* Các route chứa wildcard bao quát (`/api/v1/courses/**`, `/api/v1/lessons/**`) thuộc `course-service` và `enrollment-service` được gán `order: 20` và `order: 30`.
* Nhờ vậy, Netty Route Dispatcher luôn so khớp các pattern chi tiết trước, đảm bảo tính toàn vẹn 100% cho mọi Bounded Context.

### 2.4. Chiến lược Chặn Tuyệt đối Tuyến Nội bộ (`/internal/**`) {#block-internal-routes}

* Theo quy định tại [ADR-005](adr/ADR-005.md) và [ADR-008](adr/ADR-008.md), các endpoint có tiền tố `/internal/**` (ví dụ: `/internal/courses/{id}/structure`, `/internal/enrollments/check`) chỉ được phép phục vụ giao tiếp liên service qua OpenFeign bên trong mạng Docker `lms-app-net`.
* Khách hàng từ bên ngoài Internet tuyệt đối không được phép tiếp cận các endpoint này qua Gateway.
* Gateway sử dụng một **Global WebFilter (hoặc Route Predicate với Order 0)** để bắt giữ ngay lập tức bất kỳ request nào có URI khớp với `/internal/**`, lập tức ngắt chuỗi filter và trả về phản hồi chuẩn RFC 7807 Problem Details:
  * **HTTP Status:** `403 Forbidden`
  * **Title:** `Access Denied`
  * **Detail:** `Direct access to internal inter-service endpoints via API Gateway is prohibited.`
  * **Type:** `https://lms.edu.vn/errors/forbidden`

---

## 3. Cấu trúc Dự án & Cấu hình Maven pom.xml (Project Structure & Dependencies) {#project-structure}

### 3.1. Cấu trúc Cây Thư mục Dự án Chuẩn (`api-gateway`) {#folder-structure}

```text
api-gateway/
├── .github/
│   └── workflows/
│       └── api-gateway-ci.yml               # Đường ống CI/CD GitHub Actions
├── src/
│   ├── main/
│   │   ├── java/
│   │   │   └── com/
│   │   │       └── lms/
│   │   │           └── gateway/
│   │   │               ├── ApiGatewayApplication.java         # Lớp khởi động Spring Boot
│   │   │               ├── config/
│   │   │               │   ├── CorsConfig.java                # Cấu hình WebFilter CORS Reactive
│   │   │               │   └── GatewayRouteConfig.java        # Cấu hình Java DSL RouteLocator
│   │   │               ├── filter/
│   │   │               │   ├── InternalAccessBlockFilter.java # Chặn truy cập /internal/**
│   │   │               │   └── RequestLoggingFilter.java      # Ghi vết trễ & Log HTTP Ingress
│   │   │               └── health/
│   │   │                   └── DownstreamServicesHealthIndicator.java # Ping kiểm tra 6 services
│   │   └── resources/
│   │       ├── application.yml              # Cấu hình chuẩn Docker Compose DNS
│   │       ├── application-local.yml        # Cấu hình chạy trực tiếp trên máy dev (localhost)
│   │       └── logback-spring.xml           # Cấu hình log định dạng có cấu trúc
│   └── test/
│       ├── java/
│       │   └── com/
│       │       └── lms/
│       │           └── gateway/
│       │               ├── ApiGatewayApplicationTests.java    # Kiểm tra ngữ cảnh Spring khởi động
│       │               ├── RoutePredicatesTest.java           # Kiểm tra so khớp Route Predicates
│       │               ├── InternalBlockFilterTest.java       # Kiểm tra chặn 403 /internal/**
│       │               └── CorsPreflightTest.java             # Kiểm tra OPTIONS Preflight CORS
│       └── resources/
│           └── application-test.yml         # Cấu hình môi trường Test với WireMock
├── .dockerignore                            # Danh sách loại trừ khi đóng gói Docker
├── Dockerfile                               # Multi-stage Dockerfile dựa trên Temurin 21 JRE
└── pom.xml                                  # Tệp định nghĩa phụ thuộc Maven
```

### 3.2. Tệp Cấu hình pom.xml Đầy đủ (Java 21 LTS & Reactive Netty) {#pom-xml-spec}

```xml
<?xml version="1.0" encoding="UTF-8"?>
<project xmlns="http://maven.apache.org/POM/4.0.0"
         xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance"
         xsi:schemaLocation="http://maven.apache.org/POM/4.0.0 
         https://maven.apache.org/xsd/maven-4.0.0.xsd">
    <modelVersion>4.0.0</modelVersion>

    <parent>
        <groupId>org.springframework.boot</groupId>
        <artifactId>spring-boot-starter-parent</artifactId>
        <version>3.3.4</version>
        <relativePath/>
    </parent>

    <groupId>com.lms</groupId>
    <artifactId>api-gateway</artifactId>
    <version>1.0.0-SNAPSHOT</version>
    <name>api-gateway</name>
    <description>LMS Edge Ingress API Gateway built on Spring Cloud Gateway Reactive</description>

    <properties>
        <java.version>21</java.version>
        <maven.compiler.source>21</maven.compiler.source>
        <maven.compiler.target>21</maven.compiler.target>
        <project.build.sourceEncoding>UTF-8</project.build.sourceEncoding>
        <spring-cloud.version>2023.0.3</spring-cloud.version>
    </properties>

    <dependencies>
        <!-- 1. Spring Cloud Gateway (Reactive Non-blocking on Project Reactor / Netty) -->
        <dependency>
            <groupId>org.springframework.cloud</groupId>
            <artifactId>spring-cloud-starter-gateway</artifactId>
        </dependency>

        <!-- 2. Spring Boot Starter Actuator for Health & Metrics Monitoring -->
        <dependency>
            <groupId>org.springframework.boot</groupId>
            <artifactId>spring-boot-starter-actuator</artifactId>
        </dependency>

        <!-- 3. Reactive WebClient for Non-blocking Health Checks & Downstream Pings -->
        <dependency>
            <groupId>org.springframework.boot</groupId>
            <artifactId>spring-boot-starter-webflux</artifactId>
        </dependency>

        <!-- 4. Configuration Processor for IDE Autocomplete -->
        <dependency>
            <groupId>org.springframework.boot</groupId>
            <artifactId>spring-boot-configuration-processor</artifactId>
            <optional>true</optional>
        </dependency>

        <!-- 5. Testing Suite: Spring Boot Test, Project Reactor Test & WireMock -->
        <dependency>
            <groupId>org.springframework.boot</groupId>
            <artifactId>spring-boot-starter-test</artifactId>
            <scope>test</scope>
        </dependency>
        <dependency>
            <groupId>io.projectreactor</groupId>
            <artifactId>reactor-test</artifactId>
            <scope>test</scope>
        </dependency>
        <dependency>
            <groupId>org.wiremock</groupId>
            <artifactId>wiremock-standalone</artifactId>
            <version>3.9.1</version>
            <scope>test</scope>
        </dependency>
    </dependencies>

    <dependencyManagement>
        <dependencies>
            <dependency>
                <groupId>org.springframework.cloud</groupId>
                <artifactId>spring-cloud-dependencies</artifactId>
                <version>${spring-cloud.version}</version>
                <type>pom</type>
                <scope>import</scope>
            </dependency>
        </dependencies>
    </dependencyManagement>

    <build>
        <plugins>
            <!-- Spring Boot Maven Plugin supporting Layered JAR extraction -->
            <plugin>
                <groupId>org.springframework.boot</groupId>
                <artifactId>spring-boot-maven-plugin</artifactId>
                <configuration>
                    <layers>
                        <enabled>true</enabled>
                    </layers>
                </configuration>
            </plugin>
            <!-- Compiler Plugin targeting Java 21 -->
            <plugin>
                <groupId>org.apache.maven.plugins</groupId>
                <artifactId>maven-compiler-plugin</artifactId>
                <version>3.13.0</version>
                <configuration>
                    <source>21</source>
                    <target>21</target>
                    <parameters>true</parameters>
                </configuration>
            </plugin>
            <!-- Surefire Plugin for Unit & Integration Tests -->
            <plugin>
                <groupId>org.apache.maven.plugins</groupId>
                <artifactId>maven-surefire-plugin</artifactId>
                <version>3.3.1</version>
            </plugin>
        </plugins>
    </build>
</project>
```

### 3.3. Cảnh báo & Biện pháp Ngăn ngừa Xung đột Runtime (Spring MVC vs WebFlux) {#webflux-conflict-prevention}

> [!CAUTION]
> **Lỗi Xung đột Nền tảng Spring MVC vs Spring WebFlux:**  
> Spring Cloud Gateway được xây dựng chuyên biệt trên **Spring WebFlux (Project Reactor + Netty)**. Tuyệt đối **KHÔNG ĐƯỢC** thêm phụ thuộc `spring-boot-starter-web` (chứa Tomcat và Spring MVC Servlet) vào `pom.xml` của Gateway.  
> Nếu `spring-boot-starter-web` vô tình xuất hiện trên classpath, Spring Boot sẽ ưu tiên khởi chạy Servlet container (Tomcat) thay vì Netty, làm cho Spring Cloud Gateway ném ngoại lệ nghiêm trọng:  
> `Spring MVC found on classpath, which is incompatible with Spring Cloud Gateway.`  
> và dừng tiến trình ứng dụng ngay khi khởi động.

---

## 4. Đặc tả Cấu hình Route Predicates & Gateway Filters (application.yml) {#gateway-configuration}

### 4.1. Cấu hình Đa môi trường (application.yml & application-local.yml) {#multi-env-config}

Hệ thống hỗ trợ 2 profile vận hành mượt mà theo nguyên tắc The Twelve-Factor App:
1. **Profile `default` (`application.yml`):** Vận hành trong mạng Docker Compose `lms-app-net`, phân giải địa chỉ dịch vụ qua Docker DNS (`http://auth-service:8081`, `http://course-service:8082`,...).
2. **Profile `local` (`application-local.yml`):** Vận hành trực tiếp trên máy lập trình viên phục vụ phát triển & gỡ lỗi nhanh, phân giải tới `http://localhost:8081`, `http://localhost:8082`,...

### 4.2. Đặc tả Cấu hình Tuyến 6 Dịch vụ & Timeouts {#service-routes-spec}

Dưới đây là tệp cấu hình `src/main/resources/application.yml` hoàn chỉnh:

```yaml
server:
  port: 8080
  shutdown: graceful

spring:
  application:
    name: api-gateway
  lifecycle:
    timeout-per-shutdown-phase: 15s

  cloud:
    gateway:
      # =========================================================================
      # 1. GLOBAL CORS CONFIGURATION
      # =========================================================================
      globalcors:
        cors-configurations:
          '[/**]':
            allowedOrigins:
              - "http://localhost:3000"     # React SPA Dev Server
              - "http://localhost:5173"     # Vite Dev Server
              - "http://localhost:80"       # Web Container Ingress (Nginx)
              - "http://localhost"          # Standard Localhost HTTP
              - "https://lms.edu.vn"        # Production Domain
            allowedMethods:
              - GET
              - POST
              - PUT
              - DELETE
              - PATCH
              - OPTIONS
              - HEAD
            allowedHeaders:
              - Authorization
              - Content-Type
              - X-Requested-With
              - Accept
              - Origin
              - Access-Control-Request-Method
              - Access-Control-Request-Headers
              - Idempotency-Key
              - X-Device-Id
            exposedHeaders:
              - Authorization
              - Content-Disposition
              - X-Total-Count
              - Idempotency-Key
            allowCredentials: true
            maxAge: 3600                    # Preflight Cache 1 hour

      # =========================================================================
      # 2. DEFAULT ROUTE TIMEOUTS (CONNECT & RESPONSE)
      # =========================================================================
      httpclient:
        connect-timeout: 3000               # 3 seconds connect timeout
        response-timeout: 10s               # 10 seconds global response timeout
        pool:
          type: ELASTIC
          max-idle-time: 30s
          max-connections: 1000

      # =========================================================================
      # 3. ROUTE PREDICATES & FILTERS FOR 6 CORE SERVICES
      # =========================================================================
      routes:
        # -----------------------------------------------------------------------
        # ROUTE 1: Community Service - Course Reviews (Order: 1 - High Priority)
        # -----------------------------------------------------------------------
        - id: community-course-reviews-route
          uri: ${COMMUNITY_SERVICE_URL:http://community-service:8085}
          order: 1
          predicates:
            - Path=/api/v1/courses/*/reviews/**, /api/v1/courses/{id}/reviews/**
          filters:
            - AddRequestHeader=X-Gateway-Forwarded, lms-api-gateway
            - PreserveHostHeader

        # -----------------------------------------------------------------------
        # ROUTE 2: Community Service - Course Announcements (Order: 2)
        # -----------------------------------------------------------------------
        - id: community-course-announcements-route
          uri: ${COMMUNITY_SERVICE_URL:http://community-service:8085}
          order: 2
          predicates:
            - Path=/api/v1/courses/*/announcements/**, /api/v1/courses/{id}/announcements/**
          filters:
            - AddRequestHeader=X-Gateway-Forwarded, lms-api-gateway
            - PreserveHostHeader

        # -----------------------------------------------------------------------
        # ROUTE 3: Community Service - Lesson Q&A Discussions (Order: 3)
        # -----------------------------------------------------------------------
        - id: community-lesson-qa-route
          uri: ${COMMUNITY_SERVICE_URL:http://community-service:8085}
          order: 3
          predicates:
            - Path=/api/v1/lessons/*/qa/**, /api/v1/lessons/{id}/qa/**
          filters:
            - AddRequestHeader=X-Gateway-Forwarded, lms-api-gateway
            - PreserveHostHeader

        # -----------------------------------------------------------------------
        # ROUTE 4: Auth & Identity Service (Order: 10)
        # -----------------------------------------------------------------------
        - id: auth-service-route
          uri: ${AUTH_SERVICE_URL:http://auth-service:8081}
          order: 10
          predicates:
            - Path=/api/v1/auth/**, /api/v1/users/**, /api/v1/admin/users/**, /api/v1/admin/audit-logs/**
          filters:
            - AddRequestHeader=X-Gateway-Forwarded, lms-api-gateway
            - PreserveHostHeader

        # -----------------------------------------------------------------------
        # ROUTE 5: Course & Content Service (Order: 20)
        # -----------------------------------------------------------------------
        - id: course-service-route
          uri: ${COURSE_SERVICE_URL:http://course-service:8082}
          order: 20
          predicates:
            - Path=/api/v1/courses/**, /api/v1/categories/**, /api/v1/instructor/courses/**, /api/v1/admin/courses/**, /api/v1/admin/categories/**
          filters:
            - AddRequestHeader=X-Gateway-Forwarded, lms-api-gateway
            - PreserveHostHeader

        # -----------------------------------------------------------------------
        # ROUTE 6: Enrollment & Progress Service (Order: 30)
        # -----------------------------------------------------------------------
        - id: enrollment-service-route
          uri: ${ENROLLMENT_SERVICE_URL:http://enrollment-service:8083}
          order: 30
          predicates:
            - Path=/api/v1/enrollments/**, /api/v1/me/enrollments/**, /api/v1/lessons/**, /api/v1/certificates/**, /api/v1/progress/**
          filters:
            - AddRequestHeader=X-Gateway-Forwarded, lms-api-gateway
            - PreserveHostHeader

        # -----------------------------------------------------------------------
        # ROUTE 7: Assessment Service (Order: 40)
        # -----------------------------------------------------------------------
        - id: assessment-service-route
          uri: ${ASSESSMENT_SERVICE_URL:http://assessment-service:8084}
          order: 40
          predicates:
            - Path=/api/v1/quizzes/**, /api/v1/instructor/quizzes/**, /api/v1/instructor/questions/**
          filters:
            - AddRequestHeader=X-Gateway-Forwarded, lms-api-gateway
            - PreserveHostHeader

        # -----------------------------------------------------------------------
        # ROUTE 8: Notification Service (Order: 50)
        # -----------------------------------------------------------------------
        - id: notification-service-route
          uri: ${NOTIFICATION_SERVICE_URL:http://notification-service:8086}
          order: 50
          predicates:
            - Path=/api/v1/notifications/**
          filters:
            - AddRequestHeader=X-Gateway-Forwarded, lms-api-gateway
            - PreserveHostHeader

# ===============================================================================
# 4. MANAGEMENT & ACTUATOR CONFIGURATION
# ===============================================================================
management:
  endpoints:
    web:
      exposure:
        include: health,info,metrics,gateway
      base-path: /actuator
  endpoint:
    health:
      show-details: always
      probes:
        enabled: true
    gateway:
      enabled: true
  health:
    gateway:
      enabled: true

# ===============================================================================
# 5. LOGGING CONFIGURATION
# ===============================================================================
logging:
  level:
    root: INFO
    org.springframework.cloud.gateway: INFO
    org.springframework.http.server.reactive: INFO
    org.springframework.web.reactive: INFO
    reactor.netty: INFO
    com.lms.gateway: DEBUG
```

Tệp `src/main/resources/application-local.yml` dành cho môi trường máy dev cá nhân:

```yaml
# ===============================================================================
# LOCAL ENVIRONMENT OVERRIDES (Trực tiếp trên Host máy lập trình viên)
# ===============================================================================
spring:
  cloud:
    gateway:
      routes:
        - id: community-course-reviews-route
          uri: http://localhost:8085
        - id: community-course-announcements-route
          uri: http://localhost:8085
        - id: community-lesson-qa-route
          uri: http://localhost:8085
        - id: auth-service-route
          uri: http://localhost:8081
        - id: course-service-route
          uri: http://localhost:8082
        - id: enrollment-service-route
          uri: http://localhost:8083
        - id: assessment-service-route
          uri: http://localhost:8084
        - id: notification-service-route
          uri: http://localhost:8086
```

### 4.3. Cấu hình Netty Connection Pool & Tối ưu I/O Non-blocking {#netty-tuning}

Để đảm bảo Gateway không bị nghẽn socket hoặc cạn kiệt file descriptors khi chịu tải lớn:
* **Elastic Pool:** Thiết lập `pool.type: ELASTIC` cho phép Netty tự động mở rộng kênh kết nối khi lượng truy cập tăng vọt và thu hẹp khi hệ thống nhàn rỗi.
* **Thời gian nhàn rỗi tối đa:** `max-idle-time: 30s` giải phóng sớm các socket không hoạt động.
* **Timeout phản hồi:** Áp dụng `response-timeout: 10s` ngăn chặn việc các request chậm từ một microservice giữ chặt kết nối của Gateway, gây cạn kiệt bộ nhớ đệm.

### 4.4. Hiện thực hóa Tuyến bằng Java DSL RouteLocator (GatewayRouteConfig.java) {#java-dsl-routes}

Bên cạnh khai báo qua YAML, Gateway cung cấp cấu hình bằng **Java Fluent DSL** qua `RouteLocatorBuilder`. Đây là giải pháp tiêu chuẩn cấp doanh nghiệp (Enterprise Standard) hỗ trợ kiểm tra kiểu tĩnh (Type-safe) và dễ dàng viết Unit Test:

```java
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
```

---

## 5. Thiết kế Cơ chế CORS & Lọc Bảo vệ Ingress (CORS & Ingress Security) {#cors-and-security}

### 5.1. Nguyên lý Xử lý CORS trong Kiến trúc Phản ứng Reactive Netty {#cors-principles}

Khi trình duyệt người dùng (React SPA chạy tại `http://localhost:3000` hoặc `http://localhost:80`) gửi các request có phương thức thay đổi trạng thái (`POST`, `PUT`, `DELETE`) hoặc đính kèm header tùy biến (`Authorization: Bearer <token>`), trình duyệt sẽ tự động gửi trước một request **CORS Preflight HTTP `OPTIONS`**.

Nếu Gateway không cấu hình CORS chính xác:
1. Yêu cầu `OPTIONS` bị trả về `403 Forbidden` hoặc `404 Not Found`, khiến ứng dụng Web bị treo hoàn toàn.
2. Nếu cả Gateway và downstream microservice cùng thêm header `Access-Control-Allow-Origin`, trình duyệt sẽ phát hiện lỗi **Duplicate Header** (`The 'Access-Control-Allow-Origin' header contains multiple values`) và từ chối xử lý dữ liệu.

**Giải pháp:** Quản lý CORS tập trung duy nhất tại tầng API Gateway, đảm bảo tính nhất quán trên toàn bộ 6 microservices.

### 5.2. Cấu hình Khai báo CORS (Declarative YAML CORS) {#declarative-cors}

Như đã cấu hình tại mục 4.2 (`spring.cloud.gateway.globalcors`), toàn bộ các mẫu đường dẫn `[/**]` đều tự động chấp thuận các origin hợp lệ, cho phép gửi kèm cookie/credentials (`allowCredentials: true`) và lưu bộ nhớ đệm kết quả preflight trong 3600 giây (`maxAge: 3600`).

### 5.3. Cấu hình CORS Tùy biến bằng Lớp WebFilter (CorsConfig.java) {#cors-webfilter}

Để gia cố bảo mật cấp mã nguồn và hỗ trợ linh hoạt các biến môi trường động:

```java
package com.lms.gateway.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.reactive.CorsWebFilter;
import org.springframework.web.cors.reactive.UrlBasedCorsConfigurationSource;

import java.util.Arrays;
import java.util.List;

@Configuration
public class CorsConfig {

    @Bean
    public CorsWebFilter corsWebFilter() {
        CorsConfiguration corsConfig = new CorsConfiguration();
        
        // 1. Cho phép các Origins hợp lệ của Hệ sinh thái LMS
        corsConfig.setAllowedOrigins(List.of(
            "http://localhost:3000",
            "http://localhost:5173",
            "http://localhost:80",
            "http://localhost",
            "https://lms.edu.vn"
        ));
        
        // 2. Chấp thuận toàn bộ các HTTP Methods chuẩn RESTful
        corsConfig.setAllowedMethods(Arrays.asList("GET", "POST", "PUT", "DELETE", "PATCH", "OPTIONS", "HEAD"));
        
        // 3. Cho phép các Headers tiêu chuẩn và nghiệp vụ LMS
        corsConfig.setAllowedHeaders(Arrays.asList(
            "Authorization",
            "Content-Type",
            "X-Requested-With",
            "Accept",
            "Origin",
            "Access-Control-Request-Method",
            "Access-Control-Request-Headers",
            "Idempotency-Key",
            "X-Device-Id"
        ));
        
        // 4. Phơi bày các Headers phản hồi cho Frontend
        corsConfig.setExposedHeaders(Arrays.asList(
            "Authorization",
            "Content-Disposition",
            "X-Total-Count",
            "Idempotency-Key"
        ));
        
        // 5. Cho phép truyền nhận Cookie / JWT Token
        corsConfig.setAllowCredentials(true);
        corsConfig.setMaxAge(3600L); // 1 giờ

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", corsConfig);
        
        return new CorsWebFilter(source);
    }
}
```

### 5.4. Bộ Lọc Chặn Tuyến Nội bộ & Chuẩn hóa Lỗi RFC 7807 (InternalAccessBlockFilter.java) {#internal-block-filter}

Bộ lọc toàn cục `InternalAccessBlockFilter` chạy ở mức ưu tiên cao nhất (`Ordered.HIGHEST_PRECEDENCE`), chặn đứng các yêu cầu `/internal/**` từ bên ngoài Internet và trả về JSON chuẩn RFC 7807 Problem Details ([ADR-009](adr/ADR-009.md)):

```java
package com.lms.gateway.filter;

import org.springframework.core.Ordered;
import org.springframework.core.io.buffer.DataBuffer;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.http.server.reactive.ServerHttpResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import org.springframework.web.server.WebFilter;
import org.springframework.web.server.WebFilterChain;
import reactor.core.publisher.Mono;

import java.nio.charset.StandardCharsets;
import java.time.Instant;

@Component
public class InternalAccessBlockFilter implements WebFilter, Ordered {

    private static final String INTERNAL_PATH_PREFIX = "/internal/";

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, WebFilterChain chain) {
        ServerHttpRequest request = exchange.getRequest();
        String path = request.getURI().getPath();

        // Kiểm tra xem URI có cố ý truy cập vào phân vùng /internal/** không
        if (path.startsWith(INTERNAL_PATH_PREFIX)) {
            ServerHttpResponse response = exchange.getResponse();
            response.setStatusCode(HttpStatus.FORBIDDEN);
            response.getHeaders().setContentType(MediaType.valueOf("application/problem+json"));
            response.getHeaders().set(HttpHeaders.CACHE_CONTROL, "no-store");

            // Xây dựng RFC 7807 Problem Details Payload
            String problemJson = String.format("""
                {
                  "type": "https://lms.edu.vn/errors/forbidden",
                  "title": "Access Denied",
                  "status": 403,
                  "detail": "Direct access to internal inter-service endpoints via API Gateway is strictly prohibited.",
                  "instance": "%s",
                  "timestamp": "%s"
                }
                """, path, Instant.now().toString());

            byte[] bytes = problemJson.getBytes(StandardCharsets.UTF_8);
            DataBuffer buffer = response.bufferFactory().wrap(bytes);
            return response.writeWith(Mono.just(buffer));
        }

        return chain.filter(exchange);
    }

    @Override
    public int getOrder() {
        // Thực thi trước toàn bộ các filters và predicates thông thường
        return Ordered.HIGHEST_PRECEDENCE;
    }
}
```

---

## 6. Giám sát Sức Khỏe & Endpoint /actuator/health (Health Monitoring) {#health-monitoring}

### 6.1. Cấu hình Phơi bày Spring Boot Actuator An toàn {#actuator-config}

* Endpoint `/actuator/health` phơi bày công khai để phục vụ Docker Healthcheck và các công cụ giám sát (Uptime Kuma, Prometheus, Admin Console `UC-ADM-08`).
* Các endpoint quản trị nhạy cảm (`/actuator/env`, `/actuator/beans`, `/actuator/shutdown`) bị ẩn hoàn toàn để bảo vệ an toàn thông tin hệ thống.

### 6.2. Bộ Chỉ báo Sức khỏe Dịch vụ Hạ nguồn (DownstreamServicesHealthIndicator.java) {#downstream-health-indicator}

Gateway sử dụng `ReactiveHealthIndicator` kết hợp `WebClient` non-blocking để kiểm tra đồng thời trạng thái hoạt động của cả 6 microservices backend mà không gây nghẽn luồng Netty EventLoop:

```java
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
```

### 6.3. Endpoint Ping Trọng lượng nhẹ cho Liveness Probe {#ping-endpoint}

Bổ sung một route ping trực tiếp tại Gateway phục vụ Docker container liveness probe siêu tốc (< 1ms):

```java
package com.lms.gateway.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Mono;

import java.time.Instant;
import java.util.Map;

@RestController
public class PingController {

    @GetMapping("/ping")
    public Mono<ResponseEntity<Map<String, Object>>> ping() {
        return Mono.just(ResponseEntity.ok(Map.of(
            "service", "lms-api-gateway",
            "status", "PONG",
            "timestamp", Instant.now().toString()
        )));
    }
}
```

---

## 7. Thiết kế Dockerfile Đa Tầng Chuẩn Production (Multi-Stage Dockerfile) {#dockerfile-design}

### 7.1. Chiến lược Tối ưu hóa Lớp (Layered JAR Extraction) {#dockerfile-strategy}

Nhằm đạt được hiệu năng triển khai tối ưu, Dockerfile áp dụng kỹ thuật **Multi-Stage Build** kết hợp trích xuất lớp **Layered JAR** của Spring Boot 3.3+:
1. **Tách biệt Dependencies và Application Code:** Các thư viện dependencies của bên thứ 3 (Spring Cloud, Netty, Reactor) hiếm khi thay đổi sẽ được lưu trữ ở các layer Docker phía dưới, giúp Docker Engine tái sử dụng cache 100% trong những lần build tiếp theo.
2. **Bảo mật Non-root User:** Khởi tạo user hệ thống `spring` (`uid=10001`) và group `spring` (`gid=10001`), loại bỏ hoàn toàn nguy cơ leo thang đặc quyền (Privilege Escalation).
3. **Bộ nhớ RAM Cực tiểu:** Cấu hình `-XX:MaxRAMPercentage=75.0` giúp JVM tự động co giãn bộ nhớ theo cấu hình giới hạn RAM của container trong Docker Compose mà không gây lỗi OOMKilled.

### 7.2. Nội dung Tệp Dockerfile Chuẩn Eclipse Temurin 21 JRE {#dockerfile-content}

```dockerfile
# ==============================================================================
# STAGE 1: Build Application & Extract JAR Layers
# ==============================================================================
FROM eclipse-temurin:21-jdk-alpine AS builder
WORKDIR /workspace

# Cài đặt công cụ cần thiết
RUN apk add --no-cache curl

# Tận dụng Docker layer cache cho Maven dependencies
COPY pom.xml .
COPY .mvn .mvn
COPY mvnw .
RUN chmod +x ./mvnw && ./mvnw dependency:go-offline -B

# Copy toàn bộ mã nguồn và biên dịch ứng dụng
COPY src src
RUN ./mvnw clean package -DskipTests -B

# Trích xuất Spring Boot Layered JAR
RUN java -Djarmode=layertools -jar target/*.jar extract --destination extracted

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

# Copy các lớp mã nguồn từ builder stage theo thứ tự biến động tăng dần
COPY --from=builder --chown=spring:spring /workspace/extracted/dependencies/ ./
COPY --from=builder --chown=spring:spring /workspace/extracted/spring-boot-loader/ ./
COPY --from=builder --chown=spring:spring /workspace/extracted/snapshot-dependencies/ ./
COPY --from=builder --chown=spring:spring /workspace/extracted/application/ ./

USER spring:spring

EXPOSE 8080

# Cấu hình Healthcheck định kỳ 15 giây
HEALTHCHECK --interval=15s --timeout=3s --start-period=20s --retries=3 \
  CMD wget --no-verbose --tries=1 --spider http://localhost:8080/actuator/health || exit 1

# Khởi chạy ứng dụng qua JarLauncher với JVM Tuning
ENTRYPOINT ["/usr/bin/dumb-init", "--", "java", \
  "-XX:+UseContainerSupport", \
  "-XX:MaxRAMPercentage=75.0", \
  "-XX:+ExitOnOutOfMemoryError", \
  "-Djava.security.egd=file:/dev/./urandom", \
  "org.springframework.boot.loader.launch.JarLauncher"]
```

### 7.3. Tệp Cấu hình Bỏ qua .dockerignore {#dockerignore-content}

```text
.git
.github
.gitignore
.idea
.vscode
target/
*.log
*.iml
.DS_Store
Thumbs.db
```

### 7.4. Tích hợp vào docker-compose.yml Tầng lms-edge-net & lms-app-net {#docker-compose-integration}

Đoạn cấu hình bổ sung `api-gateway` vào tệp hạ tầng [DES-003](DES-003_Infrastructure_Deployment.md):

```yaml
  api-gateway:
    build:
      context: ../api-gateway
      dockerfile: Dockerfile
    container_name: lms-api-gateway
    restart: unless-stopped
    ports:
      - "8080:8080"
    environment:
      - SPRING_PROFILES_ACTIVE=default
      - AUTH_SERVICE_URL=http://auth-service:8081
      - COURSE_SERVICE_URL=http://course-service:8082
      - ENROLLMENT_SERVICE_URL=http://enrollment-service:8083
      - ASSESSMENT_SERVICE_URL=http://assessment-service:8084
      - COMMUNITY_SERVICE_URL=http://community-service:8085
      - NOTIFICATION_SERVICE_URL=http://notification-service:8086
    networks:
      - lms-edge-net
      - lms-app-net
    depends_on:
      redis:
        condition: service_healthy
    deploy:
      resources:
        limits:
          cpus: '1.0'
          memory: 384M
        reservations:
          cpus: '0.25'
          memory: 128M
```

---

## 8. Đường ống Tự Động Hóa CI/CD GitHub Actions (CI Workflow) {#cicd-workflow}

### 8.1. Sơ đồ Luồng Thực thi Workflow CI {#ci-flow-diagram}

```mermaid
flowchart TD
    PushEvent["Push / PR to main/develop<br/>paths: 'api-gateway/**'"] --> JobTest["1. Job: build-and-test"]
    
    subgraph JobTest["Job 1: Build & Verify"]
        SetupJDK["Setup Java 21 LTS (Temurin)"]
        CacheMvn["Cache Maven Dependencies (~/.m2)"]
        CompileRun["mvn clean verify -B"]
        UploadTestReport["Upload Surefire Test Reports"]
    end

    JobTest --> JobDocker["2. Job: docker-smoke-test"]

    subgraph JobDocker["Job 2: Docker Build & Smoke Test"]
        SetupBuildx["Setup Docker Buildx"]
        BuildImage["docker build -t lms-api-gateway:test ."]
        RunContainer["docker run -d -p 8080:8080 --name test-gw lms-api-gateway:test"]
        WaitReady["Wait for Container Health (20s)"]
        CurlHealth["curl -f http://localhost:8080/actuator/health"]
        CurlPing["curl -f http://localhost:8080/ping"]
    end

    JobDocker --> StatusCheck["GitHub Check: All Passed!"]
```

### 8.2. Đặc tả Chi tiết Workflow .github/workflows/api-gateway-ci.yml {#ci-workflow-yaml}

```yaml
name: API Gateway CI

on:
  push:
    branches: [ "main", "develop" ]
    paths:
      - 'api-gateway/**'
      - '.github/workflows/api-gateway-ci.yml'
  pull_request:
    branches: [ "main", "develop" ]
    paths:
      - 'api-gateway/**'
      - '.github/workflows/api-gateway-ci.yml'

jobs:
  build-and-test:
    name: Build & Unit/Integration Tests
    runs-on: ubuntu-latest

    steps:
      - name: Checkout Code
        uses: actions/checkout@v4

      - name: Setup Java 21 LTS (Eclipse Temurin)
        uses: actions/setup-java@v4
        with:
          distribution: 'temurin'
          java-version: '21'
          cache: 'maven'

      - name: Compile and Run Tests
        working-directory: api-gateway
        run: mvn clean verify -B

      - name: Publish Test Results
        if: always()
        uses: actions/upload-artifact@v4
        with:
          name: surefire-reports
          path: api-gateway/target/surefire-reports/
          retention-days: 7

  docker-smoke-test:
    name: Docker Build & Smoke Test
    needs: build-and-test
    runs-on: ubuntu-latest

    steps:
      - name: Checkout Code
        uses: actions/checkout@v4

      - name: Set up Docker Buildx
        uses: docker/setup-buildx-action@v3

      - name: Build Docker Image
        working-directory: api-gateway
        run: |
          docker build -t lms-api-gateway:${{ github.sha }} .

      - name: Run Container & Smoke Test
        working-directory: api-gateway
        run: |
          docker run -d --name test-gateway -p 8080:8080 lms-api-gateway:${{ github.sha }}
          
          echo "Waiting 15 seconds for API Gateway to boot up..."
          sleep 15
          
          docker ps
          
          echo "Testing /ping endpoint..."
          curl -f -s http://localhost:8080/ping | grep "PONG" || exit 1
          
          echo "Testing /actuator/health endpoint..."
          curl -f -s http://localhost:8080/actuator/health | grep "UP" || exit 1
          
          echo "Testing Internal Route Guard (must return 403)..."
          HTTP_CODE=$(curl -s -o /dev/null -w "%{http_code}" http://localhost:8080/internal/courses/123)
          if [ "$HTTP_CODE" -ne 403 ]; then
            echo "Security violation: /internal/** returned $HTTP_CODE instead of 403!"
            exit 1
          fi
          
          echo "Smoke test passed with 100% success!"

      - name: Clean up Docker Container
        if: always()
        run: |
          docker stop test-gateway || true
          docker rm test-gateway || true
```

---

## 9. Quy trình Thực Hiện Từng Bước (Step-by-Step Implementation SOP) {#step-by-step-guide}

Dưới đây là cẩm nang hướng dẫn thao tác từng bước dành cho kỹ sư phát triển để thiết lập và đưa API Gateway vào hoạt động:

### Bước 1: Khởi tạo Repository & Cấu trúc Thư mục {#step-1-init}

1. Điều hướng vào thư mục gốc của dự án LMS:
   ```bash
   mkdir api-gateway
   cd api-gateway
   ```
2. Khởi tạo cấu trúc cây thư mục chuẩn:
   ```bash
   mkdir -p src/main/java/com/lms/gateway/config
   mkdir -p src/main/java/com/lms/gateway/filter
   mkdir -p src/main/java/com/lms/gateway/health
   mkdir -p src/main/java/com/lms/gateway/controller
   mkdir -p src/main/resources
   mkdir -p src/test/java/com/lms/gateway
   mkdir -p src/test/resources
   mkdir -p .github/workflows
   ```

### Bước 2: Thiết lập pom.xml & Xác minh Dependencies {#step-2-pom}

1. Tạo tệp `pom.xml` tại thư mục gốc `api-gateway/` và dán toàn bộ nội dung từ [Mục 3.2](#pom-xml-spec).
2. Kiểm tra tính hợp lệ của tệp cấu hình Maven:
   ```bash
   mvn dependency:resolve
   ```
   *Xác nhận: Không có xung đột `spring-boot-starter-web` trên cây phụ thuộc.*

### Bước 3: Soạn thảo Cấu hình application.yml & application-local.yml {#step-3-yaml}

1. Tạo tệp `src/main/resources/application.yml` và dán nội dung từ [Mục 4.2](#service-routes-spec).
2. Tạo tệp `src/main/resources/application-local.yml` phục vụ chạy trực tiếp trên máy local.

### Bước 4: Viết Mã Nguồn Java Core {#step-4-java-code}

1. **Lớp khởi động `ApiGatewayApplication.java`:**
   ```java
   package com.lms.gateway;

   import org.springframework.boot.SpringApplication;
   import org.springframework.boot.autoconfigure.SpringBootApplication;

   @SpringBootApplication
   public class ApiGatewayApplication {
       public static void main(String[] args) {
           SpringApplication.run(ApiGatewayApplication.class, args);
       }
   }
   ```
2. **Lớp cấu hình CORS `CorsConfig.java`:** Tạo tại `src/main/java/com/lms/gateway/config/CorsConfig.java` theo [Mục 5.3](#cors-webfilter).
3. **Bộ lọc chặn nội bộ `InternalAccessBlockFilter.java`:** Tạo tại `src/main/java/com/lms/gateway/filter/InternalAccessBlockFilter.java` theo [Mục 5.4](#internal-block-filter).
4. **Bộ chỉ báo sức khỏe `DownstreamServicesHealthIndicator.java`:** Tạo tại `src/main/java/com/lms/gateway/health/DownstreamServicesHealthIndicator.java` theo [Mục 6.2](#downstream-health-indicator).
5. **Bộ điều khiển `PingController.java`:** Tạo tại `src/main/java/com/lms/gateway/controller/PingController.java` theo [Mục 6.3](#ping-endpoint).

### Bước 5: Viết Bộ Test Tự Động Với WebTestClient {#step-5-tests}

Tạo tệp kiểm thử `src/test/java/com/lms/gateway/RoutePredicatesTest.java` sử dụng WireMock để mô phỏng 6 microservices backend:

```java
package com.lms.gateway;

import com.github.tomakehurst.wiremock.WireMockServer;
import com.github.tomakehurst.wiremock.client.WireMock;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.reactive.AutoConfigureWebTestClient;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.reactive.server.WebTestClient;

import static com.github.tomakehurst.wiremock.client.WireMock.*;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureWebTestClient
class RoutePredicatesTest {

    @Autowired
    private WebTestClient webTestClient;

    private static WireMockServer wireMockServer;

    @BeforeAll
    static void startWireMock() {
        wireMockServer = new WireMockServer(9999);
        wireMockServer.start();
        WireMock.configureFor("localhost", 9999);

        // Mock response cho ping các dịch vụ
        stubFor(get(urlEqualTo("/api/v1/auth/ping")).willReturn(ok("AUTH_PONG")));
        stubFor(get(urlEqualTo("/api/v1/courses/ping")).willReturn(ok("COURSE_PONG")));
        stubFor(get(urlEqualTo("/api/v1/enrollments/ping")).willReturn(ok("ENROLLMENT_PONG")));
        stubFor(get(urlEqualTo("/api/v1/quizzes/ping")).willReturn(ok("ASSESSMENT_PONG")));
        stubFor(get(urlEqualTo("/api/v1/courses/1/reviews/ping")).willReturn(ok("COMMUNITY_PONG")));
        stubFor(get(urlEqualTo("/api/v1/notifications/ping")).willReturn(ok("NOTIFICATION_PONG")));
    }

    @AfterAll
    static void stopWireMock() {
        if (wireMockServer != null) {
            wireMockServer.stop();
        }
    }

    @DynamicPropertySource
    static void configureProperties(DynamicPropertyRegistry registry) {
        String mockUrl = "http://localhost:9999";
        registry.add("AUTH_SERVICE_URL", () -> mockUrl);
        registry.add("COURSE_SERVICE_URL", () -> mockUrl);
        registry.add("ENROLLMENT_SERVICE_URL", () -> mockUrl);
        registry.add("ASSESSMENT_SERVICE_URL", () -> mockUrl);
        registry.add("COMMUNITY_SERVICE_URL", () -> mockUrl);
        registry.add("NOTIFICATION_SERVICE_URL", () -> mockUrl);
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
        webTestClient.options().uri("/api/v1/courses/ping")
            .header("Origin", "http://localhost:3000")
            .header("Access-Control-Request-Method", "GET")
            .exchange()
            .expectStatus().isOk()
            .expectHeader().valueEquals("Access-Control-Allow-Origin", "http://localhost:3000")
            .expectHeader().valueEquals("Access-Control-Allow-Credentials", "true");
    }
}
```

Thực thi kiểm thử tự động:
```bash
mvn test
```
*Kỳ vọng: Toàn bộ các test cases đều đạt trạng thái `BUILD SUCCESS`.*

### Bước 6: Soạn Thảo Dockerfile & Build Image Thử Nghiệm {#step-6-docker}

1. Tạo tệp `Dockerfile` theo [Mục 7.2](#dockerfile-content).
2. Tạo tệp `.dockerignore` theo [Mục 7.3](#dockerignore-content).
3. Đóng gói và chạy thử nghiệm Docker:
   ```bash
   docker build -t lms-api-gateway:latest .
   docker run -d --name lms-api-gateway-test -p 8080:8080 lms-api-gateway:latest
   ```

### Bước 7: Thiết lập GitHub Actions & Kích hoạt Pipeline {#step-7-ci}

1. Tạo tệp `.github/workflows/api-gateway-ci.yml` theo [Mục 8.2](#ci-workflow-yaml).
2. Thực hiện commit và push mã nguồn lên GitHub:
   ```bash
   git add .
   git commit -m "feat(gateway): initialize spring cloud gateway with route predicates, cors, actuator and docker ci"
   git push origin develop
   ```
3. Truy cập thẻ **Actions** trên GitHub Repository để quan sát tiến trình build tự động.

### Bước 8: Kiểm thử Chuyển tiếp Request Ping tới 6 Services (Acceptance Test) {#step-8-acceptance-test}

Khởi động toàn bộ cụm hạ tầng qua Docker Compose ([DES-003](DES-003_Infrastructure_Deployment.md)):
```bash
docker compose up -d
```
Tiến hành kiểm tra Acceptance Criteria theo kịch bản tại [Mục 10.2](#curl-test-scenarios).

---

## 10. Kế hoạch Kiểm Thử, Nghiệm Thu & Quản trị Rủi ro (Testing, DoD & Troubleshooting) {#testing-dod-risks}

### 10.1. Ma trận Tiêu chí Nghiệm thu (Definition of Done Verification Matrix) {#acceptance-matrix}

| Tiêu Chí Nghiệm Thu | Phương Pháp Kiểm Thử | Công Cụ Thực Hiện | Điều Kiện Vượt Qua (Pass Criteria) |
| :--- | :--- | :--- | :--- |
| **AC-1: Gateway Bootstrapping** | Kiểm tra Log container | `docker logs lms-api-gateway` | Log hiển thị `Netty started on port 8080`, không có lỗi ClassNotFound hoặc WebFlux conflict. |
| **AC-2: Forwarding 6 Services** | Gửi request Ping qua Gateway | cURL / Postman | Gateway forward tới 6 backend ports (8081-8086), nhận HTTP 200 OK với body mong đợi. |
| **AC-3: Block Internal APIs** | Gửi request tới `/internal/**` | cURL | Trả về HTTP `403 Forbidden`, `Content-Type: application/problem+json`, chặn đứng ngoài biên. |
| **AC-4: CORS Preflight** | HTTP OPTIONS mang Origin Header | cURL / Browser DevTools | Trả về HTTP `200 OK` kèm `Access-Control-Allow-Origin: http://localhost:3000`. |
| **AC-5: Actuator Health** | GET `/actuator/health` | cURL | Trả về HTTP `200 OK`, JSON `{"status": "UP"}`. |
| **AC-6: Docker & CI Pipeline** | Đóng gói & Chạy Workflow CI | GitHub Actions | Image size < 180MB, user `spring` (non-root), pipeline GitHub Actions xanh 100%. |

### 10.2. Kịch bản Đo kiểm Thực tế Bằng cURL & Postman {#curl-test-scenarios}

#### 1. Kiểm tra Liveness Ping của Gateway:
```bash
curl -i http://localhost:8080/ping
```
*Kết quả kỳ vọng:*
```http
HTTP/1.1 200 OK
Content-Type: application/json

{"service":"lms-api-gateway","status":"PONG","timestamp":"2026-09-28T10:15:30Z"}
```

#### 2. Kiểm tra Chuyển tiếp Request Ping tới 6 Microservices:
```bash
# 1. Auth Service (Port 8081)
curl -i http://localhost:8080/api/v1/auth/ping

# 2. Course Service (Port 8082)
curl -i http://localhost:8080/api/v1/courses/ping

# 3. Community Service - Sub-route Reviews (Port 8085)
curl -i http://localhost:8080/api/v1/courses/1/reviews/ping

# 4. Enrollment Service (Port 8083)
curl -i http://localhost:8080/api/v1/enrollments/ping

# 5. Assessment Service (Port 8084)
curl -i http://localhost:8080/api/v1/quizzes/ping

# 6. Notification Service (Port 8086)
curl -i http://localhost:8080/api/v1/notifications/ping
```

#### 3. Kiểm tra Chặn Truy Cập Trái Phép Tuyến Nội bộ `/internal/**`:
```bash
curl -i http://localhost:8080/internal/courses/1/structure
```
*Kết quả kỳ vọng:*
```http
HTTP/1.1 403 Forbidden
Content-Type: application/problem+json
Cache-Control: no-store

{
  "type": "https://lms.edu.vn/errors/forbidden",
  "title": "Access Denied",
  "status": 403,
  "detail": "Direct access to internal inter-service endpoints via API Gateway is strictly prohibited.",
  "instance": "/internal/courses/1/structure",
  "timestamp": "2026-09-28T10:16:00Z"
}
```

#### 4. Kiểm tra Cơ chế CORS Preflight OPTIONS:
```bash
curl -i -X OPTIONS http://localhost:8080/api/v1/courses/ping \
  -H "Origin: http://localhost:3000" \
  -H "Access-Control-Request-Method: POST" \
  -H "Access-Control-Request-Headers: Authorization,Content-Type"
```
*Kết quả kỳ vọng:*
```http
HTTP/1.1 200 OK
Access-Control-Allow-Origin: http://localhost:3000
Access-Control-Allow-Methods: GET,POST,PUT,DELETE,PATCH,OPTIONS,HEAD
Access-Control-Allow-Headers: Authorization,Content-Type
Access-Control-Allow-Credentials: true
Access-Control-Max-Age: 3600
```

#### 5. Kiểm tra Endpoint Giám sát `/actuator/health`:
```bash
curl -i http://localhost:8080/actuator/health
```
*Kết quả kỳ vọng:*
```http
HTTP/1.1 200 OK
Content-Type: application/vnd.spring-boot.actuator.v3+json

{
  "status": "UP",
  "components": {
    "downstreamServices": {
      "status": "UP",
      "details": {
        "auth-service": "UP",
        "course-service": "UP",
        "enrollment-service": "UP",
        "assessment-service": "UP",
        "community-service": "UP",
        "notification-service": "UP"
      }
    },
    "gateway": {
      "status": "UP"
    }
  }
}
```

### 10.3. Bảng Xử lý Sự cố & Khắc phục Lỗi Thường gặp (Troubleshooting Guide) {#troubleshooting-guide}

| Mã Lỗi / Triệu Chứng | Nguyên Nhân Kỹ Thuật | Biện Pháp Khắc Phục Triệt Để |
| :--- | :--- | :--- |
| **`Spring MVC found on classpath`** | Vô tình import `spring-boot-starter-web` vào `pom.xml` của Gateway. | Loại bỏ phụ thuộc `spring-boot-starter-web`, chỉ sử dụng `spring-cloud-starter-gateway` và `spring-boot-starter-webflux`. |
| **`502 Bad Gateway` / `Connection Refused`** | Cấu hình URI là `http://localhost:8081` khi chạy trong Docker Compose. | Đổi URI sang tên service Docker DNS: `http://auth-service:8081`. Đảm bảo container Gateway đã join mạng `lms-app-net`. |
| **Route Reviews chuyển nhầm vào Course Service** | Thứ tự route con chưa được ưu tiên, wildcard `/api/v1/courses/**` đè lên route con. | Đặt `order: 1` cho route `community-course-reviews` và `order: 20` cho `course-service-route`. |
| **Lỗi CORS Duplicate Header** | Cả Gateway và Backend Service đều add header `Access-Control-Allow-Origin`. | Xóa cấu hình CORS tại backend microservices, chỉ duy trì cấu hình tập trung tại Gateway; hoặc thêm filter `DedupeResponseHeader=Access-Control-Allow-Origin` vào Gateway route. |
| **Container bị dừng với mã exit 137 (OOMKilled)** | Cấp phát giới hạn RAM quá thấp hoặc không bật cờ tối ưu hóa bộ nhớ Netty. | Nâng giới hạn RAM trong `docker-compose.yml` lên tối thiểu 256MB–384MB và bật `-XX:MaxRAMPercentage=75.0`. |
| **`/internal/**` vẫn trả về 404 thay vì 403** | Bộ lọc `InternalAccessBlockFilter` chưa được gán `Ordered.HIGHEST_PRECEDENCE`. | Đảm bảo lớp filter implement `Ordered` và trả về `Ordered.HIGHEST_PRECEDENCE` để ngắt chuỗi trước khi so khớp Route Locator. |
