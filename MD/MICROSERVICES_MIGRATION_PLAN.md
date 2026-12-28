# Kế hoạch chuyển đổi Backend sang Kiến trúc Microservices (Chuẩn Đồ án — Giữ nguyên 100% Luồng & API)

Tài liệu thiết kế chi tiết quá trình chuyển đổi `backend/` từ **Modular Monolith** (1 Spring Boot app + 1 PostgreSQL DB) sang **Microservices** với **Spring Cloud Gateway + 5 Domain Services + Apache Kafka + Redis + Database-per-Service**, đảm bảo:
1. **Không làm gãy bất kỳ luồng Frontend/API nào:** Toàn bộ endpoint `/api/v1/**`, STOMP WebSocket `/ws`, mã lỗi tiếng Việt, HTTP status, cấu trúc `ApiResponse<T>` giữ nguyên 100%. Frontend chỉ gọi qua `api-gateway` (`:8080`).
2. **Giải quyết triệt để 100% hai điểm nghẽn cốt lõi:**
   - **Điểm nghẽn 1 (Coupling JPA & Dùng chung DB):** Xóa 100% `@ManyToOne`/`@OneToOne` và khóa ngoại SQL xuyên ranh giới service; áp dụng **Database-per-Service** thực thụ (5 database PostgreSQL độc lập), **ID + Snapshot + Projection**, và **Stateless JWT + Redis Lock Sync** thay cho việc truy vấn `UserRepository` ở mọi service.
   - **Điểm nghẽn 2 (Transaction liên module `@Transactional`):** Thay thế bằng **Transactional Outbox Pattern + Kafka Event Bus + Idempotent Consumer (`processed_events`) + Saga Bù Trừ** cho toàn bộ luồng tiền, tồn kho, voucher, hạng thành viên, thông báo realtime và báo cáo CQRS.

---

## 1. Phân tích hiện trạng Coupling trong Codebase (`com.petcare`)

Qua thống kê import trực tiếp giữa 16 package hiện tại:
- **`booking -> user (30)`, `order -> user (20)`, `auth -> user (10)`, `catalog -> user (8)`, `pet -> user (7)`, `common -> user (6)`**: `JwtAuthenticationFilter` và hầu hết nghiệp vụ đang đọc trực tiếp `User` / `UserRepository`.
- **`order <-> payment (11 <-> 11)` & `booking <-> payment (12 <-> 6)`**: Phụ thuộc hai chiều trực tiếp giữa đơn hàng/đặt lịch và thanh toán PayOS/VietQR.
- **`notification` (12 Spring `ApplicationEvent`)**: Đang dùng `ApplicationEventPublisher` trong cùng JVM và đọc ngược repository của `booking`, `order`, `support`, `theme`.
- **`report` (`ReportQueryRepository`)**: Đang chạy SQL JOIN trực tiếp trên 5 bảng (`users`, `product_variants`, `payments`, `orders`, `bookings`, `staff_shifts`) của nhiều nghiệp vụ khác nhau.
- **`ai` (`Mochai`) & `navigation` (badges)**: Đang gọi thẳng service nội bộ của nhiều module để tổng hợp dữ liệu.

---

## 2. Kiến trúc Microservices Đích (6 Services + 1 Shared Kernel)

