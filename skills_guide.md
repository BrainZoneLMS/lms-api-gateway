---
id: GUIDE-SKILLS
type: guide
title: Cẩm Nang Vận Hành & Khai Thác Hệ Thống AI Skills Dự Án LMS Microservices
status: active
version: 1.0
last_updated: 2026-09-28
relates_to: [DES-005, INDEX, GUIDE-README]
---

# Cẩm Nang Vận Hành & Khai Thác Hệ Thống AI Skills Dự Án LMS

> **Tài liệu tham chiếu:** [INDEX.md](INDEX.md), [README.md](README.md), [lms-project-context.md](.agents/rules/lms-project-context.md), [documentation-management.md](.agents/rules/documentation-management.md).  
> **Mục tiêu:** Cung cấp hướng dẫn toàn diện về cấu trúc, nguyên lý kích hoạt, cơ chế phối hợp và cách thức khai thác tối đa **9 Kỹ Năng Chuyên Gia (AI Agent Skills)** được tích hợp trong thư mục `.agents/skills/`. Bộ kỹ năng này giúp AI hoạt động như một kỹ sư phần mềm cao cấp (Senior Staff Engineer), loại bỏ hoàn toàn các cạm bẫy kinh điển: phỏng đoán sai nghiệp vụ, over-engineering, sửa lan man phá hỏng Git diff, và tuyên bố hoàn thành suông mà không có bằng chứng kiểm chứng.

---

## Mục lục (Table of Contents) {#table-of-contents}

