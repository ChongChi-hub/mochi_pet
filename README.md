# Mochi Pet

Kho mã nguồn cho **Mochi Pet** — Nền tảng chăm sóc thú cưng kết hợp **Thương mại điện tử** (lọc thức ăn theo thẻ dị ứng & quản lý tồn kho khóa bi quan), **Đặt lịch Spa/Grooming chống trùng giờ**, **Hồ sơ thú cưng & nhắc lịch tiêm chủng tự động**, và **Dashboard doanh thu thực 100%**.

## Tính năng & Kiến trúc tổng quan

- **`backend/`** — Java 21 + Spring Boot 3 REST API (`/api/v1`) & WebSocket STOMP (`/ws`), PostgreSQL 16 + Flyway (`V1`–`V13`), Brevo SMTP bất đồng bộ (`@Async` + `@Scheduled` gửi OTP đăng ký, quên mật khẩu & nhắc lịch tiêm), Cloudinary signed upload, và cổng thanh toán **PayOS (VietQR)**.
- **`frontend/`** — React 18 + TypeScript + Vite + Tailwind CSS v4 + Recharts (giao diện chủ đề Giáng Sinh; tự động tắt hiệu ứng tuyết trên các màn `/admin` và `/staff`).
- **`docker/` & `docker-compose.yml`** — Hạ tầng chạy nền cho phát triển & kiểm thử:
  - **`petcare-postgres` (`pgvector/pgvector:pg16`, cổng `5432`)**: Database `petcare`, tự chạy [docker/postgres/init.sql](docker/postgres/init.sql) kích hoạt `btree_gist` (chống trùng lịch Spa ở tầng DB) và `vector`.
  - **`petcare-redis` (`redis:7-alpine`, cổng `6379`)**: Bộ nhớ đệm / hạ tầng Redis.
  - **`petcare-mailpit` (`axllent/mailpit:latest`, cổng `1025` & `8025`)**: SMTP giả lập tùy chọn nếu muốn bắt email OTP / quên mật khẩu / nhắc lịch tiêm chủng tại `http://localhost:8025` thay cho Brevo SMTP.

---

## Yêu cầu môi trường

- **Docker Desktop** (hoặc Docker Engine + Docker Compose v2)
- **Java 21** (Temurin JDK 21) & **Maven 3.9+**
- **Node.js 22+** & **npm**

---

## Hướng dẫn chạy dự án từ đầu đến cuối

### Bước 1: Tạo và cấu hình file `.env`

Sao chép file mẫu sang `.env` ở thư mục gốc dự án:

```bash
cp .env.example .env
```

Mở `.env` và kiểm tra/điền các nhóm biến sau (tối thiểu để chạy đầy đủ mọi tính năng ở `dev`):

| Nhóm biến | Biến chính | Ghi chú |
|---|---|---|
| **Profile** | `SPRING_PROFILES_ACTIVE=dev` | Kích hoạt cấu hình dev và dữ liệu demo Groomer/Ca làm. |
| **PostgreSQL** | `POSTGRES_DB`, `POSTGRES_USER`, `POSTGRES_PASSWORD` | Mặc định `petcare` / `petcare` / `petcare_dev_pass`, khớp với `docker-compose.yml`. |
| **Bảo mật JWT** | `JWT_SECRET` | Chuỗi bí mật HS256 (`>= 32` bytes; bắt buộc đặt mạnh khi chạy ngoài `dev`/`test`). |
| **Tài khoản Admin** | `APP_ADMIN_EMAIL`, `APP_ADMIN_PASSWORD` | Tài khoản Admin khởi tạo lần đầu (`admin@petcare.local` / `Admin@123456`). |
| **Email (Brevo SMTP)** | `MAIL_HOST`, `MAIL_PORT`, `MAIL_USERNAME`, `MAIL_PASSWORD`, `MAIL_FROM`, `MAIL_SMTP_AUTH`, `MAIL_SMTP_STARTTLS` | Mặc định `smtp-relay.brevo.com:587` (`AUTH=true`, `STARTTLS=true`). Lấy thông tin tại **Brevo Dashboard > SMTP & API > SMTP** và dùng `MAIL_FROM` là email đã xác minh sender trên Brevo. (Nếu muốn bắt mail local bằng Mailpit thay vì gửi thật, đặt `MAIL_HOST=localhost`, `MAIL_PORT=1025`, `MAIL_SMTP_AUTH=false`, `MAIL_SMTP_STARTTLS=false`). |
| **Cloudinary** | `CLOUDINARY_CLOUD_NAME`, `CLOUDINARY_API_KEY`, `CLOUDINARY_API_SECRET`, `CLOUDINARY_FOLDER_PREFIX` | Cần điền key thật nếu muốn test tải ảnh trực tiếp từ thiết bị (ví dụ `CLOUDINARY_FOLDER_PREFIX=mochi_pet`). |
| **PayOS (VietQR)** | `PAYOS_CLIENT_ID`, `PAYOS_API_KEY`, `PAYOS_CHECKSUM_KEY`, `PAYOS_BASE_URL`, `PAYOS_RETURN_URL`, `PAYOS_CANCEL_URL` | Lấy từ kênh thanh toán trên `my.payos.vn`. Mặc định return/cancel trỏ về `http://localhost:5173/payment/payos-return`. |
| **Frontend** | `VITE_API_BASE_URL=http://localhost:8080/api/v1` | URL gốc gọi REST API (tự suy ra WebSocket `/ws`). |