```text
                    [ Frontend React :5173 / :4173 ]
                                   │
                     HTTP /api/v1/** & WS /ws
                                   ▼
                 ┌───────────────────────────────────┐
                 │      api-gateway (:8080)          │
                 │  Spring Cloud Gateway + JWT Auth  │
                 │  Redis Locked-User Cache + CORS   │
                 └──────┬──────┬──────┬──────┬───────┘
          ┌─────────────┘      │      │      └──────────────┐
          ▼                    ▼      ▼                     ▼
┌──────────────────┐  ┌─────────────────┐  ┌──────────────────┐  ┌──────────────────┐
│ identity-service │  │commerce-service │  │ booking-service  │  │ payment-service  │
│ (:8081)          │  │ (:8082)         │  │ (:8083)          │  │ (:8084)          │
│ auth,user,pet    │  │ catalog,order,  │  │ services,shifts, │  │ PayOS,VietQR,    │
│                  │  │ voucher,branch  │  │ bookings,progress│  │ webhook,refunds  │
│ DB: mochi_id     │  │ DB: mochi_shop  │  │ DB: mochi_spa    │  │ DB: mochi_pay    │
└────────┬─────────┘  └────────┬────────┘  └────────┬─────────┘  └────────┬─────────┘
         │                     │                    │                     │
         └─────────────────────┴─────────┬──────────┴─────────────────────┘
                                         ▼
                          [ Apache Kafka + Outbox Relay ]
                                         │
                                         ▼
                        ┌─────────────────────────────────┐
                        │  engagement-service (:8085)     │
                        │  notification(WS/Mail),support, │
                        │  ai(Mochai),theme,report(CQRS), │
                        │  navigation(badges)             │
                        │  DB: mochi_engagement           │
                        └─────────────────────────────────┘
```

### Bảng phân bổ 16 module & 24 Flyway migrations vào 5 Domain Services

| Service | Port | Modules sở hữu | Bảng DB riêng (Database-per-Service) |
|---|---|---|---|
| **`api-gateway`** | `8080` | Routing, CORS, JWT filter tập trung, Rate limit, Forward `/ws` | *(Không DB — dùng Redis cache)* |
| **`identity-service`** | `8081` | `auth`, `user`, `pet` | `mochi_identity`: `users`, `addresses`, `refresh_tokens`, `password_reset_tokens`, `registration_otps`, `pets`, `vaccinations`, `reminders`, `membership_transactions`, `outbox_events`, `processed_events` |
| **`commerce-service`** | `8082` | `catalog`, `order`, `voucher`, `branch` | `mochi_commerce`: `categories`, `brands`, `products`, `product_variants`, `product_images`, `product_reviews`, `inventory_movements`, `carts`, `cart_items`, `orders`, `order_items`, `vouchers`, `branches`, `user_snapshots`, `outbox_events`, `processed_events` |
| **`booking-service`** | `8083` | `booking` | `mochi_booking`: `services`, `service_price_rules`, `staff_shifts`, `bookings`, `booking_progress`, `user_pet_snapshots`, `outbox_events`, `processed_events` |
| **`payment-service`** | `8084` | `payment` | `mochi_payment`: `payments`, `outbox_events`, `processed_events` |
| **`engagement-service`** | `8085` | `notification`, `support`, `report`, `navigation`, `theme`, `ai` | `mochi_engagement`: `notifications`, `support_tickets`, `support_messages`, `site_settings`, `report_revenue_points`, `report_product_sales`, `report_booking_stats`, `badge_counters`, `catalog_ai_snapshots`, `outbox_events`, `processed_events` |
| **`common-contracts`** *(Maven lib)* | — | DTO event Kafka, `ApiResponse`, `ErrorCode`, `AuthPrincipal`, `JwtParser`, `OutboxRelay` dùng chung (không chứa JPA Entity) | *(Thư viện compile-time)* |

> **Lý do giữ `catalog + order` trong `commerce-service`:** giúp `SELECT ... FOR UPDATE` trừ/hoàn tồn kho theo biến thể giữ được tính nhất quán tuyệt đối không bị race condition khi 2 khách đặt cùng lúc, đồng thời vẫn có đủ 5 microservice + Gateway + Kafka + Saga cho đồ án. *(Nếu giảng viên yêu cầu tách riêng `catalog-service` và `order-service`, có thể tách ở bước mở rộng bằng REST Reserve/Release + Saga).*

---

## 3. Giải pháp triệt để 100% cho 2 Điểm nghẽn chính

