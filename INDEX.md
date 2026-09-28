---
id: INDEX
type: index
title: Bản Đồ Chỉ Mục Tài Liệu Toàn Dự Án LMS Microservices & API Gateway
status: active
version: 1.0
last_updated: 2026-09-28
relates_to: [DES-005, GUIDE-README, GUIDE-SKILLS]
---

# Bản Đồ Chỉ Mục Tài Liệu Toàn Dự Án (Project Documentation Index)

> **Cơ quan quản lý:** Hệ thống Tài liệu Kỹ thuật Chuẩn hóa LMS (Documentation Management System).  
> **Quy chuẩn tuân thủ:** [`documentation-management.md`](.agents/rules/documentation-management.md).  
> **Mục tiêu:** Cung cấp điểm tra cứu tập trung duy nhất (Single Source of Truth) cho toàn bộ tài liệu kiến trúc, thiết kế kỹ thuật, quy trình thao tác chuẩn (SOP), cẩm nang kỹ năng AI và danh mục quyết định kiến trúc (ADR) trong hệ sinh thái LMS Microservices.

---

## Mục lục (Table of Contents) {#table-of-contents}

* 1. [Quy Ước Định Danh & Cấu Trúc Thứ Bậc](#naming-and-hierarchy)
* 2. [Bản Đồ Tài Liệu Trong Repository API Gateway](#workspace-documents)
* 3. [Bản Đồ Tham Chiếu Kiến Trúc Toàn Hệ Sinh Thái LMS](#global-lms-references)
  * 3.1. [Tài Liệu Yêu Cầu & Thiết Kế Tổng Thể](#system-specs-designs)
  * 3.2. [Danh Mục Quyết Định Kiến Trúc Cốt Lõi (Architecture Decision Records — ADR)](#adr-catalog)
* 4. [Chỉ Mục Hệ Thống AI Skills (.agents/skills)](#ai-skills-catalog)
* 5. [Chỉ Mục Quy Tắc AI Rules (.agents/rules)](#ai-rules-catalog)
* 6. [Quy Trình Duy Trì & Kiểm Thử Tính Toàn Vẹn Chỉ Mục](#index-maintenance)

---

## 1. Quy Ước Định Danh & Cấu Trúc Thứ Bậc {#naming-and-hierarchy}

Mọi tài liệu trong dự án được quản lý theo mô hình phân cấp nghiêm ngặt:

```text
INDEX.md (Bản đồ chỉ mục toàn cục)
   ↓
Tài liệu Chuyên ngành (Document ID: DES-*, GUIDE-*, ADR-*, REQ-*, SPEC-*)
   ↓
Mục lục Nội bộ (Document Table of Contents)
   ↓
Phần nội dung với Anchor Ổn định ({#section-anchor})
```

### Quy Ước Tiền Tố Mã Định Danh (Document ID Prefixes):
* `REQ-*`: Đặc tả yêu cầu phần mềm chức năng & phi chức năng (Requirement Specification).
* `SPEC-*`: Đặc tả mục tiêu, phạm vi & tổng quan kỹ thuật (System Specification).
* `DES-*`: Tài liệu thiết kế kiến trúc hệ thống & thiết kế dịch vụ chi tiết (Design Document).
* `ADR-*`: Quyết định kiến trúc cốt lõi đã chốt (Architecture Decision Record).
* `GUIDE-*`: Cẩm nang hướng dẫn sử dụng, phát triển & vận hành (Engineering Guide).
* `REF-*`: Tài liệu tham chiếu, quy tắc hệ thống & ngữ cảnh dự án (Reference Document).
* `SOP-*`: Quy trình thao tác chuẩn từng bước (Standard Operating Procedure).

---

## 2. Bản Đồ Tài Liệu Trong Repository API Gateway {#workspace-documents}

Bảng chỉ mục các tài liệu kỹ thuật trực tiếp nằm trong mã nguồn của dịch vụ `lms-api-gateway`:

| Document ID | Loại Tài Liệu | Tiêu Đề Tài Liệu | Trạng Thái | Phiên Bản | Tệp Tin (File Path) | Tóm Tắt Nội Dung |
| :--- | :--- | :--- | :---: | :---: | :--- | :--- |
| **`INDEX`** | `index` | Bản Đồ Chỉ Mục Tài Liệu Toàn Dự Án | `active` | 1.0 | [`INDEX.md`](INDEX.md) | Chỉ mục trung tâm quản lý bản đồ tài liệu, ADRs và AI skills. |
| **`GUIDE-README`** | `guide` | LMS API Gateway — Cửa Ngõ Điều Hướng & Bảo Vệ Tầng Biên | `active` | 1.0 | [`README.md`](README.md) | Tài liệu tổng quan dự án, kiến trúc mạng Ingress, cấu hình local/docker, test cURL. |
| **`GUIDE-SKILLS`** | `guide` | Cẩm Nang Vận Hành & Khai Thác Hệ Thống AI Skills | `active` | 1.0 | [`skills_guide.md`](skills_guide.md) | Hướng dẫn chi tiết 9 kỹ năng AI chuyên gia, nguyên tắc Karpathy và quy trình phối hợp. |
| **`DES-005`** | `design` | Thiết kế Kỹ thuật & Quy trình Triển khai API Gateway & Route Predicates | `active` | 1.0 | [`DES-005_API_Gateway_Setup.md`](DES-005_API_Gateway_Setup.md) | Đặc tả kỹ thuật chi tiết 1.600 dòng: Reactive Netty, Route Predicates, CORS, Health, Docker, CI. |

---

## 3. Bản Đồ Tham Chiếu Kiến Trúc Toàn Hệ Sinh Thái LMS {#global-lms-references}

### 3.1. Tài Liệu Yêu Cầu & Thiết Kế Tổng Thể {#system-specs-designs}

Các tài liệu nền tảng định hình toàn bộ hệ thống 6 microservices và API Gateway:

| Document ID | Loại | Tiêu Đề & Phạm Vi | Trạng Thái | Đường Dẫn Tham Chiếu Quy Ước | Bounded Context Liên Quan |
| :--- | :--- | :--- | :---: | :--- | :--- |
| **`SPEC-001`** | `specification` | Tổng quan Mục tiêu, Phạm vi & Kiến trúc Công nghệ LMS | `active` | `requirements/01_Overview.md` | Toàn bộ 6 services & Gateway |
| **`REQ-001`** | `requirement` | Đặc tả Yêu cầu Nghiệp vụ Phần mềm (SRS) & 39 Use Cases | `active` | `requirements/02_SRS.md` | Toàn bộ 6 services |
| **`DES-001`** | `design` | Thiết kế Kiến trúc Tổng thể C4 Model & Ma trận Giao tiếp | `active` | `design/DES-001.md` | Hệ thống phân tán toàn sàn |
| **`DES-003`** | `design` | Thiết kế Hạ tầng Triển khai Docker Compose & Mạng Độc lập | `active` | `design/DES-003_Infrastructure_Deployment.md` | `lms-edge-net` & `lms-app-net` |
| **`DES-004`** | `design` | Thiết lập Thư viện Dùng chung (Common Library Core DTOs) | `active` | `design/DES-004_Common_Library_Setup.md` | Thư viện liên service |

### 3.2. Danh Mục Quyết Định Kiến Trúc Cốt Lõi (Architecture Decision Records — ADR) {#adr-catalog}

Tất cả các quyết định kiến trúc đã được hội đồng kỹ thuật phê duyệt và có tính ràng buộc pháp lý đối với mã nguồn:

| ADR ID | Tiêu Đề Quyết Định Kiến Trúc | Trạng Thái | Bối Cảnh & Ràng Buộc Kỹ Thuật | Tác Động Đến Gateway |
| :--- | :--- | :---: | :--- | :--- |
| **`ADR-001`** | Async Event Catalog & Routing Key Naming Convention | `accepted` | Đặt tên sự kiện 3 cấp: `lms.<domain>.<entity>.<action>`. | Chuẩn hóa sự kiện hạ nguồn |
| **`ADR-002`** | Cross-service Data Consistency & Transactional Outbox Pattern | `accepted` | Sử dụng bảng `outbox_events` loại bỏ hoàn toàn Ghost Messages. | Đảm bảo tính nhất quán dữ liệu |
| **`ADR-003`** | Inter-service Synchronous Communication (Feign + Resilience4j) | `accepted` | Lời gọi đồng bộ bọc qua Circuit Breaker; phân định Fail-Closed vs Fail-Open. | Không ảnh hưởng trực tiếp (nội bộ) |
| **`ADR-004`** | Repository Organization: Multi-repo vs Monorepo | `accepted` | Lựa chọn kiến trúc Multi-repo với các repository microservice độc lập. | Định hình cấu trúc repo hiện tại |
| **`ADR-005`** | API Versioning Strategy & Ingress Routing Strategy | `accepted` | Chuẩn hóa tiền tố URI `/api/v1/**` cho mọi API công khai qua Gateway. | **Trực tiếp định nghĩa Route Predicates** |
| **`ADR-006`** | Video Content Streaming Security & Single Active Stream Mutex | `accepted` | Giới hạn 1 thiết bị/tài khoản xem video qua Redis Mutex và MinIO Pre-signed URLs. | Bảo vệ tài nguyên bài học |
| **`ADR-007`** | Concurrency Model: Virtual Threads vs. Reactive Netty | `accepted` | **API Gateway dùng Reactive Netty**; 6 Microservices dùng Java 21 Loom Virtual Threads. | **Trực tiếp quyết định Netty Engine** |
| **`ADR-008`** | Three-Tier Network Isolation & Zero-Trust Architecture | `accepted` | Phân lập mạng 3 tầng: `lms-edge-net`, `lms-app-net`, `lms-db-net`. Chặn `/internal/**`. | **Gateway kết nối cả edge-net & app-net** |
| **`ADR-009`** | Error Standardization with RFC 7807 Problem Details | `accepted` | Chuẩn hóa payload lỗi `application/problem+json` cho mọi response lỗi (403, 404, 502). | **Bắt buộc áp dụng cho mọi lỗi Gateway** |

---

## 4. Chỉ Mục Hệ Thống AI Skills (`.agents/skills`) {#ai-skills-catalog}

Danh mục 9 kỹ năng chuyên gia được đóng gói phục vụ cơ chế AI Pair Programming tự động:

| Kỹ Năng (Skill Name) | Thư Mục Triển Khai | Mục Tiêu & Chức Năng | Quy Tắc Vàng |
| :--- | :--- | :--- | :--- |
| **`karpathy-guidelines`** | [`.agents/skills/karpathy-guidelines/`](.agents/skills/karpathy-guidelines/SKILL.md) | Master guideline kết hợp 4 trụ cột Andrej Karpathy | Lập trình chuẩn mực kỹ sư Senior |
| **`think-before-coding`** | [`.agents/skills/think-before-coding/`](.agents/skills/think-before-coding/SKILL.md) | Làm rõ giả định, trade-offs và hỏi người dùng trước khi code | Không đoán mò ý đồ người dùng |
| **`simplicity-first`** | [`.agents/skills/simplicity-first/`](.agents/skills/simplicity-first/SKILL.md) | Tối giản code, triệt tiêu interface thừa, chống over-engineering | Lượng code tối thiểu (YAGNI) |
| **`surgical-changes`** | [`.agents/skills/surgical-changes/`](.agents/skills/surgical-changes/SKILL.md) | Chỉnh sửa chính xác, giữ sạch Git diff, dọn sạch code mồ côi | Không tiện tay format code lân cận |
| **`goal-driven-execution`**| [`.agents/skills/goal-driven-execution/`](.agents/skills/goal-driven-execution/SKILL.md) | Biến yêu cầu thành test case, lặp TDD cho tới khi pass | Bằng chứng thực tế trước khi kết luận |
| **`lms-domain-invariants`**| [`.agents/skills/lms-domain-invariants/`](.agents/skills/lms-domain-invariants/SKILL.md) | Bảo vệ Shadow Draft, Single Stream, 90% progress, UUID Cert | Bất biến nghiệp vụ không thể phá vỡ |
| **`spring-microservices-architect`**| [`.agents/skills/spring-microservices-architect/`](.agents/skills/spring-microservices-architect/SKILL.md)| Chuẩn Java 21, Spring Boot 4.x, Reactive Netty, RFC 7807 | Cấm đưa Spring MVC vào Gateway |
| **`flyway-database-engineer`** | [`.agents/skills/flyway-database-engineer/`](.agents/skills/flyway-database-engineer/SKILL.md) | Database-per-service 6 PostgreSQL DBs, Flyway, Redis 7 | Cấm tuyệt đối cross-join giữa các DB |
| **`rabbitmq-event-driven`**| [`.agents/skills/rabbitmq-event-driven/`](.agents/skills/rabbitmq-event-driven/SKILL.md) | Event envelope, Transactional Outbox, Idempotent Consumer | Không gửi event trực tiếp trong DB tx |

---

## 5. Chỉ Mục Quy Tắc AI Rules (`.agents/rules`) {#ai-rules-catalog}

| Quy Tắc (Rule Name) | Tệp Tin Định Nghĩa | Phạm Vi Chi Phối | Ràng Buộc Cốt Lõi |
| :--- | :--- | :--- | :--- |
| **`lms-project-context`** | [`.agents/rules/lms-project-context.md`](.agents/rules/lms-project-context.md) | Toàn bộ dự án LMS | Ranh giới 6 microservices, cổng mạng, công nghệ chuẩn. |
| **`documentation-management`** | [`.agents/rules/documentation-management.md`](.agents/rules/documentation-management.md) | Toàn bộ tài liệu markdown | Cấu trúc Frontmatter, quy ước ID, đồng bộ INDEX.md. |

---

## 6. Quy Trình Duy Trì & Kiểm Thử Tính Toàn Vẹn Chỉ Mục {#index-maintenance}

Để bảo đảm `INDEX.md` luôn phản ánh trung thực hiện trạng mã nguồn và tài liệu của dự án:

1. **Khi Thêm Tài Liệu Mới:**
   - Xác định mã `Document ID` duy nhất theo chuẩn (ví dụ: `DES-006`, `GUIDE-002`).
   - Thêm đầy đủ frontmatter (`id`, `type`, `title`, `status`, `version`, `last_updated`).
   - Khai báo một dòng mới vào Bảng Chỉ Mục tương ứng trong `INDEX.md`.

2. **Khi Sửa Đổi Hoặc Đổi Tên Tài Liệu:**
   - Giữ nguyên `Document ID` (định danh logic không đổi dù tên file đổi).
   - Cập nhật đường dẫn file (`File Path`) trong `INDEX.md`.
   - Cập nhật trường `last_updated` trên cả tài liệu và `INDEX.md`.

3. **Kiểm Thử Tính Toàn Vẹn Tham Chiếu (Reference Integrity Check):**
   - Đảm bảo mọi đường dẫn liên kết (`file:///...` hoặc relative link) trong `INDEX.md` đều trỏ tới tệp tin tồn tại thực tế.
   - Tuyệt đối không để lại các liên kết gãy hoặc các Document ID rác không có thực.
