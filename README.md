# Mochi Pet

Kho mã nguồn cho **Mochi Pet** — Nền tảng Pet Shop kết hợp **Thương mại điện tử** (thức ăn lọc thành phần dị ứng & phụ kiện thú cưng), **Đặt lịch Spa/Grooming chống trùng giờ**, **Hồ sơ thú cưng & nhắc lịch tiêm chủng**, và **Trợ lý AI (RAG)** tư vấn có trích nguồn.

## Kiến trúc tổng quan

- **`backend/`** — Java 21 + Spring Boot 3 REST API (`/api/v1`), lưu trữ PostgreSQL với Flyway migrations, hỗ trợ Redis cache/rate-limit và gửi email qua SMTP.
- **`frontend/`** — Ứng dụng React 18 + TypeScript + Vite + Tailwind CSS v4 (giao diện chủ đề Giáng Sinh).
- **`docker/` & `docker-compose.yml`** — Các dịch vụ chạy nền cho môi trường phát triển:
  - **PostgreSQL 16 (`pgvector/pgvector:pg16`)** tại `localhost:5432` (database `petcare` kèm extension `btree_gist` và `vector`).
  - **Redis 7 (`redis:7-alpine`)** tại `localhost:6379`.
  - **Mailpit (`axllent/mailpit`)** SMTP tại `localhost:1025` và giao diện xem email tại `http://localhost:8025`.

## Yêu cầu môi trường

- Docker & Docker Compose
- Java 21 (Temurin) & Maven 3.9+
- Node.js 22+ & npm

## Hướng dẫn chạy dự án

### 1. Cấu hình biến môi trường

Sao chép file mẫu sang `.env` và chỉnh lại giá trị nếu cần (mặc định bật `SPRING_PROFILES_ACTIVE=dev` cho local):

```bash
cp .env.example .env
```

> **Lưu ý bảo mật:** Khi triển khai ngoài môi trường `dev`/`test`, bắt buộc phải cấu hình `JWT_SECRET` (tối thiểu 32 bytes cho HS256), `APP_ADMIN_PASSWORD`, và bộ biến Cloudinary (`CLOUDINARY_CLOUD_NAME`, `CLOUDINARY_API_KEY`, `CLOUDINARY_API_SECRET`; có thể cấu hình thêm `CLOUDINARY_FOLDER_PREFIX`, mặc định `mochi-pet`); file `application.yml` gốc không chứa sẵn khóa bí mật hay mật khẩu mặc định.

### 2. Khởi động hạ tầng Docker

```bash
docker compose up -d
docker compose ps
```

Kiểm tra các extension PostgreSQL (`btree_gist`, `vector`):

```bash
docker compose exec -T postgres psql -U petcare -d petcare -c "\dx"
```

Giao diện Mailpit xem email local: <http://localhost:8025>.

### 3. Chạy Backend

```bash
cd backend
# Trên macOS có nhiều bản JDK, chọn đúng Java 21:
# export JAVA_HOME=$(/usr/libexec/java_home -v 21)
SPRING_PROFILES_ACTIVE=dev mvn spring-boot:run
```

Chạy kiểm thử Backend (`application-test.yml` qua `@ActiveProfiles("test")` và Testcontainers):

```bash
cd backend
mvn -B test
```

### 4. Chạy Frontend

```bash
cd frontend
npm ci
npm run dev
```

Build và chạy kiểm thử Frontend:

```bash
cd frontend
npm run build
npm test
```