### A. Khắc phục Điểm nghẽn 1 — Xóa hoàn toàn JPA Coupling & Shared Database
1. **Thay khóa ngoại JPA bằng `Long <entity>Id` + Snapshot:**
   - Ví dụ trong `Order`: thay `User user`, `Branch branch`, `Voucher voucher` bằng `Long userId`, `Long shipperId`, `Long branchId`, `String branchName`, `String voucherCode`, `String shipperName`, `String shipperPhone`.
   - Trong `Booking`: thay `User customer`, `User staff`, `Pet pet` bằng `Long customerId`, `String customerName`, `String customerPhone`, `Long staffId`, `String staffName`, `Long petId`, `String petName`, `String petSpecies`, `BigDecimal petWeightKg`.
   - Trong `ProductReview`: thay `User user` bằng `Long userId`, `String authorName`.
2. **Read-Model Snapshot / Cache qua Kafka Event:**
   - Khi `identity-service` cập nhật hồ sơ user, khóa tài khoản, đổi hạng thành viên hoặc cập nhật cân nặng/dị ứng thú cưng → phát `UserUpdatedEvent` / `PetUpdatedEvent` lên Kafka.
   - `commerce-service`, `booking-service`, `engagement-service` tiêu thụ event để đồng bộ bảng snapshot nội bộ (`user_snapshots`, `pet_snapshots`) → truy vấn danh sách đơn/lịch/AI/thông báo **không bao giờ cần gọi HTTP chéo liên tục**.
3. **Stateless JWT + Redis Lock Sync ở `api-gateway`:**
   - `identity-service` ký JWT chứa `sub` (`userId`), `email`, `role`.
   - `api-gateway` kiểm tra chữ ký JWT và tra Redis key `auth:locked:{userId}` (được cập nhật realtime từ Kafka `UserStatusChangedEvent` khi Admin khóa tài khoản), sau đó gắn header nội bộ `X-Auth-User-Id`, `X-Auth-User-Role`, `X-Auth-User-Email` (kèm chữ ký HMAC nội bộ) xuống các service con.
   - Service con dựng `AuthPrincipal` từ JWT/header **không truy vấn DB `users`**.
4. **Database riêng cho mỗi service:**
   - PostgreSQL khởi tạo 5 database riêng (`mochi_identity`, `mochi_commerce`, `mochi_booking`, `mochi_payment`, `mochi_engagement`), mỗi service có thư mục `db/migration` Flyway riêng và `spring.datasource.url` độc lập.

### B. Khắc phục Điểm nghẽn 2 — Transactional Outbox + Saga + Idempotency

#### 1. Cơ chế đảm bảo không mất sự kiện (Transactional Outbox)
Mỗi service có 2 bảng hạ tầng giống nhau:
- `outbox_events(id, aggregate_type, aggregate_id, event_type, topic, payload_json, created_at, published_at, retry_count)`
- `processed_events(event_id PRIMARY KEY, consumer_group, processed_at)`

Mỗi khi nghiệp vụ thay đổi dữ liệu trong `@Transactional`, service **ghi bản ghi vào `outbox_events` trong chính transaction DB đó**. Outbox Scheduler (hoặc polling 200ms) đẩy event sang Apache Kafka; Consumer kiểm tra `processed_events` trước khi xử lý để đảm bảo **Idempotent 100%** (retry không bao giờ trừ kho hay cộng tiền 2 lần).

#### 2. 4 Luồng Saga & CQRS trọng yếu (giữ nguyên hành vi 100%)

1. **Saga 1 — Đặt hàng Online / POS & Thanh toán PayOS (`commerce` ↔ `payment` ↔ `identity` ↔ `engagement`):**
   - `POST /orders/checkout` (`commerce-service`): khóa dòng kho, trừ kho tạm (`SALE`), giữ lượt voucher, tạo `Order` (`PENDING_PAYMENT` nếu PayOS, `CONFIRMED` nếu COD), gọi đồng bộ `POST /internal/payments/orders` tới `payment-service` (có `Idempotency-Key = order.code`) để lấy `checkoutUrl` / `qrCode`.
   - Khi PayOS Webhook / Admin xác nhận chuyển khoản POS thành công (`payment-service`): ghi `PaymentSuccess` + phát **`PaymentSucceededEvent`** qua Outbox → Kafka:
     - `commerce-service` cập nhật đơn `PAID` (`CONFIRMED` hoặc `COMPLETED` với POS).
     - `identity-service` cộng `totalSpent` & nâng hạng thành viên (`MembershipTransaction`).
     - `engagement-service` tạo `Notification`, đẩy STOMP `/user/{id}/queue/notifications`, cập nhật bảng tổng hợp `report`.
   - **Bù trừ khi thất bại / quá hạn 15 phút:** `payment-service` phát **`PaymentFailedEvent`** → `commerce-service` tự động hủy đơn (`CANCELLED`), hoàn tồn kho (`CANCEL`), hoàn lượt voucher và `engagement-service` báo khách.

