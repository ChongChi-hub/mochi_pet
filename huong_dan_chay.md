# Hướng dẫn chạy dự án Mochi Pet (Docker, Backend, Frontend)

Tài liệu này hướng dẫn từng bước khởi động đầy đủ **Docker**, **Backend (Spring Boot)** và **Frontend (React + Vite)** trên máy cá nhân.

---

## 1. Yêu cầu môi trường

- **Docker Desktop** (hỗ trợ `docker compose`)
- **Java 21** (Temurin JDK 21) và **Maven 3.9+**
- **Node.js 22+** và **npm**

---

## 2. Chuẩn bị file `.env`

Nếu chưa có file `.env` ở thư mục gốc dự án, tạo từ file mẫu:

```bash
cp .env.example .env
```

> Kiểm tra các nhóm biến trong `.env`: PostgreSQL (`petcare`), `SPRING_PROFILES_ACTIVE=dev`, JWT, Mail (Gmail SMTP hoặc Brevo SMTP), Cloudinary và PayOS. Không đưa file `.env` lên Git.

---

## 3. Khởi động Docker (PostgreSQL 16, Redis 7, Mailpit)

Mở **Docker Desktop**, sau đó tại thư mục gốc dự án chạy:

```bash
docker compose up -d
docker compose ps
```

Các dịch vụ chạy nền gồm:

| Container | Image | Cổng | Vai trò |
|---|---|---|---|
| `petcare-postgres` | `pgvector/pgvector:pg16` | `5432` | Database `petcare` (tự bật `btree_gist` và `vector` qua `docker/postgres/init.sql`) |
| `petcare-redis` | `redis:7-alpine` | `6379` | Redis cache / hạ tầng |
| `petcare-mailpit` | `axllent/mailpit:latest` | `1025`, `8025` | SMTP giả lập & giao diện xem mail local tại `http://localhost:8025` (nếu dùng Mailpit) |

Kiểm tra nhanh PostgreSQL đã có đủ extension `btree_gist` và `vector`:

```bash
docker compose exec -T postgres psql -U petcare -d petcare -c "\dx"
```

### Một số lệnh Docker hay dùng
```bash
# Xem log các container
docker compose logs -f postgres redis

# Tạm dừng container (giữ nguyên dữ liệu DB)
docker compose down

# Xóa toàn bộ dữ liệu DB/Redis để dựng lại sạch từ đầu
docker compose down -v && docker compose up -d
```

---

## 4. Chạy Backend (Terminal 1)

Mở **Terminal 1** tại thư mục gốc dự án, nạp biến môi trường từ `.env`, chọn đúng **Java 21**, rồi chạy Spring Boot:

```bash
set -a && source .env && set +a
export JAVA_HOME=$(/usr/libexec/java_home -v 21)

cd backend
SPRING_PROFILES_ACTIVE=dev mvn spring-boot:run
```

> **Lưu ý:** Nếu bạn vừa sửa file `.env`, hãy tắt Backend (`Ctrl + C`), chạy lại `set -a && source .env && set +a` rồi khởi động lại `mvn spring-boot:run`.

Khi thấy thông báo `Started PetCareApplication` trên cổng `8080`, Backend đã tự động:
- Chạy Flyway migrations `V1` → `V13` (bao gồm dữ liệu mẫu sản phẩm `V6` và dịch vụ Spa `V9`).
- Khởi tạo tài khoản `ADMIN` mặc định và 2 tài khoản `GROOMER` kèm ca làm việc T2–CN (`09:00–18:00`) ở profile `dev`.

---

## 5. Chạy Frontend (Terminal 2)

Mở **Terminal 2** tại thư mục gốc dự án:

```bash
cd frontend
npm install
npm run dev
```

Frontend sẽ chạy tại: **<http://localhost:5173>**

---

## 6. Địa chỉ truy cập & Tài khoản test nhanh

| Mục | Đường dẫn / Thông tin |
|---|---|
| **Trang chủ Mochi Pet** | <http://localhost:5173> |
| **Swagger UI (API Docs)** | <http://localhost:8080/swagger-ui.html> |
| **Health check Backend** | <http://localhost:8080/actuator/health> |
| **Mailpit UI (nếu cấu hình `MAIL_HOST=localhost`)** | <http://localhost:8025> |
| **Tài khoản Admin (`dev`)** | `admin@petcare.local` / `Admin@123456` |
| **Tài khoản Groomer (`dev`)** | `groomer1@mochipet.local`, `groomer2@mochipet.local` / `Admin@123456` |
| **Đăng ký Khách hàng mới** | <http://localhost:5173/register> (xác thực OTP 6 chữ số gửi về email) |

---

## 7. Chạy kiểm thử tự động (tùy chọn)

> **Lưu ý:** Cần bật sẵn Docker vì test Backend dùng Testcontainers PostgreSQL 16.

```bash
# Kiểm thử toàn bộ Backend
cd backend
JAVA_HOME=$(/usr/libexec/java_home -v 21) mvn -B test

# Kiểm thử & Build Frontend
cd ../frontend
npm test -- --run
npm run build
```
