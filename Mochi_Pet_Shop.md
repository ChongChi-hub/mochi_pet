<p align="center">
  <img src="frontend/public/logo.png" alt="Mochi Pet Shop Logo" width="160" />
</p>

<h1 align="center">Mochi Pet Shop</h1>

<p align="center">
  <strong>Hệ sinh thái chăm sóc thú cưng toàn diện: Cửa hàng trực tuyến • Bán hàng tại quầy (POS) • Spa &amp; Grooming • Giao hàng định vị bản đồ • Hạng thành viên trọn đời • Trợ lý AI Mochai</strong>
</p>

---

## Tổng quan hệ thống Mochi Pet Shop

**Mochi Pet Shop** là nền tảng thương mại điện tử và quản lý vận hành cửa hàng thú cưng đa vai trò, kết nối đồng bộ từ trải nghiệm mua sắm của khách hàng đến quy trình bán hàng tại quầy, chăm sóc Spa/Grooming, điều phối giao nhận và phân tích doanh thu thực tế.

### 1. Cửa hàng sản phẩm & Dinh dưỡng an toàn
- **Danh mục & Thương hiệu phong phú:** Quản lý sản phẩm theo danh mục, thương hiệu, biến thể SKU, giá bán và tồn kho chi tiết.
- **Lọc thành phần dị ứng thông minh:** Gắn nhãn thành phần dễ gây dị ứng trên từng sản phẩm và tự động đối chiếu, lọc an toàn theo hồ sơ dị ứng của từng bé thú cưng.
- **Quản lý tồn kho chặt chẽ:** Khóa bi quan ở tầng cơ sở dữ liệu khi trừ tồn kho đặt hàng/POS và cảnh báo sắp hết hàng theo thời gian thực trên thanh điều hướng quản trị.
- **Đánh giá sản phẩm & Phản hồi từ Admin:** Mặc định hiển thị điểm đánh giá 5 sao khi chưa có đánh giá, tự động cập nhật trung bình cộng khi có nhận xét mới và cho phép Admin phản hồi trực tiếp từng đánh giá của khách hàng.

### 2. Đặt hàng Online, Bản đồ giao hàng & Shipper
- **Chọn chi nhánh & Tính phí giao hàng theo km:** Hỗ trợ quản lý cơ sở chính và các chi nhánh; tích hợp bản đồ **OpenStreetMap / Leaflet** tìm địa chỉ chi tiết trên toàn quốc và tự động tính phí giao hàng theo khoảng cách (km).
- **Voucher / Phiếu giảm giá 2 nhóm dùng đồng thời:** Tách biệt **Mã giảm giá đơn hàng** (`FIXED`/`PERCENT`) và **Mã ưu đãi phí vận chuyển** (`FREE_SHIP` miễn phí 100%, `FIXED`, `PERCENT`) kèm điều kiện đơn tối thiểu; cho phép áp dụng đồng thời 2 mã (1 mã đơn + 1 mã ship) khi thanh toán và tự động trừ số lượng giới hạn.
- **Quy trình xử lý đơn hàng & Cảnh báo chuẩn bị hàng:**
  `PENDING_PAYMENT` → `CONFIRMED` → `PROCESSING` → `READY_FOR_SHIPPING` → `SHIPPING` → `COMPLETED` (hoặc `DELIVERY_FAILED` khi giao không thành công kèm lý do và số lần thử giao). Các đơn hàng mới (`CONFIRMED`) hoặc đang xử lý chưa chuẩn bị xong (`PROCESSING`) được tô đỏ nhạt nổi bật tại trang quản lý đơn hàng.
- **Chỉ đường OSRM & Theo dõi Shipper theo tên đường thực tế:** Tích hợp **OSRM + OpenStreetMap** vẽ lộ trình bám sát từng tuyến đường, chỉ dẫn từng ngã rẽ (turn-by-turn), thời gian dự kiến (ETA), mở nhanh Google Maps cho Shipper và hiển thị trực tiếp tên đường tài xế đang đi qua cho khách hàng theo thời gian thực qua WebSocket.
- **Hủy đơn & Hoàn tiền VietQR:** Khách hàng gửi yêu cầu hoàn tiền kèm thông tin tài khoản ngân hàng; hệ thống hiển thị mã QR hoàn tiền để Admin kiểm tra, quét chuyển khoản và xác nhận hoàn tất, có thông báo nổi bật cho Admin.

### 3. Bán hàng tại quầy (POS)
- **Tối ưu thao tác cho nhân viên bán hàng (`SALES` / `ADMIN`):** Tìm sản phẩm nhanh, tạo giỏ hàng tại quầy và thu tiền bằng **Tiền mặt (`CASH`)** hoặc **Chuyển khoản PayOS VietQR (`PAYOS`)**.
- **Gợi ý khách hàng thành viên tại quầy:** Khi nhân viên nhập số điện thoại hoặc tên khách hàng, hệ thống tự động gợi ý danh sách khách hàng kèm hạng thành viên, `%` ưu đãi và tổng chi tiêu để áp dụng giảm giá và tích luỹ điểm trực tiếp cho khách.