2. **Saga 2 — Đặt lịch Spa, Cọc 30% & Tất toán 70% (`booking` ↔ `payment` ↔ `identity` ↔ `engagement`):**
   - `POST /bookings` (`booking-service`): gọi `identity-service` lấy thông tin thú cưng & ưu đãi thành viên (snapshot), giữ slot Groomer (`PENDING_PAYMENT` 15 phút), gọi `payment-service` tạo link cọc 30%.
   - Khi cọc 30% thành công: **`PaymentSucceededEvent`** (`targetType=BOOKING`) → `booking-service` chuyển `CONFIRMED` + `engagement-service` bắn `BookingNotificationEvent` & `StaffScheduleEvent` qua WebSocket.
   - Khi quá 15 phút hoặc hủy hợp lệ: **`BookingCancelledEvent` / `PaymentFailedEvent`** → nhả slot & tạo `REFUND_PENDING` tại `payment-service` + `AdminRefundRequestedEvent` tới `engagement-service`.

3. **Saga 3 — Hoàn tiền thủ công VietQR (`payment` → `commerce`/`booking`/`identity`/`engagement`):**
   - Admin xác nhận hoàn tiền tại `payment-service` → phát **`PaymentRefundedEvent`** qua Outbox → Kafka:
     - `commerce-service` / `booking-service` cập nhật trạng thái `REFUNDED` cho đơn/lịch.
     - `identity-service` hoàn trừ `totalSpent` nếu giao dịch đã từng tính điểm thành viên.
     - `engagement-service` gửi thông báo realtime cho khách hàng & cập nhật báo cáo `refundedAmount`.

4. **Saga 4 — CQRS Read Model cho `report`, `navigation/badges` và `ai` (`engagement-service`):**
   - `engagement-service` lắng nghe các event (`OrderCreated/Updated/Completed`, `BookingCreated/Updated`, `InventoryUpdated`, `PaymentSucceeded/Refunded`, `SupportTicketUpdated`, `ReviewCreated`) để cập nhật bảng đọc cục bộ trong `mochi_engagement`.
   - Nhờ vậy:
     - `GET /api/v1/admin/reports/*` đọc 100% từ DB cục bộ `mochi_engagement` (`0` cross-service SQL joins, hiệu năng cực nhanh).
     - `GET /api/v1/navigation/badges` tổng hợp badge realtime từ các counter cục bộ.
     - `POST /api/v1/ai/chat` (Mochai) đọc snapshot sản phẩm/chi nhánh/voucher/lịch từ cache + internal REST API nhẹ của `commerce`/`booking`.

---

## 4. Lộ trình triển khai từng bước (Không làm gián đoạn hệ thống)

### Giai đoạn 1 — Khử coupling ngay trong Monolith (`Refactor inside backend/`)
*Mục tiêu: Toàn bộ test 100% pass trước khi tách repo/module vật lý.*
1. Tách khóa ngoại JPA xuyên 5 cụm thành `Long <id>` + trường snapshot; thêm Flyway migration `V25` bổ sung các cột snapshot cần thiết (giữ tương thích dữ liệu cũ).
2. Định nghĩa interface `InternalClient` / Domain Event chuẩn trong `common` cho các lời gọi đồng bộ cần thiết (`PetSnapshot`, `MembershipQuote`, `PaymentCreate`).
3. Triển khai `outbox_events` + `processed_events` và chuyển dần 12 `ApplicationEvent` sang chạy qua Outbox/Kafka-compatible event payload.
4. Chạy toàn bộ Integration Test suite hiện tại để chứng minh **0% thay đổi hành vi nghiệp vụ**.