> **Lưu ý bảo mật:** File `.env` đã nằm trong `.gitignore` và **không** được commit lên Git. Khi triển khai thật ngoài `dev`/`test`, `application.yml` không giữ mật khẩu/khóa mặc định — bạn phải truyền đủ `JWT_SECRET`, `APP_ADMIN_PASSWORD`, bộ khóa `CLOUDINARY_*` và `PAYOS_*`.

---

### Bước 2: Khởi động hạ tầng bằng Docker

Tại thư mục gốc dự án, chạy các container nền:

```bash
docker compose up -d
docker compose ps
```

Đợi cả 3 dịch vụ (`petcare-postgres`, `petcare-redis`, `petcare-mailpit`) ở trạng thái `Up` / `healthy`.

Kiểm tra PostgreSQL đã kích hoạt đủ extension `btree_gist` và `vector`:

```bash
docker compose exec -T postgres psql -U petcare -d petcare -c "\dx"
```

Các lệnh Docker hữu ích khác khi phát triển:

```bash
# Xem log PostgreSQL hoặc Mailpit
docker compose logs -f postgres mailpit

# Tắt container (vẫn giữ dữ liệu database trong Docker volume)
docker compose down

# Tắt và xóa sạch toàn bộ volume DB/Redis để khởi tạo lại từ đầu (chú ý: mất dữ liệu local)
docker compose down -v && docker compose up -d
```

---

### Bước 3: Chạy Backend (Spring Boot)

Mở **Terminal 1** tại thư mục gốc, nạp file `.env`, chọn đúng **Java 21**, rồi khởi động Spring Boot:

```bash
set -a && source .env && set +a

# Trên macOS có nhiều JDK, trỏ đúng Java 21 (ví dụ):
export JAVA_HOME=$(/usr/libexec/java_home -v 21)

cd backend
SPRING_PROFILES_ACTIVE=dev mvn spring-boot:run
```

Khi server khởi động thành công tại `http://localhost:8080`, hệ thống sẽ tự động:
1. Chạy Flyway migrations `V1` → `V13` (bao gồm dữ liệu mẫu sản phẩm ở `V6` và dịch vụ Spa ở `V9`).
2. Tạo tài khoản `ADMIN` mặc định (`AdminSeeder`) và 2 tài khoản `GROOMER` + ca làm T2–CN 09:00–18:00 (`DemoGroomerShiftSeeder` ở profile `dev`).

---

### Bước 4: Chạy Frontend (React + Vite)

Mở **Terminal 2**:

```bash
cd frontend
npm ci
npm run dev
```

Frontend chạy tại: `http://localhost:5173`.

---

## Truy cập & Tài khoản sử dụng nhanh

| Thành phần | Địa chỉ / Thông tin |
|---|---|
| **Website Mochi Pet** | <http://localhost:5173> |
| **Mailpit (hộp thư local)** | <http://localhost:8025> |
| **Swagger UI (API Docs)** | <http://localhost:8080/swagger-ui.html> |
| **Tài khoản Admin (`dev`)** | `admin@petcare.local` / `Admin@123456` |
| **Tài khoản Groomer (`dev`)** | `groomer1@mochipet.local`, `groomer2@mochipet.local` / mật khẩu giống `APP_ADMIN_PASSWORD` (`Admin@123456`) |
| **Tài khoản Khách hàng** | Tự đăng ký tại <http://localhost:5173/register> |

### Lưu ý khi test thanh toán PayOS (VietQR) ở `localhost`
- **Không cần tunnel vẫn đối soát được:** Sau khi thanh toán hoặc hủy trên cổng PayOS, trình duyệt quay về `http://localhost:5173/payment/payos-return`. Backend sẽ gọi trực tiếp API đối soát trạng thái đơn trên PayOS (`GET /v2/payment-requests/{orderCode}`) và cập nhật đơn hàng / cọc Spa an toàn.
- **Nếu muốn nhận Webhook tự động (`POST /api/v1/payments/payos/webhook`):** Chạy `ngrok http 8080` để lấy URL HTTPS công khai và cấu hình `https://<domain-ngrok>/api/v1/payments/payos/webhook` trên trang quản trị `my.payos.vn`.

---

## Chạy kiểm thử tự động & Build

> **Yêu cầu:** Docker phải đang chạy vì các bài integration test Backend sử dụng **Testcontainers PostgreSQL 16**.

```bash
# 1. Kiểm thử toàn bộ Backend (160 tests)
cd backend
JAVA_HOME=$(/usr/libexec/java_home -v 21) mvn -B test

# 2. Kiểm thử & Build Frontend (26 test files / 107 tests)
cd ../frontend
npm test -- --run
npm run build
```