### 4. Dịch vụ Spa / Grooming & Chống trùng lịch
- **Đặt lịch trực tuyến theo chi nhánh & Groomer:** Khách hàng chọn bé thú cưng, gói dịch vụ (tính giá theo giống/cân nặng), chi nhánh, Groomer và khung giờ trống theo ca làm việc.
- **Chống trùng lịch ở tầng PostgreSQL:** Áp dụng constraint `btree_gist` đảm bảo không xảy ra trùng ca của cùng một Groomer.
- **Cọc online & Thanh toán phần còn lại tại quầy:** Khách hàng đặt cọc qua PayOS VietQR; nhân viên Groomer cập nhật tiến trình chăm sóc (`PENDING_DEPOSIT` → `CONFIRMED` → `CHECKED_IN` → `IN_PROGRESS` → `COMPLETED`) theo thời gian thực qua WebSocket, phần chi phí còn lại được thanh toán thuận tiện tại quầy qua `SALES`.

### 5. Hệ thống Thành viên 5 hạng tích luỹ trọn đời
- **Cơ chế lên hạng trọn đời:** Tổng chi tiêu hợp lệ từ đơn hàng Online hoàn tất, đơn POS tại quầy và dịch vụ Spa được ghi nhận cộng dồn trọn đời (chỉ lên hạng, không tụt hạng).
- **Cộng dồn với Voucher:** Chiết khấu thành viên được áp dụng đồng thời cùng mã giảm giá trên đơn Online, đơn POS và đặt lịch Spa.

| Hạng thành viên | Ngưỡng tổng chi tiêu tích luỹ | Ưu đãi giảm giá |
|---|---|---|
| **Đồng (`BRONZE`)** | Từ `0 đ` | **0%** |
| **Bạc (`SILVER`)** | Từ `2.000.000 đ` | **2%** |
| **Vàng (`GOLD`)** | Từ `5.000.000 đ` | **4%** |
| **Bạch kim (`PLATINUM`)** | Từ `12.000.000 đ` | **6%** |
| **Kim cương (`DIAMOND`)** | Từ `25.000.000 đ` | **10%** |

### 6. Hồ sơ thú cưng & Sổ tiêm phòng tự động
- Lưu trữ hồ sơ từng bé thú cưng (loài, giống, cân nặng, ngày sinh, thẻ dị ứng thực phẩm, ảnh đại diện tải trực tiếp từ thiết bị lên Cloudinary).
- Theo dõi sổ tiêm phòng / tẩy giun và tự động gửi email nhắc lịch sắp tới hạn.

### 7. Trợ lý AI Mochai & Chăm sóc khách hàng (CSKH)
- **Trợ lý AI Mochai:** Tích hợp **Google Gemini API** kết hợp dữ liệu trực tiếp từ cửa hàng (sản phẩm, tồn kho, đánh giá, dịch vụ Spa, voucher, hạng thành viên và hồ sơ thú cưng) để tư vấn chính xác và hiển thị thẻ sản phẩm gợi ý kèm đánh giá sao.
- **Kênh CSKH trực tiếp:** Nút CSKH riêng biệt cho phép khách hàng gửi phản ánh/khiếu nại, đính kèm ngữ cảnh và trao đổi trực tiếp với Admin.

### 8. Phân quyền 5 vai trò (RBAC) & Chủ đề theo mùa
- **5 vai trò chuyên biệt:**
  - `ADMIN`: Toàn quyền quản trị hệ thống, dashboard doanh thu thực, sản phẩm, tồn kho, đơn hàng, dịch vụ Spa, chi nhánh, voucher, người dùng, CSKH, đánh giá và giao diện.
  - `SALES`: Bán hàng tại quầy (POS), quản lý danh mục, tồn kho, đơn hàng và lịch đặt Spa.
  - `GROOMER`: Quản lý và cập nhật tiến trình các ca Spa/Grooming được phân công.
  - `SHIPPER`: Tiếp nhận đơn sẵn sàng giao, cập nhật vị trí trên bản đồ và xác nhận giao thành công / giao thất bại.
  - `CUSTOMER`: Mua sắm trực tuyến, quản lý thú cưng, sổ tiêm phòng, đặt lịch Spa, theo dõi đơn hàng và tích luỹ hạng thành viên.