### Giai đoạn 2 — Chuyển sang Multi-Module Maven Project
Cấu trúc lại `backend/` thành Maven parent POM + 7 sub-modules:
- `backend/pom.xml` (`packaging: pom`)
  - `backend/common-contracts`
  - `backend/api-gateway`
  - `backend/identity-service`
  - `backend/commerce-service`
  - `backend/booking-service`
  - `backend/payment-service`
  - `backend/engagement-service`

### Giai đoạn 3 — Tách 5 Database & Triển khai Kafka Saga + Outbox
1. Cập nhật `docker/postgres/init.sql` tạo đủ 5 DB PostgreSQL (`mochi_identity`, `mochi_commerce`, `mochi_booking`, `mochi_payment`, `mochi_engagement`) + bổ sung Kafka (KRaft mode nhẹ, không cần Zookeeper) vào `docker-compose.yml`.
2. Chia 24 Flyway migration + seed data về đúng từng service tương ứng.
3. Cấu hình CQRS projection cho `report` & `navigation` trong `engagement-service`.
4. Kiểm thử End-to-End bằng Testcontainers (PostgreSQL + Kafka) cho cả 4 Saga: Đặt hàng PayOS thành công, Đặt hàng quá hạn hoàn kho, Đặt lịch Spa cọc 30% + hoàn cọc VietQR, và Báo cáo doanh thu CQRS.

### Giai đoạn 4 — API Gateway, WebSocket Routing & CI/CD
1. Cấu hình `api-gateway` trên cổng `:8080`:
   - Route `/api/v1/auth/**`, `/api/v1/users/**`, `/api/v1/pets/**`, `/api/v1/admin/users/**` → `identity-service`
   - Route `/api/v1/categories/**`, `/brands/**`, `/products/**`, `/cart/**`, `/orders/**`, `/branches/**`, `/vouchers/**`, `/shipper/**`, `/admin/(catalog|inventory|orders|branches|vouchers|reviews)/**` → `commerce-service`
   - Route `/api/v1/services/**`, `/api/v1/bookings/**`, `/api/v1/staff/**`, `/api/v1/admin/(services|bookings)/**` → `booking-service`
   - Route `/api/v1/payments/**`, `/api/v1/admin/payments/**` → `payment-service`
   - Route `/api/v1/notifications/**`, `/support/**`, `/admin/(support|reports|theme)/**`, `/theme`, `/ai/**`, `/navigation/**`, `/ws/**` → `engagement-service`
2. Cập nhật `.github/workflows/ci.yml` để build `common-contracts` và chạy test cho tất cả 6 services song song/tuần tự.
3. Chạy kiểm thử toàn bộ luồng Frontend (`npm test` + kiểm tra thực tế trên trình duyệt qua Gateway `:8080`) để xác nhận 100% tương thích.

---

## 5. Xác nhận trước khi bắt đầu
Do đây là tái cấu trúc lớn toàn bộ `backend/` (chuyển sang Multi-module Maven + 5 DB + Kafka + Gateway), bạn xác nhận giúp tôi 2 điểm trước khi tôi bắt tay thực hiện **Giai đoạn 1**:
1. Bạn đồng ý cấu trúc **5 Domain Services + 1 API Gateway + 1 Common Lib** như trên (hay muốn tách thêm `catalog-service` khỏi `order-service`)?
2. Bạn muốn tôi thực hiện **lần lượt từng giai đoạn có commit & verify CI xanh sau mỗi giai đoạn** (Giai đoạn 1 khử JPA coupling trước → Giai đoạn 2 tách Multi-module → Giai đoạn 3 Kafka/Saga/5 DB → Giai đoạn 4 Gateway + Docker + CI)?
