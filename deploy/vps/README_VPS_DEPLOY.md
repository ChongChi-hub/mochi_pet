# Hướng dẫn chuẩn bị Database & Deploy Monolith lên VPS

## 1. Thông tin tài khoản Quản trị (Admin) mặc định
- **Email:** `admin@mochipet.com`
- **Mật khẩu:** `12345678`
- **Dữ liệu đã seed sẵn trong `mochi_pet_vps.sql`:**
  - `6` danh mục sản phẩm (3 danh mục gốc + 3 danh mục con)
  - `6` thương hiệu (`Royal Canin`, `SmartHeart`, `Whiskas`, `Me-O`, `SOS`, `Mochi Pet Studio`)
  - `50` sản phẩm mẫu + `70` biến thể (SKU `MOCHI-001` .. `MOCHI-070`) + tồn kho khởi tạo (`IMPORT`)
  - `50/50` ảnh sản phẩm thực tế khớp đúng tên sản phẩm đã được đẩy lên Cloudinary (`https://res.cloudinary.com/dxd5dmptq/...`)
  - `4` dịch vụ Spa/Grooming/Hotel + `20` bảng giá theo loài & cân nặng
  - Cấu hình giao diện cửa hàng mặc định (`ACTIVE_THEME = christmas`)

## 2. Khôi phục Database trực tiếp lên VPS PostgreSQL

```bash
# Tạo database và nạp toàn bộ schema + dữ liệu sạch
psql -U postgres -c "CREATE USER petcare WITH PASSWORD 'thay-mat-khau-manh';"
psql -U postgres -c "CREATE DATABASE petcare OWNER petcare;"
psql -U petcare -d petcare -f deploy/vps/mochi_pet_vps.sql
```

> Lưu ý: Bạn có thể thay `petcare_prod_pass` hoặc dùng tên DB khác, miễn là truyền khớp trong biến môi trường khi chạy Backend.

## 3. Build & Chạy Backend Monolith (1 file `.jar` duy nhất)

```bash
cd backend
mvn -B -DskipTests package
```

Chạy ứng dụng trên VPS:

```bash
java -Xms256m -Xmx512m -jar target/petcare-backend-0.1.0-SNAPSHOT.jar \
  --POSTGRES_HOST=localhost \
  --POSTGRES_PORT=5432 \
  --POSTGRES_DB=petcare \
  --POSTGRES_USER=petcare \
  --POSTGRES_PASSWORD=thay-mat-khau-manh \
  --JWT_SECRET=thay-chuoi-bi-mat-toi-thieu-64-ky-tu \
  --APP_ADMIN_EMAIL=admin@mochipet.com \
  --APP_ADMIN_PASSWORD=12345678
```

*(Hoặc nạp toàn bộ biến môi trường từ file `.env` / systemd service, kèm `CLOUDINARY_*`, `PAYOS_*`, `MAIL_*`, `GEMINI_API_KEY`).*