- **Thông báo thời gian thực:** WebSocket STOMP (`/ws`) đồng bộ badge số lượng công việc/cảnh báo ngay trên thanh điều hướng cho từng vai trò.
- **Chủ đề lễ hội linh hoạt:** Admin có thể chuyển đổi toàn hệ thống giữa 3 giao diện **Mặc Định Quanh Năm**, **Giáng Sinh An Lành** (hiệu ứng tuyết rơi, dải đèn trang trí) và **Năm Mới Rộn Ràng** (hoa mai/đào rơi, đèn lồng lễ hội).

---

## Kiến trúc kỹ thuật

- **Backend (`backend/`):** Java 21, Spring Boot 3, Spring Security (JWT + RBAC), Spring Data JPA, Flyway migrations (`V1`–`V24`), WebSocket STOMP (`/ws`), Brevo SMTP bất đồng bộ (`@Async` + `@Scheduled`), Cloudinary signed upload, PayOS (VietQR), Gemini REST client, OpenAPI / Swagger UI.
- **Frontend (`frontend/`):** React 18, TypeScript, Vite 6, Tailwind CSS v4, Zustand, TanStack Query, React Router v7, `@stomp/stompjs`, Leaflet (OpenStreetMap), Recharts.
- **Hạ tầng Docker (`docker-compose.yml`):**
  - `petcare-postgres` (`pgvector/pgvector:pg16`, cổng `5432`) với extension `btree_gist` và `vector` trong [docker/postgres/init.sql](docker/postgres/init.sql).
  - `petcare-redis` (`redis:7-alpine`, cổng `6379`).
  - `petcare-mailpit` (`axllent/mailpit:latest`, cổng `1025` & `8025`) để test email cục bộ khi cần.

---

## Hướng dẫn cài đặt và chạy dự án

### Yêu cầu môi trường
- **Docker Desktop** (hoặc Docker Engine + Docker Compose v2)
- **Java 21** (Temurin JDK 21) & **Maven 3.9+**
- **Node.js 22+** & **npm**

### Bước 1: Tạo file `.env`
Sao chép mẫu cấu hình từ [.env.example](.env.example):

```bash
cp .env.example .env
```

Điền các nhóm biến cần thiết trong `.env`:
- **PostgreSQL & Profile:** `SPRING_PROFILES_ACTIVE=dev`, `POSTGRES_DB`, `POSTGRES_USER`, `POSTGRES_PASSWORD`.
- **JWT & Admin:** `JWT_SECRET` (tối thiểu 32 bytes), `APP_ADMIN_EMAIL`, `APP_ADMIN_PASSWORD`.
- **Email (Brevo SMTP hoặc Mailpit local):** `MAIL_HOST`, `MAIL_PORT`, `MAIL_USERNAME`, `MAIL_PASSWORD`, `MAIL_FROM`, `MAIL_SMTP_AUTH`, `MAIL_SMTP_STARTTLS`.
- **Cloudinary:** `CLOUDINARY_CLOUD_NAME`, `CLOUDINARY_API_KEY`, `CLOUDINARY_API_SECRET`, `CLOUDINARY_FOLDER_PREFIX`.
- **PayOS (VietQR):** `PAYOS_CLIENT_ID`, `PAYOS_API_KEY`, `PAYOS_CHECKSUM_KEY`, `PAYOS_BASE_URL`, `PAYOS_RETURN_URL`, `PAYOS_CANCEL_URL`.
- **Gemini AI (Mochai):** `GEMINI_API_KEY`, `GEMINI_MODEL`.
- **Frontend:** `VITE_API_BASE_URL=http://localhost:8080/api/v1`.

> **Lưu ý bảo mật:** File `.env` đã được khai báo trong `.gitignore`, tuyệt đối không commit lên Git.

### Bước 2: Khởi động hạ tầng Docker

```bash
docker compose up -d
docker compose ps
```

### Bước 3: Chạy Backend (Spring Boot)

```bash
set -a && source .env && set +a
export JAVA_HOME=$(/usr/libexec/java_home -v 21) # trên macOS
cd backend
SPRING_PROFILES_ACTIVE=dev mvn spring-boot:run
```

Backend chạy tại `http://localhost:8080` (Swagger UI: `http://localhost:8080/swagger-ui.html`). Khi khởi động ở profile `dev`, hệ thống tự động chạy Flyway migrations `V1` → `V24`, tạo tài khoản Admin mặc định và 2 tài khoản Groomer demo kèm ca làm.

### Bước 4: Chạy Frontend (React + Vite)

```bash
cd frontend
npm ci
npm run dev
```

Truy cập website tại `http://localhost:5173`.

---

## Kiểm thử & Build (CI/CD)

> Yêu cầu Docker đang chạy để Testcontainers PostgreSQL 16 thực thi integration tests ở Backend.

```bash
# Backend (Java 21 + Maven)
cd backend
JAVA_HOME=$(/usr/libexec/java_home -v 21) mvn -B test

# Frontend (Node 22 + Vite + Vitest)
cd ../frontend
npm run build
npm test
```