* 1. [Tổng Quan Kiến Trúc Kỹ Năng AI (Agent Skills Architecture)](#skills-overview)
  * 1.1. [Kỹ Năng AI Là Gì & Cơ Chế Nạp Động](#what-are-skills)
  * 1.2. [Cấu Trúc Thư Mục Chuẩn Của Một Kỹ Năng (.agents/skills)](#skill-structure)
* 2. [Bản Đồ Phân Loại 9 Kỹ Năng Chuyên Gia](#skills-taxonomy)
* 3. [Nhóm 1: Bốn Trụ Cột Triết Lý Lập Trình Andrej Karpathy](#karpathy-pillars)
  * 3.1. [karpathy-guidelines — Kỹ Năng Nền Tảng (Master Guideline)](#karpathy-guidelines)
  * 3.2. [think-before-coding — Tư Duy & Khảo Sát Trước Khi Viết Code](#think-before-coding)
  * 3.3. [simplicity-first — Tối Giản Mã Nguồn & Chống Phức Tạp Hóa](#simplicity-first)
  * 3.4. [surgical-changes — Chỉnh Sửa Chính Xác Như Phẫu Thuật](#surgical-changes)
  * 3.5. [goal-driven-execution — Thực Thi Hướng Mục Tiêu & Vòng Lặp Kiểm Chứng](#goal-driven-execution)
* 4. [Nhóm 2: Bất Biến Nghiệp Vụ Cốt Lõi LMS](#domain-invariants-group)
  * 4.1. [lms-domain-invariants — Người Gác Cổng Nghiệp Vụ Toàn Sàn](#lms-domain-invariants)
* 5. [Nhóm 3: Kiến Trúc & Công Nghệ Thực Chiến](#tech-architecture-group)
  * 5.1. [spring-microservices-architect — Chuyên Gia Spring Boot 4.x & Java 21 LTS](#spring-microservices-architect)
  * 5.2. [flyway-database-engineer — Chuyên Gia Database-per-service & Redis Caching](#flyway-database-engineer)
  * 5.3. [rabbitmq-event-driven — Chuyên Gia Kiến Trúc Hướng Sự Kiện & Outbox](#rabbitmq-event-driven)
* 6. [Quy Trình Phối Hợp Đồng Bộ Giữa Các Kỹ Năng (Skills Synergy)](#skills-synergy)
  * 6.1. [Sơ Đồ Phối Hợp Xuyên Suốt Vòng Đời Tính Năng](#lifecycle-flow)
  * 6.2. [Ma Trận Kích Hoạt Kỹ Năng Theo Loại Nhiệm Vụ](#task-activation-matrix)
* 7. [Hướng Dẫn Lập Trình Viên Tương Tác Hiệu Quả Với AI](#developer-collaboration-guide)
  * 7.1. [Gợi Ý Khẩu Lệnh Prompting Chuẩn Xác](#prompting-best-practices)
  * 7.2. [Dấu Hiệu Nhận Biết AI Đang Tuân Thủ Đúng Chuẩn](#compliance-indicators)
  * 7.3. [Checklist Đánh Giá Kết Quả Khi Review Code AI](#review-checklist)

---

## 1. Tổng Quan Kiến Trúc Kỹ Năng AI (Agent Skills Architecture) {#skills-overview}

### 1.1. Kỹ Năng AI Là Gì & Cơ Chế Nạp Động {#what-are-skills}

Trong môi trường hỗ trợ lập trình thông minh (AI Pair Programming), các mô hình ngôn ngữ lớn (LLM) tuy rất giỏi tổng quát nhưng thường mắc phải các điểm yếu cố hữu:
* Dễ "ảo giác" (hallucinate) hoặc giả định ngầm các quy tắc nghiệp vụ khi người dùng mô tả chưa đủ chi tiết.
* Có xu hướng tạo ra các tầng kiến trúc phức tạp hóa không cần thiết (Over-engineering).
* Khi sửa một lỗi nhỏ, AI thường tự ý căn chỉnh lại toàn bộ file, đổi tên biến xung quanh làm vỡ Git diff.
* Tuyên bố tính năng "đã hoàn tất" mà chưa thực sự chạy thử lệnh test hay kiểm chứng kết quả.

Để giải quyết triệt để vấn đề này, dự án LMS áp dụng hệ thống **Agent Skills** đặt tại `.agents/skills/`. Mỗi kỹ năng là một gói tri thức chuyên sâu gồm các quy tắc ứng xử, ràng buộc kỹ thuật, mã nguồn mẫu và checklist kiểm tra. Khi nhận yêu cầu từ lập trình viên, AI sẽ tự động kích hoạt kỹ năng tương ứng phù hợp với ngữ cảnh của tác vụ.

### 1.2. Cấu Trúc Thư Mục Chuẩn Của Một Kỹ Năng (`.agents/skills`) {#skill-structure}

Mỗi kỹ năng được đóng gói trong một thư mục riêng biệt với cấu trúc:

```text
.agents/skills/<skill-name>/
├── SKILL.md                 # Tệp định nghĩa bắt buộc (Metadata YAML + Nội dung hướng dẫn)
├── examples/                # (Tùy chọn) Mã nguồn mẫu, cấu hình tham chiếu
├── scripts/                 # (Tùy chọn) Script kiểm thử hoặc helper tự động
└── references/              # (Tùy chọn) Tài liệu đặc tả bổ trợ
```

Phần đầu tệp `SKILL.md` bắt buộc chứa YAML frontmatter:
```yaml
---
name: <tên-kỹ-năng>
description: <Mô tả chức năng & điều kiện kích hoạt - Triggers>
license: MIT
---
```

---

## 2. Bản Đồ Phân Loại 9 Kỹ Năng Chuyên Gia {#skills-taxonomy}

9 kỹ năng trong dự án được tổ chức thành 3 tầng chiến lược:

```mermaid
flowchart TD
    classDef meta fill:#4a5568,stroke:#2d3748,color:#fff;
    classDef domain fill:#805ad5,stroke:#553c9a,color:#fff;
    classDef tech fill:#2b6cb0,stroke:#2c5282,color:#fff;

    subgraph Layer1["TẦNG 1: TRIẾT LÝ LẬP TRÌNH & NGUYÊN TẮC HÀNH VI (KARPATHY GUIDELINES)"]
        Master["karpathy-guidelines<br/>(Master Meta-Guideline)"]:::meta
        Pillar1["think-before-coding<br/>(Tư duy & Làm rõ giả định)"]:::meta
        Pillar2["simplicity-first<br/>(Tối giản & Chống over-engineering)"]:::meta
        Pillar3["surgical-changes<br/>(Sửa chính xác, sạch git diff)"]:::meta
        Pillar4["goal-driven-execution<br/>(Mục tiêu có kiểm chứng & TDD)"]:::meta
    end

    subgraph Layer2["TẦNG 2: BẢO VỆ BẤT BIẾN NGHIỆP VỤ LMS (DOMAIN GUARDIAN)"]
        Domain["lms-domain-invariants<br/>(Shadow Draft, Single Stream, 90% Progress, Certificates)"]:::domain
    end

    subgraph Layer3["TẦNG 3: KIẾN TRÚC & THỰC THI KỸ THUẬT (TECHNICAL EXECUTORS)"]
        Spring["spring-microservices-architect<br/>(Spring Cloud Gateway, Java 21, Loom, RFC 7807)"]:::tech
        Flyway["flyway-database-engineer<br/>(Database-per-service, PostgreSQL 15+, Redis 7)"]:::tech
        Rabbit["rabbitmq-event-driven<br/>(Transactional Outbox, Topic Exchange, Idempotency)"]:::tech
    end

    Master -.-> Pillar1
    Master -.-> Pillar2
    Master -.-> Pillar3
    Master -.-> Pillar4

    Pillar1 --> Domain
    Domain --> Spring
    Domain --> Flyway
    Domain --> Rabbit
```

### Bảng Tổng Hợp 9 Kỹ Năng:

| STT | Tên Kỹ Năng | Nhóm | Mục Đích Cốt Lõi | Nguy Cơ Ngăn Chặn |
| :---: | :--- | :--- | :--- | :--- |
| **1** | [`karpathy-guidelines`](#karpathy-guidelines) | Triết lý | Bản đồ định hướng tổng thể 4 trụ cột Andrej Karpathy | Lập trình cảm tính, thiếu chuẩn mực |
| **2** | [`think-before-coding`](#think-before-coding) | Triết lý | Buộc AI rà soát giả định và hỏi người dùng trước khi code | Code sai hướng, hiểu lầm yêu cầu |
| **3** | [`simplicity-first`](#simplicity-first) | Triết lý | Lượng code tối thiểu, triệt tiêu abstraction thừa (YAGNI) | Over-engineering, vẽ pattern vô ích |
| **4** | [`surgical-changes`](#surgical-changes) | Triết lý | Sửa đúng điểm cần sửa, bảo toàn 100% style code hiện có | Phình to Git diff, phá vỡ code lân cận |
| **5** | [`goal-driven-execution`](#goal-driven-execution) | Triết lý | Chuyển tác vụ thành test case, lặp TDD đến khi pass | Tuyên bố xong suông, không có bằng chứng |
| **6** | [`lms-domain-invariants`](#lms-domain-invariants) | Nghiệp vụ | Bảo vệ Shadow Draft, Single Stream, ngưỡng 90%, Chứng chỉ | Vi phạm quy tắc kinh doanh cốt lõi |
| **7** | [`spring-microservices-architect`](#spring-microservices-architect) | Kỹ thuật | Spring Cloud Gateway, Java 21, Loom, Resilience4j, RFC 7807 | Lẫn lộn WebFlux/MVC, rò rỉ mã lỗi thô |
| **8** | [`flyway-database-engineer`](#flyway-database-engineer) | Kỹ thuật | Database-per-service, Flyway migration, Redis mutex/caching | Cross-join DB, thiếu index, mất dữ liệu |
| **9** | [`rabbitmq-event-driven`](#rabbitmq-event-driven) | Kỹ thuật | Event envelope, Transactional Outbox, Idempotency, DLQ | Mất message, Ghost messages, nghẽn hàng đợi |

---

## 3. Nhóm 1: Bốn Trụ Cột Triết Lý Lập Trình Andrej Karpathy {#karpathy-pillars}

### 3.1. `karpathy-guidelines` — Kỹ Năng Nền Tảng (Master Guideline) {#karpathy-guidelines}

* **Đường dẫn:** [`.agents/skills/karpathy-guidelines/SKILL.md`](.agents/skills/karpathy-guidelines/SKILL.md)
* **Xuất xứ:** Đúc kết từ những quan sát thực tế của [Andrej Karpathy](https://x.com/karpathy/status/2015883857489522876) khi quan sát AI tương tác với các codebase phần mềm lớn.
* **Nguyên lý:** Đóng vai trò là "Kỹ năng Nhạc trưởng" (Orchestrator), nhắc nhở AI luôn phải giữ vững 4 phẩm chất:
  1. *Think Before Coding:* Không bao giờ gõ code khi chưa thấu hiểu bài toán.
  2. *Simplicity First:* Viết đoạn code ngắn nhất, rõ ràng nhất giải quyết triệt để yêu cầu.
  3. *Surgical Changes:* Chỉnh sửa chuẩn xác từng dòng như bác sĩ phẫu thuật.
  4. *Goal-Driven Execution:* Luôn đi kèm bằng chứng kiểm thử thực tế.

---

### 3.2. `think-before-coding` — Tư Duy & Khảo Sát Trước Khi Viết Code {#think-before-coding}

* **Đường dẫn:** [`.agents/skills/think-before-coding/SKILL.md`](.agents/skills/think-before-coding/SKILL.md)
* **Khi nào kích hoạt:**
  - Nhận yêu cầu về tính năng mới, tạo endpoint mới, hoặc thay đổi luồng xử lý.
  - Khi có từ 2 phương án kỹ thuật trở lên (ví dụ: REST sync vs RabbitMQ async).
  - Khi yêu cầu của người dùng có dấu hiệu mơ hồ hoặc mâu thuẫn với tài liệu kiến trúc (ADR, SRS).
* **Quy trình thực thi 4 bước bắt buộc:**
  ```text
  1. Nêu rõ giả định ──► 2. Trình bày phương án & Trade-offs ──► 3. Phản biện tinh gọn ──► 4. Hỏi làm rõ
  ```
* **Quy tắc vàng:** **Không bao giờ xuất ra mã nguồn dài khi chưa nhận được sự đồng thuận từ người dùng.**

---

### 3.3. `simplicity-first` — Tối Giản Mã Nguồn & Chống Phức Tạp Hóa {#simplicity-first}

* **Đường dẫn:** [`.agents/skills/simplicity-first/SKILL.md`](.agents/skills/simplicity-first/SKILL.md)
* **Khi nào kích hoạt:** Khi thiết kế class mới, tạo service, viết API controller, hoặc review mã nguồn.
* **Các điều cấm kỵ tuyệt đối (Anti-patterns):**
  1. **Cấm Interface cho code dùng 1 lần:** Tuyệt đối không tạo `interface` nếu chỉ có duy nhất 1 class triển khai (`Impl`). Viết thẳng class cụ thể.
  2. **Cấm Speculative Configurability (Cấu hình viển vông):** Không viết code dự phòng "để sau này đổi DB sang NoSQL" hay "đổi message broker". Dự án đã chốt PostgreSQL 15+ và RabbitMQ 3.12+.
  3. **Cấm DTO quá nhiều tầng:** Giữ luồng dữ liệu tinh gọn: `RequestDTO -> Entity -> ResponseDTO`. Không vẽ thêm 3-4 tầng mapper trung gian nếu không mang lại giá trị nghiệp vụ.
  4. **Quy tắc 200 dòng vs 50 dòng:** Nếu một logic có thể viết bằng 50 dòng sạch sẽ nhưng bạn viết thành 200 dòng với hàng tá design patterns, bạn bắt buộc phải xóa đi viết lại.

---

### 3.4. `surgical-changes` — Chỉnh Sửa Chính Xác Như Phẫu Thuật {#surgical-changes}

* **Đường dẫn:** [`.agents/skills/surgical-changes/SKILL.md`](.agents/skills/surgical-changes/SKILL.md)
* **Khi nào kích hoạt:** Khi sửa bug, cập nhật logic nhỏ, thêm trường vào DTO/Entity, hoặc refactor cục bộ.
* **Quy tắc bất di bất dịch:**
  1. **Zero Drive-by Refactoring:** Không "tiện tay" reformat file, không đổi tên biến xung quanh, không xóa comment của người khác.
  2. **Match Existing Style:** Khớp 100% phong cách indent (2 spaces hay 4 spaces), cách đặt tên, cách dùng annotation của file hiện hành.
  3. **Clean Your Own Mess:** Nếu chỉnh sửa làm một import hoặc biến private trở nên mồ côi, phải tự tay xóa bỏ nó ngay trong diff đó.
  4. **Mỗi dòng Git diff phải có ý nghĩa:** Mỗi dòng `+` hoặc `-` trong `git diff` phải giải thích được trực tiếp từ yêu cầu của lập trình viên.

---

### 3.5. `goal-driven-execution` — Thực Thi Hướng Mục Tiêu & Vòng Lặp Kiểm Chứng {#goal-driven-execution}

* **Đường dẫn:** [`.agents/skills/goal-driven-execution/SKILL.md`](.agents/skills/goal-driven-execution/SKILL.md)
* **Khi nào kích hoạt:** Khi triển khai các bài toán logic phức tạp, nhiều bước, hoặc kiểm thử hồi quy (regression testing).
* **Vòng lặp thực thi tự động (TDD Loop):**
  ```text
  Xác định Tiêu chí Thành công ──► Chạy lệnh (Chứng minh Fail) ──► Viết code tối giản ──► Chạy lại lệnh (Verify Pass)
  ```
* **Định nghĩa Hoàn thành (DoD):** Nhiệm vụ chỉ kết thúc khi có output lệnh kiểm chứng thực tế (Exit code 0, Green tests, cURL 200 OK) được trích dẫn trong câu trả lời.

---

## 4. Nhóm 2: Bất Biến Nghiệp Vụ Cốt Lõi LMS {#domain-invariants-group}

### 4.1. `lms-domain-invariants` — Người Gác Cổng Nghiệp Vụ Toàn Sàn {#lms-domain-invariants}

* **Đường dẫn:** [`.agents/skills/lms-domain-invariants/SKILL.md`](.agents/skills/lms-domain-invariants/SKILL.md)
* **Vai trò:** Đảm bảo mọi dòng code trên 6 microservices không bao giờ vi phạm các quy tắc nghiệp vụ bất biến được quy định trong `REQ-001` (SRS):

```text
┌──────────────────────────────────────────────────────────────────────────────────────────────────┐
│                             4 TRỤ CỘT BẤT BIẾN NGHIỆP VỤ LMS                                    │
├───────────────────────────────────┬──────────────────────────────────────────────────────────────┤
│ 1. Vòng đời Khóa học &            │ - DRAFT ──► PENDING_REVIEW ──► PUBLISHED ──► SUSPENDED       │
│    Shadow Draft (BR-COURSE-xx)    │ - Khóa học đã PUBLISHED khi sửa tạo bản nháp song song       │
│                                   │   PENDING_UPDATE_REVIEW; bản live vẫn phục vụ học bình thường│
│                                   │ - Admin Duyệt: Atomic Swap & bắn event lms.course.updated    │
├───────────────────────────────────┼──────────────────────────────────────────────────────────────┤
│ 2. Single Active Stream &         │ - 1 tài khoản chỉ được xem video trên 1 thiết bị cùng lúc    │
│    Video Security (BR-STREAM-01)  │ - Chiếm Redis Mutex Lock key lms:stream:{studentId} (TTL 15s)│
│                                   │ - Thiết bị 2 mở ──► Thiết bị 1 nhận 409 Conflict & ngắt phát │
│                                   │ - Video URL bắt buộc dùng MinIO Pre-signed URLs có hạn ngắn  │
├───────────────────────────────────┼──────────────────────────────────────────────────────────────┤
│ 3. Ngưỡng Hoàn Thành &            │ - Bài học Video: Xem tích lũy >= 90% thời lượng              │
│    Chứng Chỉ Bất Biến             │ - Khóa học hoàn thành <=> 100% bài học + 100% Quiz Đạt PASS  │
│    (BR-PROGRESS-xx)               │ - Tự động phát hành mã UUID chứng chỉ duy nhất, bất biến     │
├───────────────────────────────────┼──────────────────────────────────────────────────────────────┤
│ 4. Bài Thi Trắc Nghiệm            │ - Tự động thu bài và chấm điểm khi đếm ngược về 0            │
│    Chống Gian Lận (BR-QUIZ-xx)    │ - Ngưỡng đạt Passing Score >= 70%; cho làm lại lấy điểm cao  │
│                                   │ - Tự động xáo trộn ngẫu nhiên thứ tự câu hỏi và 4 đáp án     │
│                                   │ - Giấu tuyệt đối trường is_correct khi học viên đang làm bài │
└───────────────────────────────────┴──────────────────────────────────────────────────────────────┘
```

---

## 5. Nhóm 3: Kiến Trúc & Công Nghệ Thực Chiến {#tech-architecture-group}

### 5.1. `spring-microservices-architect` — Chuyên Gia Spring Boot 4.x & Java 21 LTS {#spring-microservices-architect}

* **Đường dẫn:** [`.agents/skills/spring-microservices-architect/SKILL.md`](.agents/skills/spring-microservices-architect/SKILL.md)
* **Quy chuẩn kiến trúc:**
  - **Mô hình Concurrency:**
    - **API Gateway:** Reactive EventLoop (Netty) trên nền Spring WebFlux.
    - **6 Microservices:** Spring MVC Servlet kết hợp **Java 21 Virtual Threads (Loom)** (`spring.threads.virtual.enabled=true`).
  - **Tránh Thread Pinning:** Tuyệt đối không dùng `synchronized` bọc I/O blocking; thay bằng `ReentrantLock`.
  - **Giao tiếp Đồng bộ:** Spring Cloud OpenFeign bọc qua **Resilience4j Circuit Breaker**. Phân biệt rõ *Fail-Closed* (chặn bảo mật) vs *Fail-Open* (suy thoái nhẹ cho thông tin bổ trợ).
  - **Chuẩn hóa Phản hồi Lỗi:** Bắt buộc định dạng **RFC 7807 Problem Details** (`application/problem+json`) thông qua `@RestControllerAdvice`.

---

### 5.2. `flyway-database-engineer` — Chuyên Gia Database-per-service & Redis Caching {#flyway-database-engineer}

* **Đường dẫn:** [`.agents/skills/flyway-database-engineer/SKILL.md`](.agents/skills/flyway-database-engineer/SKILL.md)
* **Quy chuẩn cơ sở dữ liệu:**
  - **Database-per-service:** 6 cơ sở dữ liệu vật lý riêng biệt (`lms_auth_db`, `lms_course_db`, `lms_community_db`, `lms_enrollment_db`, `lms_assessment_db`, `lms_notification_db`).
  - **Cấm Tuyệt Đối:** Không cross-join giữa các DB, không tạo Foreign Key vật lý qua service khác. Sử dụng UUID tham chiếu logic thuần túy.
  - **Quản lý Migration:** Tệp SQL versioned qua Flyway (`V1__init...sql`, `V2__seed...sql`).
  - **Tối ưu Index:** Partial Indexes (`WHERE status = 'PUBLISHED'`), Composite Indexes, và Optimistic Locking (`@Version` cột `version`).
  - **Redis 7 Caching:** Chiến lược Cache-Aside, Blacklist token khi logout, Distributed Mutex Lock cho Single Active Stream.

---

### 5.3. `rabbitmq-event-driven` — Chuyên Gia Kiến Trúc Hướng Sự Kiện & Outbox {#rabbitmq-event-driven}

* **Đường dẫn:** [`.agents/skills/rabbitmq-event-driven/SKILL.md`](.agents/skills/rabbitmq-event-driven/SKILL.md)
* **Quy chuẩn truyền thông bất đồng bộ:**
  - **Quy ước Routing Key 3 cấp chuẩn (ADR-001):** `lms.<domain>.<entity>.<action>` (ví dụ: `lms.course.course.published`, `lms.enrollment.course.completed`).
  - **Event Envelope Chuẩn:** Bọc payload theo mẫu ECST gồm `eventId`, `eventType`, `routingKey`, `aggregateId`, `timestamp`, `producer`, `payload`.
  - **Transactional Outbox Pattern (ADR-002):** Không gọi `rabbitTemplate.send()` trực tiếp trong transaction nghiệp vụ; lưu bản ghi vào bảng `outbox_events` cùng transaction, dùng worker định kỳ đẩy lên RabbitMQ để loại bỏ Ghost Messages.
  - **Idempotent Consumers:** Kiểm tra `consumed_events` trước khi xử lý, chống lặp message khi mạng chập chờn.

---

## 6. Quy Trình Phối Hợp Đồng Bộ Giữa Các Kỹ Năng (Skills Synergy) {#skills-synergy}

### 6.1. Sơ Đồ Phối Hợp Xuyên Suốt Vòng Đời Tính Năng {#lifecycle-flow}

```mermaid
sequenceDiagram
    autonumber
    actor Dev as Lập Trình Viên
    participant TBC as think-before-coding
    participant LDI as lms-domain-invariants
    participant SMA as spring-microservices-architect
    participant FDE as flyway-database-engineer
    participant RED as rabbitmq-event-driven
    participant SF as simplicity-first
    participant SC as surgical-changes
    participant GDE as goal-driven-execution

    Dev->>TBC: Yêu cầu tính năng mới / Fix bug
    TBC->>TBC: Rà soát giả định & trade-offs kỹ thuật
    TBC->>Dev: Đặt câu hỏi làm rõ & đề xuất phương án
    Dev->>TBC: Chốt phương án triển khai

    rect rgb(240, 245, 255)
        Note over LDI,RED: Giai đoạn Thiết kế & Hiện thực hóa
        TBC->>LDI: Kiểm tra bất biến nghiệp vụ (Shadow Draft / Stream Lock...)
        LDI->>SMA: Áp dụng chuẩn Spring Boot 4.x / Loom / Gateway
        LDI->>FDE: Tạo migration Flyway Vxx & Redis Cache
        LDI->>RED: Thiết kế Event Envelope & Outbox Table
    end

    rect rgb(245, 255, 240)
        Note over SF,SC: Giai đoạn Tinh giản & Chỉnh sửa
        SMA->>SF: Cắt tỉa code thừa, triệt tiêu interface dùng 1 lần (YAGNI)
        SF->>SC: Chỉnh sửa chính xác, giữ sạch 100% git diff & style
    end

    rect rgb(255, 250, 240)
        Note over GDE: Giai đoạn Kiểm chứng Mục tiêu
        SC->>GDE: Viết Unit / Integration Test
        GDE->>GDE: Chạy lệnh test kiểm chứng (mvn test / cURL)
        GDE->>Dev: Báo cáo hoàn tất KÈM BẰNG CHỨNG THỰC TẾ
    end
```

### 6.2. Ma Trận Kích Hoạt Kỹ Năng Theo Loại Nhiệm Vụ {#task-activation-matrix}

| Loại Nhiệm Vụ | Kỹ Năng Chủ Trì | Kỹ Năng Bổ Trợ | Tiêu Chuẩn Đầu Ra |
| :--- | :--- | :--- | :--- |
| **Thêm API Mới** | `think-before-coding` | `spring-microservices-architect`, `simplicity-first`, `goal-driven-execution` | Endpoint RFC 7807, không interface thừa, test pass |
| **Sửa Bug Logic** | `surgical-changes` | `lms-domain-invariants`, `goal-driven-execution` | Diff cực nhỏ, test case tái hiện bug đã pass |
| **Tạo Bảng / Cột CSDL** | `flyway-database-engineer` | `simplicity-first`, `surgical-changes` | Script `Vxx__.sql`, partial index, không cross-join |
| **Bắn / Nhận Event Async** | `rabbitmq-event-driven` | `lms-domain-invariants`, `goal-driven-execution` | Routing key chuẩn 3 cấp, Transactional Outbox, Idempotent |
| **Định Tuyến Gateway** | `spring-microservices-architect` | `surgical-changes`, `goal-driven-execution` | Order precedence chuẩn xác, chặn 403 `/internal/**`, test ping pass |

---

## 7. Hướng Dẫn Lập Trình Viên Tương Tác Hiệu Quả Với AI {#developer-collaboration-guide}

### 7.1. Gợi Ý Khẩu Lệnh Prompting Chuẩn Xác {#prompting-best-practices}

Để tận dụng tối đa sức mạnh của 9 kỹ năng, bạn có thể đưa ra các câu lệnh rõ ràng như sau:

* **Khi muốn bàn bạc thiết kế trước:**  
  > *"Hãy kích hoạt `think-before-coding`. Tôi muốn bổ sung tính năng duyệt cập nhật đề cương khóa học (Shadow Draft). Hãy nêu rõ các giả định và so sánh các phương án trước khi viết mã."*

* **Khi muốn code cực kỳ ngắn gọn, không rườm rà:**  
  > *"Hãy áp dụng `simplicity-first`. Viết API lấy danh sách bài học xem trước miễn phí. Không tạo interface cho service, không vẽ thêm mapper trung gian."*

* **Khi cần sửa một lỗi cụ thể trong file lớn:**  
  > *"Hãy dùng `surgical-changes` để fix lỗi NullPointerException tại dòng 85 trong `GatewayRouteConfig.java`. Tuyệt đối không format lại file và giữ nguyên phong cách hiện có."*

* **Khi muốn kiểm chứng chắc chắn bằng test:**  
  > *"Hãy áp dụng `goal-driven-execution`. Viết test kiểm tra chặn mã 403 cho đường dẫn `/internal/test`, sau đó chạy lệnh `mvn test` và trích dẫn kết quả cho tôi."*

### 7.2. Dấu Hiệu Nhận Biết AI Đang Tuân Thủ Đúng Chuẩn {#compliance-indicators}

Bạn sẽ biết hệ sinh thái kỹ năng đang hoạt động hiệu quả khi thấy các hành vi sau:
1. **AI đặt câu hỏi trước:** Khi yêu cầu chưa rõ ràng, AI không vội vàng viết 500 dòng code rồi mới xin lỗi; AI dừng lại hỏi bạn 2-3 câu ngắn gọn.
2. **Git diff sạch bóng:** Chỉ có các dòng code trực tiếp giải quyết vấn đề, không có các dòng thay đổi khoảng trắng hay sửa file hàng loạt.
3. **Mã nguồn súc tích:** Một chức năng CRUD chỉ gồm Entity, Repository, Service cụ thể và Controller, không có hàng tá file rác `Impl`, `Factory`, `Adapter`.
4. **Báo cáo kèm bằng chứng:** Cuối câu trả lời luôn có log test, mã HTTP, hoặc kết quả biên dịch chứng minh code thực sự chạy được.

### 7.3. Checklist Đánh Giá Kết Quả Khi Review Code AI {#review-checklist}

Trước khi chấp thuận bất kỳ đoạn code nào do AI sinh ra, hãy rà soát nhanh qua 5 câu hỏi:
- [ ] Code có giải quyết đúng bài toán bằng lượng mã tối thiểu không (`simplicity-first`)?
- [ ] Git diff có sạch sẽ và không làm ảnh hưởng code lân cận không (`surgical-changes`)?
- [ ] Có vi phạm bất biến nào của LMS như Shadow Draft hay Single Active Stream không (`lms-domain-invariants`)?
- [ ] Cấu hình Spring Boot có tuân thủ Java 21, Netty Reactive cho Gateway và RFC 7807 không (`spring-microservices-architect`)?
- [ ] Kết quả đã được kiểm chứng bằng lệnh test thực tế chưa (`goal-driven-execution`)?
