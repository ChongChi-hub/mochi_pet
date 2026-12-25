# Cơ sở dữ liệu Mochi Pet Shop (PostgreSQL 16)

Tài liệu mô tả đầy đủ cấu trúc **33 bảng** trong schema `public` của **Mochi Pet Shop** sau khi áp dụng toàn bộ Flyway migrations **`V1` → `V24`**.

- **Hệ quản trị:** PostgreSQL 16 (`pgvector/pgvector:pg16`)
- **Extensions kích hoạt:** `btree_gist` (khóa chống trùng ca Groomer ở tầng DB), `vector` (`pgvector`)
- **Phạm vi:** **32 bảng nghiệp vụ** thuộc 6 phân hệ + **1 bảng hệ thống** `flyway_schema_history`

---

## Mục lục theo phân hệ

1. [Tài khoản, Xác thực, Địa chỉ & Thành viên](#1-tài-khoản-xác-thực-địa-chỉ--thành-viên-6-bảng): `users`, `addresses`, `refresh_tokens`, `password_reset_tokens`, `registration_otps`, `membership_transactions`
2. [Thú cưng, Tiêm phòng & Nhắc lịch](#2-thú-cưng-tiêm-phòng--nhắc-lịch-3-bảng): `pets`, `pet_vaccinations`, `reminders`
3. [Danh mục, Sản phẩm, Tồn kho & Đánh giá](#3-danh-mục-sản-phẩm-tồn-kho--đánh-giá-7-bảng): `categories`, `brands`, `products`, `product_images`, `product_variants`, `inventory_movements`, `product_reviews`
4. [Giỏ hàng, Chi nhánh, Voucher, Đơn hàng & Thanh toán](#4-giỏ-hàng-chi-nhánh-voucher-đơn-hàng--thanh-toán-7-bảng): `carts`, `cart_items`, `store_branches`, `vouchers`, `orders`, `order_items`, `payments`
5. [Dịch vụ Spa / Grooming / Hotel & Đặt lịch](#5-dịch-vụ-spa--grooming--hotel--đặt-lịch-5-bảng): `services`, `service_price_rules`, `staff_shifts`, `bookings`, `booking_progress`
6. [Thông báo, CSKH & Cấu hình giao diện](#6-thông-báo-cskh--cấu-hình-giao-diện-4-bảng): `notifications`, `support_tickets`, `support_messages`, `site_settings`
7. [Quản lý phiên bản Flyway](#7-quản-lý-phiên-bản-schema-flyway-1-bảng): `flyway_schema_history`

---

## Sơ đồ quan hệ tổng quan

```mermaid
erDiagram
    users ||--o{ addresses : "có"
    users ||--o{ refresh_tokens : "sở hữu"
    users ||--o{ password_reset_tokens : "yêu cầu"
    users ||--o{ membership_transactions : "tích luỹ"
    users ||--o{ pets : "sở hữu (owner_id)"
    pets ||--o{ pet_vaccinations : "tiêm phòng"
    pet_vaccinations ||--o{ reminders : "tạo nhắc lịch"

    categories ||--o{ categories : "cha - con"
    categories ||--o{ products : "chứa"
    brands ||--o{ products : "thuộc"
    products ||--o{ product_images : "hình ảnh"
    products ||--o{ product_variants : "biến thể SKU"
    products ||--o{ product_reviews : "đánh giá"
    product_variants ||--o{ inventory_movements : "xuất/nhập kho"

    users ||--|| carts : "giỏ hàng"
    carts ||--o{ cart_items : "gồm"
    product_variants ||--o{ cart_items : "trong giỏ"

    users ||--o{ orders : "đặt hàng"
    store_branches ||--o{ orders : "xử lý"
    vouchers ||--o{ orders : "giảm đơn / giảm ship"
    orders ||--o{ order_items : "chi tiết"
    product_variants ||--o{ order_items : "thuộc"
    orders ||--o{ payments : "thanh toán"

    services ||--o{ service_price_rules : "bảng giá"
    users ||--o{ staff_shifts : "ca làm Groomer"
    users ||--o{ bookings : "khách / groomer"
    pets ||--o{ bookings : "thú cưng"
    services ||--o{ bookings : "dịch vụ"
    bookings ||--o{ booking_progress : "tiến trình Spa"
    bookings ||--o{ payments : "cọc / tất toán"

    users ||--o{ notifications : "nhận"
    users ||--o{ support_tickets : "gửi CSKH"
    support_tickets ||--o{ support_messages : "hội thoại"
```

---

## 1. Tài khoản, Xác thực, Địa chỉ & Thành viên (6 bảng)

### `users`
Lưu thông tin tài khoản người dùng của cả 5 vai trò (`ADMIN`, `SALES`, `GROOMER`, `SHIPPER`, `CUSTOMER`) và trạng thái hạng thành viên trọn đời.

| Cột | Kiểu dữ liệu | Null | Mặc định | Ràng buộc & Ghi chú |
|---|---|---|---|---|
| `id` | `bigint` | NO | Identity | `PRIMARY KEY` |
| `email` | `character varying(255)` | NO | — | `UNIQUE` (`users_email_key`, `uq_users_email_lower` trên `LOWER(email)`) |
| `password_hash` | `character varying(255)` | NO | — | Mật khẩu băm BCrypt |
| `full_name` | `character varying(150)` | NO | — | Họ và tên |
| `phone` | `character varying(30)` | YES | — | Partial index `idx_users_customer_phone` (`role='CUSTOMER' AND status='ACTIVE'`) phục vụ gợi ý SĐT tại quầy POS |
| `avatar_url` | `text` | YES | — | Ảnh đại diện |
| `role` | `character varying(20)` | NO | — | `CHECK`: `ADMIN`, `SALES`, `GROOMER`, `SHIPPER`, `CUSTOMER` |
| `status` | `character varying(20)` | NO | `'ACTIVE'` | `CHECK`: `ACTIVE`, `LOCKED` |
| `created_at` | `timestamp with time zone` | NO | `now()` | Ngày tạo |
| `total_spent` | `bigint` | NO | `0` | `CHECK (total_spent >= 0)` — tổng chi tiêu tích luỹ trọn đời (VNĐ) |
| `membership_tier` | `character varying(20)` | NO | `'BRONZE'` | `CHECK`: `BRONZE`, `SILVER`, `GOLD`, `PLATINUM`, `DIAMOND` |

- **Index:** `idx_users_role_status (role, status)`, `idx_users_customer_phone (phone) WHERE role='CUSTOMER' AND status='ACTIVE'`, `uq_users_email_lower`.

---

### `addresses`
Sổ địa chỉ giao hàng của khách hàng, có tọa độ GPS phục vụ bản đồ và tính phí giao hàng theo km.

| Cột | Kiểu dữ liệu | Null | Mặc định | Ràng buộc & Ghi chú |
|---|---|---|---|---|
| `id` | `bigint` | NO | Identity | `PRIMARY KEY` |
| `user_id` | `bigint` | NO | — | `FK -> users(id) ON DELETE CASCADE` |
| `receiver_name` | `character varying(150)` | NO | — | Tên người nhận |
| `phone` | `character varying(30)` | NO | — | SĐT nhận hàng |
| `province` | `character varying(100)` | NO | — | Tỉnh / Thành phố |
| `district` | `character varying(100)` | NO | — | Quận / Huyện |
| `ward` | `character varying(100)` | NO | — | Phường / Xã |
| `street` | `character varying(255)` | NO | — | Số nhà, tên đường |
| `is_default` | `boolean` | NO | `false` | Địa chỉ mặc định |
| `latitude` | `double precision` | YES | — | Vĩ độ |
| `longitude` | `double precision` | YES | — | Kinh độ |

- **Index:** `idx_addresses_user_id (user_id)`, `uq_addresses_default_per_user UNIQUE (user_id) WHERE is_default = true`.

---

### `refresh_tokens`
Lưu refresh token (dạng hash) phục vụ gia hạn phiên JWT và thu hồi token khi đăng xuất/đổi mật khẩu.

| Cột | Kiểu dữ liệu | Null | Mặc định | Ràng buộc & Ghi chú |
|---|---|---|---|---|
| `id` | `bigint` | NO | Identity | `PRIMARY KEY` |
| `user_id` | `bigint` | NO | — | `FK -> users(id) ON DELETE CASCADE` |
| `token_hash` | `character varying(64)` | NO | — | `UNIQUE` |
| `expires_at` | `timestamp with time zone` | NO | — | Thời điểm hết hạn |
| `revoked` | `boolean` | NO | `false` | Đã thu hồi hay chưa |
| `created_at` | `timestamp with time zone` | NO | `now()` | Thời điểm tạo |

- **Index:** `idx_refresh_tokens_user_id (user_id)`.

---

### `password_reset_tokens`
Lưu mã/token khôi phục mật khẩu gửi qua email.

| Cột | Kiểu dữ liệu | Null | Mặc định | Ràng buộc & Ghi chú |
|---|---|---|---|---|
| `id` | `bigint` | NO | Identity | `PRIMARY KEY` |
| `user_id` | `bigint` | NO | — | `FK -> users(id) ON DELETE CASCADE` |
| `token_hash` | `character varying(64)` | NO | — | `UNIQUE` |
| `expires_at` | `timestamp with time zone` | NO | — | Hạn sử dụng token |
| `used_at` | `timestamp with time zone` | YES | — | Thời điểm đã sử dụng |
| `created_at` | `timestamp with time zone` | NO | `now()` | Thời điểm tạo |

- **Index:** `idx_password_reset_user_id (user_id)`.

---

### `registration_otps`
Lưu thông tin đăng ký tạm thời và mã OTP xác thực email trước khi tạo bản ghi chính thức trong `users`.

| Cột | Kiểu dữ liệu | Null | Mặc định | Ràng buộc & Ghi chú |
|---|---|---|---|---|
| `id` | `bigint` | NO | Identity | `PRIMARY KEY` |
| `email` | `character varying(255)` | NO | — | Email đăng ký |
| `password_hash` | `character varying(255)` | NO | — | Mật khẩu đã hash |
| `full_name` | `character varying(150)` | NO | — | Họ tên |
| `phone` | `character varying(30)` | YES | — | Số điện thoại |
| `otp_hash` | `character varying(64)` | NO | — | Mã OTP đã hash |
| `attempt_count` | `integer` | NO | `0` | `CHECK (attempt_count >= 0)` |
| `resend_count` | `integer` | NO | `0` | `CHECK (resend_count >= 0)` |
| `expires_at` | `timestamp with time zone` | NO | — | Thời điểm hết hạn OTP |
| `last_sent_at` | `timestamp with time zone` | NO | `now()` | Lần gửi gần nhất |
| `consumed_at` | `timestamp with time zone` | YES | — | Thời điểm xác nhận thành công |
| `created_at` | `timestamp with time zone` | NO | `now()` | Thời điểm tạo |

- **Index:** `idx_registration_otps_email_created (LOWER(email), created_at DESC)`.

---

### `membership_transactions`
Sổ cái bất biến (idempotent) ghi nhận từng giao dịch cộng chi tiêu tích luỹ lên hạng thành viên từ đơn Online, đơn POS và lịch Spa.

| Cột | Kiểu dữ liệu | Null | Mặc định | Ràng buộc & Ghi chú |
|---|---|---|---|---|
| `id` | `bigint` | NO | Identity | `PRIMARY KEY` |
| `user_id` | `bigint` | NO | — | `FK -> users(id) ON DELETE CASCADE` |
| `source_type` | `character varying(30)` | NO | — | `CHECK`: `ORDER_ONLINE`, `ORDER_POS`, `SPA_BOOKING` |
| `source_id` | `bigint` | NO | — | ID đơn hàng / lịch hẹn gốc; `UNIQUE (source_type, source_id)` |
| `source_code` | `character varying(40)` | NO | — | Mã đơn hàng / mã lịch hẹn hiển thị |
| `amount` | `bigint` | NO | — | `CHECK (amount > 0)` — số tiền đủ điều kiện cộng tích luỹ |
| `tier_before` | `character varying(20)` | NO | — | Hạng trước giao dịch |
| `tier_after` | `character varying(20)` | NO | — | Hạng sau giao dịch (không bao giờ tụt hạng) |
| `created_at` | `timestamp with time zone` | NO | `now()` | Thời điểm ghi nhận |

- **Index:** `idx_membership_tx_user_created (user_id, created_at DESC)`.

---

## 2. Thú cưng, Tiêm phòng & Nhắc lịch (3 bảng)

### `pets`
Hồ sơ thú cưng của khách hàng, dùng cho lọc sản phẩm tránh dị ứng, tính giá dịch vụ Spa theo cân nặng và theo dõi tiêm phòng.

| Cột | Kiểu dữ liệu | Null | Mặc định | Ràng buộc & Ghi chú |
|---|---|---|---|---|
| `id` | `bigint` | NO | Identity | `PRIMARY KEY` |
| `owner_id` | `bigint` | NO | — | `FK -> users(id) ON DELETE CASCADE` |
| `name` | `character varying(150)` | NO | — | Tên bé thú cưng |
| `species` | `character varying(20)` | NO | — | `CHECK`: `DOG`, `CAT`, `OTHER` |
| `breed` | `character varying(120)` | YES | — | Giống |
| `gender` | `character varying(20)` | YES | — | `CHECK`: `MALE`, `FEMALE`, `UNKNOWN` |
| `birth_date` | `date` | YES | — | Ngày sinh |
| `weight_kg` | `numeric(5,2)` | YES | — | `CHECK (weight_kg > 0 AND weight_kg <= 150)` |
| `coat_type` | `character varying(20)` | YES | — | `CHECK`: `SHORT`, `LONG`, `CURLY` |
| `allergen_tags` | `text[]` | NO | `'{}'::text[]` | Mảng thẻ thành phần dị ứng (`chicken`, `grain`, v.v.) |
| `allergies` | `text` | YES | — | Mô tả dị ứng tự do |
| `health_notes` | `text` | YES | — | Ghi chú sức khỏe |
| `avatar_url` | `text` | YES | — | Ảnh thú cưng (Cloudinary) |
| `deleted_at` | `timestamp with time zone` | YES | — | Xóa mềm |
| `created_at` | `timestamp with time zone` | NO | `now()` | Ngày tạo |

- **Index:** `idx_pets_owner_active (owner_id, created_at DESC) WHERE deleted_at IS NULL`, `idx_pets_allergen_tags USING gin (allergen_tags)`.

---

### `pet_vaccinations`
Sổ theo dõi lịch sử tiêm phòng vắc-xin và tẩy giun của từng thú cưng.

| Cột | Kiểu dữ liệu | Null | Mặc định | Ràng buộc & Ghi chú |
|---|---|---|---|---|
| `id` | `bigint` | NO | Identity | `PRIMARY KEY` |
| `pet_id` | `bigint` | NO | — | `FK -> pets(id) ON DELETE CASCADE` |
| `vaccine_name` | `character varying(150)` | NO | — | Tên mũi tiêm / thuốc tẩy giun |
| `type` | `character varying(20)` | NO | — | `CHECK`: `VACCINE`, `DEWORMING` |
| `vaccinated_at` | `date` | NO | — | Ngày thực hiện |
| `next_due_at` | `date` | YES | — | `CHECK (next_due_at IS NULL OR next_due_at >= vaccinated_at)` |
| `image_url` | `text` | YES | — | Ảnh sổ/tem tiêm |
| `source` | `character varying(20)` | NO | `'MANUAL'` | `CHECK`: `MANUAL`, `OCR` |
| `note` | `text` | YES | — | Ghi chú |
| `created_at` | `timestamp with time zone` | NO | `now()` | Ngày tạo |

- **Index:** `idx_pet_vaccinations_pet_date (pet_id, vaccinated_at DESC, id DESC)`.

---

### `reminders`
Lịch nhắc tiêm phòng / tái chủng tự động gửi qua email hoặc thông báo trong ứng dụng.

| Cột | Kiểu dữ liệu | Null | Mặc định | Ràng buộc & Ghi chú |
|---|---|---|---|---|
| `id` | `bigint` | NO | Identity | `PRIMARY KEY` |
| `user_id` | `bigint` | NO | — | `FK -> users(id) ON DELETE CASCADE` |
| `pet_id` | `bigint` | NO | — | `FK -> pets(id) ON DELETE CASCADE` |
| `vaccination_id` | `bigint` | NO | — | `FK -> pet_vaccinations(id) ON DELETE CASCADE` |
| `remind_at` | `timestamp with time zone` | NO | — | Thời điểm dự kiến nhắc |
| `channel` | `character varying(20)` | NO | — | `CHECK`: `EMAIL`, `IN_APP` |
| `status` | `character varying(20)` | NO | — | `CHECK`: `PENDING`, `SENT`, `FAILED`, `CANCELLED` |
| `sent_at` | `timestamp with time zone` | YES | — | Thời điểm đã gửi |
| `error_message` | `text` | YES | — | Lỗi gửi (nếu có) |
| `created_at` | `timestamp with time zone` | NO | `now()` | Ngày tạo |

- **Index:** `idx_reminders_pet_id`, `idx_reminders_vaccination_id`, `idx_reminders_status_remind_at (status, remind_at)`, `uq_reminders_active_schedule UNIQUE (vaccination_id, remind_at, channel) WHERE status IN ('PENDING', 'SENT')`.

---

## 3. Danh mục, Sản phẩm, Tồn kho & Đánh giá (7 bảng)

### `categories`
Danh mục sản phẩm (hỗ trợ cấu trúc cây cha–con qua `parent_id`).

| Cột | Kiểu dữ liệu | Null | Mặc định | Ràng buộc & Ghi chú |
|---|---|---|---|---|
| `id` | `bigint` | NO | Identity | `PRIMARY KEY` |
| `parent_id` | `bigint` | YES | — | `FK -> categories(id) ON DELETE RESTRICT` |
| `name` | `character varying(120)` | NO | — | Tên danh mục |
| `slug` | `character varying(150)` | NO | — | `UNIQUE` |
| `created_at` | `timestamp with time zone` | NO | `now()` | Ngày tạo |

---

### `brands`
Thương hiệu sản phẩm (Royal Canin, SmartHeart, SOS, Mochi...).

| Cột | Kiểu dữ liệu | Null | Mặc định | Ràng buộc & Ghi chú |
|---|---|---|---|---|
| `id` | `bigint` | NO | Identity | `PRIMARY KEY` |
| `name` | `character varying(120)` | NO | — | `UNIQUE` |
| `logo_url` | `text` | YES | — | Logo thương hiệu |
| `created_at` | `timestamp with time zone` | NO | `now()` | Ngày tạo |

---

### `products`
Sản phẩm kinh doanh tại cửa hàng, có gắn nhãn loài/độ tuổi, thẻ thành phần dị ứng và chỉ mục tìm kiếm toàn văn.

| Cột | Kiểu dữ liệu | Null | Mặc định | Ràng buộc & Ghi chú |
|---|---|---|---|---|
| `id` | `bigint` | NO | Identity | `PRIMARY KEY` |
| `category_id` | `bigint` | NO | — | `FK -> categories(id) ON DELETE RESTRICT` |
| `brand_id` | `bigint` | YES | — | `FK -> brands(id) ON DELETE SET NULL` |
| `name` | `character varying(200)` | NO | — | Tên sản phẩm |
| `slug` | `character varying(220)` | NO | — | `UNIQUE` |
| `description` | `text` | YES | — | Mô tả |
| `target_species` | `character varying(20)` | NO | — | `CHECK`: `DOG`, `CAT`, `ALL` |
| `target_age_group` | `character varying(20)` | NO | — | `CHECK`: `PUPPY_KITTEN`, `ADULT`, `SENIOR`, `ALL` |
| `is_consumable` | `boolean` | NO | `true` | Hàng tiêu dùng/thức ăn |
| `allergen_tags` | `text[]` | NO | `'{}'::text[]` | Thẻ thành phần dễ gây dị ứng |
| `ingredients` | `text` | YES | — | Bảng thành phần |
| `status` | `character varying(20)` | NO | `'ACTIVE'` | `CHECK`: `ACTIVE`, `HIDDEN` |
| `deleted_at` | `timestamp with time zone` | YES | — | Xóa mềm |
| `created_at` | `timestamp with time zone` | NO | `now()` | Ngày tạo |

- **Index:** `idx_products_allergen_tags USING gin (allergen_tags)`, `idx_products_search_fts USING gin (to_tsvector('simple', name || ' ' || description))`, `idx_products_brand_active`, `idx_products_category_status`.

---

### `product_images`
Danh sách ảnh của sản phẩm theo thứ tự hiển thị.

| Cột | Kiểu dữ liệu | Null | Mặc định | Ràng buộc & Ghi chú |
|---|---|---|---|---|
| `id` | `bigint` | NO | Identity | `PRIMARY KEY` |
| `product_id` | `bigint` | NO | — | `FK -> products(id) ON DELETE CASCADE` |
| `url` | `text` | NO | — | Đường dẫn ảnh |
| `sort_order` | `integer` | NO | `0` | Thứ tự sắp xếp |

- **Index:** `idx_product_images_product_sort (product_id, sort_order, id)`.

---

### `product_variants`
Biến thể SKU (trọng lượng, hương vị, kích cỡ), giá bán và tồn kho hiện tại có khóa lạc quan `version`.

| Cột | Kiểu dữ liệu | Null | Mặc định | Ràng buộc & Ghi chú |
|---|---|---|---|---|
| `id` | `bigint` | NO | Identity | `PRIMARY KEY` |
| `product_id` | `bigint` | NO | — | `FK -> products(id) ON DELETE CASCADE` |
| `sku` | `character varying(80)` | NO | — | `UNIQUE` |
| `name` | `character varying(120)` | NO | — | Tên phân loại |
| `price` | `bigint` | NO | — | `CHECK (price >= 0)` (VNĐ) |
| `stock_qty` | `integer` | NO | `0` | `CHECK (stock_qty >= 0)` |
| `version` | `integer` | NO | `0` | Version locking |
| `created_at` | `timestamp with time zone` | NO | `now()` | Ngày tạo |

- **Index:** `idx_product_variants_product_id (product_id)`.

---

### `inventory_movements`
Nhật ký xuất/nhập/điều chỉnh/hoàn tồn kho bất biến cho từng SKU.

| Cột | Kiểu dữ liệu | Null | Mặc định | Ràng buộc & Ghi chú |
|---|---|---|---|---|
| `id` | `bigint` | NO | Identity | `PRIMARY KEY` |
| `variant_id` | `bigint` | NO | — | `FK -> product_variants(id) ON DELETE CASCADE` |
| `delta` | `integer` | NO | — | `CHECK (delta <> 0)` (âm = xuất/bán, dương = nhập/hoàn) |
| `reason` | `character varying(20)` | NO | — | `CHECK`: `ORDER`, `CANCEL`, `IMPORT`, `ADJUST` |
| `ref_id` | `bigint` | YES | — | ID đơn hàng tham chiếu (nếu có) |
| `note` | `text` | YES | — | Ghi chú |
| `created_by` | `bigint` | YES | — | `FK -> users(id) ON DELETE SET NULL` |
| `created_at` | `timestamp with time zone` | NO | `now()` | Thời điểm ghi nhận |

- **Index:** `idx_inventory_movements_variant_created (variant_id, created_at DESC)`.

---

### `product_reviews`
Đánh giá sao (1–5 sao) của khách hàng cho từng sản phẩm (mỗi khách 1 đánh giá/sản phẩm) kèm phần phản hồi từ Admin.

| Cột | Kiểu dữ liệu | Null | Mặc định | Ràng buộc & Ghi chú |
|---|---|---|---|---|
| `id` | `bigint` | NO | `nextval('product_reviews_id_seq')` | `PRIMARY KEY` |
| `product_id` | `bigint` | NO | — | `FK -> products(id) ON DELETE CASCADE` |
| `customer_id` | `bigint` | NO | — | `FK -> users(id) ON DELETE CASCADE`; `UNIQUE (product_id, customer_id)` |
| `rating` | `smallint` | NO | — | `CHECK (rating >= 1 AND rating <= 5)` |
| `comment` | `text` | YES | — | Nội dung nhận xét |
| `verified_purchase` | `boolean` | NO | `false` | Đã mua hàng xác thực |
| `created_at` | `timestamp with time zone` | NO | `now()` | Ngày tạo |
| `updated_at` | `timestamp with time zone` | NO | `now()` | Ngày cập nhật |
| `admin_reply` | `text` | YES | — | Nội dung Admin trả lời đánh giá |
| `admin_replied_at` | `timestamp with time zone` | YES | — | Thời điểm Admin phản hồi |
| `admin_replied_by` | `bigint` | YES | — | `FK -> users(id) ON DELETE SET NULL` |

- **Index:** `idx_product_reviews_product_created (product_id, created_at DESC, id DESC)`.

---

## 4. Giỏ hàng, Chi nhánh, Voucher, Đơn hàng & Thanh toán (7 bảng)

### `carts`
Giỏ hàng của từng khách hàng (`1-1` với `users`).

| Cột | Kiểu dữ liệu | Null | Mặc định | Ràng buộc & Ghi chú |
|---|---|---|---|---|
| `id` | `bigint` | NO | Identity | `PRIMARY KEY` |
| `user_id` | `bigint` | NO | — | `UNIQUE`, `FK -> users(id) ON DELETE CASCADE` |
| `created_at` | `timestamp with time zone` | NO | `now()` | Ngày tạo |
| `updated_at` | `timestamp with time zone` | NO | `now()` | Ngày cập nhật |

---

### `cart_items`
Các sản phẩm/biến thể nằm trong giỏ hàng.

| Cột | Kiểu dữ liệu | Null | Mặc định | Ràng buộc & Ghi chú |
|---|---|---|---|---|
| `id` | `bigint` | NO | Identity | `PRIMARY KEY` |
| `cart_id` | `bigint` | NO | — | `FK -> carts(id) ON DELETE CASCADE` |
| `variant_id` | `bigint` | NO | — | `FK -> product_variants(id) ON DELETE CASCADE`; `UNIQUE (cart_id, variant_id)` |
| `quantity` | `integer` | NO | — | `CHECK (quantity > 0)` |
| `created_at` | `timestamp with time zone` | NO | `now()` | Ngày tạo |
| `updated_at` | `timestamp with time zone` | NO | `now()` | Ngày cập nhật |

---

### `store_branches`
Cơ sở chính và các chi nhánh cửa hàng cùng tọa độ GPS để tính khoảng cách giao hàng và điều phối đơn POS/Online.

| Cột | Kiểu dữ liệu | Null | Mặc định | Ràng buộc & Ghi chú |
|---|---|---|---|---|
| `id` | `bigint` | NO | Identity | `PRIMARY KEY` |
| `name` | `character varying(150)` | NO | — | Tên chi nhánh |
| `is_headquarters` | `boolean` | NO | `false` | Duy nhất 1 cơ sở chính (`uq_store_branches_single_hq`) |
| `address` | `character varying(400)` | NO | — | Địa chỉ chi nhánh |
| `phone` | `character varying(30)` | NO | — | Số điện thoại liên hệ |
| `latitude` | `double precision` | NO | — | Vĩ độ |
| `longitude` | `double precision` | NO | — | Kinh độ |
| `is_active` | `boolean` | NO | `true` | Đang hoạt động |
| `created_at` | `timestamp with time zone` | NO | `now()` | Ngày tạo |
| `updated_at` | `timestamp with time zone` | NO | `now()` | Ngày cập nhật |

- **Index:** `uq_store_branches_single_hq UNIQUE (is_headquarters) WHERE is_headquarters = true`.

---

### `vouchers`
Phiếu giảm giá giới hạn số lượng lượt dùng, hỗ trợ 2 nhóm (`ORDER` giảm giá trị đơn và `SHIPPING` miễn/giảm phí vận chuyển) dùng đồng thời.

| Cột | Kiểu dữ liệu | Null | Mặc định | Ràng buộc & Ghi chú |
|---|---|---|---|---|
| `id` | `bigint` | NO | Identity | `PRIMARY KEY` |
| `code` | `character varying(40)` | NO | — | `uq_vouchers_code_upper UNIQUE (UPPER(code))` |
| `name` | `character varying(150)` | NO | — | Tên chương trình |
| `description` | `character varying(500)` | YES | — | Mô tả |
| `voucher_scope` | `character varying(20)` | NO | `'ORDER'` | `CHECK`: `ORDER`, `SHIPPING` |
| `discount_type` | `character varying(20)` | NO | — | `CHECK`: `PERCENT`, `FIXED`, `FREE_SHIP` |
| `discount_value` | `bigint` | NO | — | `CHECK`: `>= 0` với `FREE_SHIP`, `> 0` với `PERCENT`/`FIXED` |
| `max_discount_amount` | `bigint` | YES | — | `CHECK (max_discount_amount IS NULL OR max_discount_amount > 0)` |
| `min_order_amount` | `bigint` | NO | `0` | `CHECK (min_order_amount >= 0)` |
| `usage_limit` | `integer` | NO | — | `CHECK (usage_limit > 0)` |
| `used_count` | `integer` | NO | `0` | `CHECK (used_count >= 0 AND used_count <= usage_limit)` |
| `starts_at` | `timestamp with time zone` | NO | — | Thời điểm bắt đầu hiệu lực |
| `ends_at` | `timestamp with time zone` | NO | — | Thời điểm hết hạn |
| `is_active` | `boolean` | NO | `true` | Đang bật hay tạm ngưng |
| `created_at` | `timestamp with time zone` | NO | `now()` | Ngày tạo |
| `updated_at` | `timestamp with time zone` | NO | `now()` | Ngày cập nhật |

---

### `orders`
Đơn hàng Online & đơn bán tại quầy (POS), lưu snapshot giá tiền, ưu đãi thành viên, 2 voucher (đơn hàng + vận chuyển), chi nhánh xử lý và vị trí giao hàng Shipper theo thời gian thực.

| Cột | Kiểu dữ liệu | Null | Mặc định | Ràng buộc & Ghi chú |
|---|---|---|---|---|
| `id` | `bigint` | NO | Identity | `PRIMARY KEY` |
| `code` | `character varying(40)` | NO | — | `UNIQUE` |
| `user_id` | `bigint` | NO | — | `FK -> users(id) ON DELETE RESTRICT` |
| `status` | `character varying(30)` | NO | — | `CHECK`: `PENDING_PAYMENT`, `CONFIRMED`, `PROCESSING`, `READY_FOR_SHIPPING`, `SHIPPING`, `DELIVERY_FAILED`, `COMPLETED`, `CANCELLED` |
| `subtotal` | `bigint` | NO | — | `CHECK (subtotal >= 0)` |
| `shipping_fee` | `bigint` | NO | — | `CHECK (shipping_fee >= 0)` |
| `discount` | `bigint` | NO | `0` | `CHECK (discount >= 0)` — giảm giá từ voucher `ORDER` |
| `total` | `bigint` | NO | — | `CHECK (total >= 0)` |
| `receiver_name` | `character varying(150)` | NO | — | Tên người nhận |
| `receiver_phone` | `character varying(30)` | NO | — | SĐT người nhận |
| `shipping_address` | `character varying(500)` | NO | — | Địa chỉ giao hàng |
| `payment_method` | `character varying(20)` | NO | — | `CHECK`: `COD`, `PAYOS`, `CASH` |
| `payment_status` | `character varying(20)` | NO | — | `CHECK`: `PENDING`, `PAID`, `FAILED`, `REFUNDED` |
| `note` | `text` | YES | — | Ghi chú |
| `created_at` | `timestamp with time zone` | NO | `now()` | Ngày tạo |
| `updated_at` | `timestamp with time zone` | NO | `now()` | Ngày cập nhật |
| `shipper_id` | `bigint` | YES | — | `FK -> users(id) ON DELETE SET NULL` |
| `shipper_assigned_at` | `timestamp with time zone` | YES | — | Thời điểm shipper nhận đơn |
| `delivered_at` | `timestamp with time zone` | YES | — | Thời điểm giao xong / hoàn tất POS |
| `delivery_failure_reason` | `character varying(500)` | YES | — | Lý do giao thất bại |
| `delivery_failed_at` | `timestamp with time zone` | YES | — | Thời điểm báo giao thất bại |
| `delivery_attempt_count` | `integer` | NO | `0` | `CHECK (delivery_attempt_count >= 0)` |
| `branch_id` | `bigint` | YES | — | `FK -> store_branches(id) ON DELETE SET NULL` |
| `shipping_distance_km` | `double precision` | YES | — | Khoảng cách tới chi nhánh (km) |
| `shipping_lat` | `double precision` | YES | — | Vĩ độ điểm nhận hàng |
| `shipping_lng` | `double precision` | YES | — | Kinh độ điểm nhận hàng |
| `shipper_lat` | `double precision` | YES | — | Vĩ độ trực tiếp của Shipper |
| `shipper_lng` | `double precision` | YES | — | Kinh độ trực tiếp của Shipper |
| `shipper_location_updated_at` | `timestamp with time zone` | YES | — | Thời điểm cập nhật GPS Shipper |
| `voucher_id` | `bigint` | YES | — | `FK -> vouchers(id) ON DELETE SET NULL` (voucher đơn hàng) |
| `voucher_code` | `character varying(40)` | YES | — | Snapshot mã voucher đơn hàng |
| `order_channel` | `character varying(20)` | NO | `'ONLINE'` | `CHECK`: `ONLINE`, `POS` |
| `member_discount` | `bigint` | NO | `0` | `CHECK (member_discount >= 0)` — giảm theo hạng thành viên |
| `member_tier` | `character varying(20)` | YES | — | Hạng thành viên áp dụng lúc tạo đơn |
| `created_by_staff_id` | `bigint` | YES | — | `FK -> users(id) ON DELETE SET NULL` (nhân viên tạo đơn POS) |
| `shipping_voucher_id` | `bigint` | YES | — | `FK -> vouchers(id) ON DELETE SET NULL` (voucher vận chuyển) |
| `shipping_voucher_code` | `character varying(40)` | YES | — | Snapshot mã voucher vận chuyển |
| `shipping_discount` | `bigint` | NO | `0` | `CHECK (shipping_discount >= 0)` — tiền giảm phí vận chuyển |
| `shipper_current_road` | `character varying(255)` | YES | — | Tên đường hiện tại tài xế đang đi qua |

- **Index:** `idx_orders_status_created`, `idx_orders_user_created`, `idx_orders_ready_for_shipping`, `idx_orders_shipper_status_created`.

---

### `order_items`
Chi tiết từng dòng sản phẩm trong đơn hàng (snapshot tên, SKU, đơn giá tại thời điểm đặt).

| Cột | Kiểu dữ liệu | Null | Mặc định | Ràng buộc & Ghi chú |
|---|---|---|---|---|
| `id` | `bigint` | NO | Identity | `PRIMARY KEY` |
| `order_id` | `bigint` | NO | — | `FK -> orders(id) ON DELETE CASCADE` |
| `variant_id` | `bigint` | NO | — | `FK -> product_variants(id) ON DELETE RESTRICT` |
| `product_name` | `character varying(200)` | NO | — | Snapshot tên sản phẩm |
| `variant_name` | `character varying(120)` | NO | — | Snapshot phân loại |
| `sku` | `character varying(80)` | NO | — | Snapshot SKU |
| `unit_price` | `bigint` | NO | — | `CHECK (unit_price >= 0)` |
| `quantity` | `integer` | NO | — | `CHECK (quantity > 0)` |

- **Index:** `idx_order_items_order_id (order_id)`.

---

### `payments`
Lịch sử giao dịch thanh toán và hoàn tiền (PayOS VietQR, COD, Tiền mặt tại quầy) cho cả `orders` và `bookings`.

| Cột | Kiểu dữ liệu | Null | Mặc định | Ràng buộc & Ghi chú |
|---|---|---|---|---|
| `id` | `bigint` | NO | Identity | `PRIMARY KEY` |
| `order_id` | `bigint` | YES | — | `FK -> orders(id) ON DELETE RESTRICT`; `CHECK ((order_id IS NOT NULL) <> (booking_id IS NOT NULL))` |
| `booking_id` | `bigint` | YES | — | `FK -> bookings(id) ON DELETE RESTRICT` |
| `payment_type` | `character varying(30)` | NO | — | `CHECK`: `ORDER_FULL`, `BOOKING_DEPOSIT`, `BOOKING_BALANCE` |
| `provider` | `character varying(20)` | NO | — | `CHECK`: `PAYOS`, `COD`, `CASH` |
| `txn_ref` | `character varying(64)` | NO | — | `UNIQUE` |
| `amount` | `bigint` | NO | — | `CHECK (amount > 0)` |
| `status` | `character varying(20)` | NO | — | `CHECK`: `PENDING`, `SUCCESS`, `FAILED`, `REFUND_PENDING`, `REFUNDED` |
| `raw_response` | `jsonb` | YES | — | Dữ liệu webhook/đối soát PayOS |
| `paid_at` | `timestamp with time zone` | YES | — | Thời điểm thanh toán thành công |
| `created_at` | `timestamp with time zone` | NO | `now()` | Ngày tạo |
| `refund_bank_code` | `character varying(32)` | YES | — | Mã BIN ngân hàng hoàn tiền (VietQR) |
| `refund_bank_name` | `character varying(120)` | YES | — | Tên ngân hàng hoàn tiền |
| `refund_account_number` | `character varying(40)` | YES | — | Số tài khoản nhận hoàn tiền |
| `refund_account_name` | `character varying(120)` | YES | — | Tên chủ tài khoản |
| `refund_submitted_at` | `timestamp with time zone` | YES | — | Thời điểm khách gửi STK |
| `refunded_at` | `timestamp with time zone` | YES | — | Thời điểm Admin xác nhận đã hoàn tiền |

- **Index:** `idx_payments_order_id`, `idx_payments_booking_id`, `idx_payments_paid_status_type (status, paid_at) WHERE paid_at IS NOT NULL`.

---

## 5. Dịch vụ Spa / Grooming / Hotel & Đặt lịch (5 bảng)

### `services`
Danh mục dịch vụ chăm sóc thú cưng (`SPA`, `GROOMING`, `HOTEL`).

| Cột | Kiểu dữ liệu | Null | Mặc định | Ràng buộc & Ghi chú |
|---|---|---|---|---|
| `id` | `bigint` | NO | Identity | `PRIMARY KEY` |
| `name` | `character varying(150)` | NO | — | Tên dịch vụ |
| `type` | `character varying(20)` | NO | — | `CHECK`: `SPA`, `GROOMING`, `HOTEL` |
| `description` | `text` | YES | — | Mô tả |
| `is_active` | `boolean` | NO | `true` | Đang mở đặt lịch |
| `created_at` | `timestamp with time zone` | NO | `now()` | Ngày tạo |

---

### `service_price_rules`
Bảng giá và thời lượng thực hiện dịch vụ theo loài và khoảng cân nặng thú cưng.

| Cột | Kiểu dữ liệu | Null | Mặc định | Ràng buộc & Ghi chú |
|---|---|---|---|---|
| `id` | `bigint` | NO | Identity | `PRIMARY KEY` |
| `service_id` | `bigint` | NO | — | `FK -> services(id) ON DELETE CASCADE` |
| `species` | `character varying(20)` | NO | — | `CHECK`: `DOG`, `CAT`, `ALL` |
| `min_weight_kg` | `numeric(5,2)` | NO | — | `CHECK (min_weight_kg >= 0)` |
| `max_weight_kg` | `numeric(5,2)` | NO | — | `CHECK (max_weight_kg >= min_weight_kg)` |
| `price` | `bigint` | NO | — | `CHECK (price >= 0)` |
| `duration_minutes` | `integer` | NO | — | `CHECK (duration_minutes > 0)` |

- **Index:** `idx_service_price_rules_service (service_id)`.

---

### `staff_shifts`
Lịch ca làm việc cố định theo ngày trong tuần của từng `GROOMER`.

| Cột | Kiểu dữ liệu | Null | Mặc định | Ràng buộc & Ghi chú |
|---|---|---|---|---|
| `id` | `bigint` | NO | Identity | `PRIMARY KEY` |
| `staff_id` | `bigint` | NO | — | `FK -> users(id) ON DELETE CASCADE`; `UNIQUE (staff_id, day_of_week)` |
| `day_of_week` | `smallint` | NO | — | `CHECK (day_of_week BETWEEN 1 AND 7)` (1 = Thứ 2 … 7 = CN) |
| `start_time` | `time without time zone` | NO | — | Giờ bắt đầu ca |
| `end_time` | `time without time zone` | NO | — | `CHECK (end_time > start_time)` |

- **Index:** `idx_staff_shifts_day_staff (day_of_week, staff_id)`.

---

### `bookings`
Lịch đặt dịch vụ Spa/Grooming/Hotel, có khóa chống trùng khung giờ theo Groomer bằng PostgreSQL `EXCLUDE USING gist` và hỗ trợ giảm giá thành viên.

| Cột | Kiểu dữ liệu | Null | Mặc định | Ràng buộc & Ghi chú |
|---|---|---|---|---|
| `id` | `bigint` | NO | Identity | `PRIMARY KEY` |
| `code` | `character varying(40)` | NO | — | `UNIQUE` |
| `customer_id` | `bigint` | NO | — | `FK -> users(id) ON DELETE RESTRICT` |
| `pet_id` | `bigint` | NO | — | `FK -> pets(id) ON DELETE RESTRICT` |
| `service_id` | `bigint` | NO | — | `FK -> services(id) ON DELETE RESTRICT` |
| `groomer_id` | `bigint` | NO | — | `FK -> users(id) ON DELETE RESTRICT` |
| `start_time` | `timestamp with time zone` | NO | — | Giờ bắt đầu |
| `end_time` | `timestamp with time zone` | NO | — | `CHECK (end_time > start_time)` |
| `status` | `character varying(30)` | NO | — | `CHECK`: `PENDING_DEPOSIT`, `CONFIRMED`, `CHECKED_IN`, `IN_PROGRESS`, `COMPLETED`, `CANCELLED`, `EXPIRED`, `NO_SHOW` |
| `total_amount` | `bigint` | NO | — | `CHECK (total_amount >= 0)` |
| `deposit_amount` | `bigint` | NO | — | `CHECK (deposit_amount >= 0 AND deposit_amount <= total_amount)` (30%) |
| `hold_expires_at` | `timestamp with time zone` | NO | — | Hạn giữ chỗ thanh toán cọc 15 phút |
| `note` | `text` | YES | — | Ghi chú cho Groomer |
| `version` | `integer` | NO | `0` | Version locking |
| `created_at` | `timestamp with time zone` | NO | `now()` | Ngày tạo |
| `updated_at` | `timestamp with time zone` | NO | `now()` | Ngày cập nhật |
| `original_amount` | `bigint` | YES | — | Giá gốc trước ưu đãi thành viên |
| `member_discount` | `bigint` | NO | `0` | `CHECK (member_discount >= 0)` |
| `member_tier` | `character varying(20)` | YES | — | Hạng thành viên áp dụng |

- **Ràng buộc chống trùng lịch:** `no_overlap_per_groomer EXCLUDE USING gist (groomer_id WITH =, tstzrange(start_time, end_time, '[)') WITH &&) WHERE (status IN ('PENDING_DEPOSIT', 'CONFIRMED', 'CHECKED_IN', 'IN_PROGRESS'))`.
- **Index:** `idx_bookings_groomer_start`, `idx_bookings_customer_start`, `idx_bookings_status_hold`.

---

### `booking_progress`
Nhật ký cập nhật các bước chăm sóc thú cưng theo thời gian thực của Groomer.

| Cột | Kiểu dữ liệu | Null | Mặc định | Ràng buộc & Ghi chú |
|---|---|---|---|---|
| `id` | `bigint` | NO | Identity | `PRIMARY KEY` |
| `booking_id` | `bigint` | NO | — | `FK -> bookings(id) ON DELETE CASCADE` |
| `step` | `character varying(30)` | NO | — | `CHECK`: `CHECKED_IN`, `BATHING`, `DRYING`, `TRIMMING`, `DONE` |
| `note` | `text` | YES | — | Ghi chú của Groomer |
| `media_url` | `text` | YES | — | Ảnh minh họa sau bước chăm sóc |
| `updated_by` | `bigint` | YES | — | `FK -> users(id) ON DELETE SET NULL` |
| `created_at` | `timestamp with time zone` | NO | `now()` | Thời điểm cập nhật |

- **Index:** `idx_booking_progress_booking_created (booking_id, created_at, id)`.

---

## 6. Thông báo, CSKH & Cấu hình giao diện (4 bảng)

### `notifications`
Hộp thư thông báo trong ứng dụng (cập nhật realtime qua WebSocket STOMP).

| Cột | Kiểu dữ liệu | Null | Mặc định | Ràng buộc & Ghi chú |
|---|---|---|---|---|
| `id` | `bigint` | NO | Identity | `PRIMARY KEY` |
| `user_id` | `bigint` | NO | — | `FK -> users(id) ON DELETE CASCADE` |
| `type` | `character varying(20)` | NO | — | `CHECK`: `ORDER`, `BOOKING`, `PROGRESS`, `REMINDER` |
| `title` | `character varying(200)` | NO | — | Tiêu đề thông báo |
| `content` | `text` | NO | — | Nội dung |
| `link` | `character varying(255)` | YES | — | Đường dẫn điều hướng trong web |
| `is_read` | `boolean` | NO | `false` | Đã đọc hay chưa |
| `created_at` | `timestamp with time zone` | NO | `now()` | Thời điểm tạo |

- **Index:** `idx_notifications_user_unread_created (user_id, is_read, created_at DESC, id DESC)`.

---

### `support_tickets`
Phiếu phản ánh / khiếu nại từ khách hàng gửi qua nút CSKH tới Admin.

| Cột | Kiểu dữ liệu | Null | Mặc định | Ràng buộc & Ghi chú |
|---|---|---|---|---|
| `id` | `bigint` | NO | Identity | `PRIMARY KEY` |
| `code` | `character varying(40)` | NO | — | `UNIQUE` |
| `customer_id` | `bigint` | NO | — | `FK -> users(id) ON DELETE CASCADE` |
| `subject` | `character varying(200)` | NO | — | Chủ đề hỗ trợ |
| `status` | `character varying(20)` | NO | — | `CHECK`: `OPEN`, `ANSWERED`, `CLOSED` |
| `unread_by_customer` | `boolean` | NO | `false` | Khách chưa đọc phản hồi mới |
| `unread_by_admin` | `boolean` | NO | `true` | Admin chưa đọc tin mới |
| `last_message_at` | `timestamp with time zone` | NO | `now()` | Thời điểm tin nhắn cuối |
| `created_at` | `timestamp with time zone` | NO | `now()` | Ngày tạo |
| `updated_at` | `timestamp with time zone` | NO | `now()` | Ngày cập nhật |

- **Index:** `idx_support_tickets_admin_queue (unread_by_admin, status, last_message_at DESC)`, `idx_support_tickets_customer_last (customer_id, last_message_at DESC, id DESC)`.

---

### `support_messages`
Các tin nhắn trao đổi qua lại giữa khách hàng và Admin trong mỗi `support_tickets`.

| Cột | Kiểu dữ liệu | Null | Mặc định | Ràng buộc & Ghi chú |
|---|---|---|---|---|
| `id` | `bigint` | NO | Identity | `PRIMARY KEY` |
| `ticket_id` | `bigint` | NO | — | `FK -> support_tickets(id) ON DELETE CASCADE` |
| `sender_id` | `bigint` | NO | — | `FK -> users(id) ON DELETE RESTRICT` |
| `sender_role` | `character varying(20)` | NO | — | Vai trò người gửi (`CUSTOMER` / `ADMIN`) |
| `content` | `text` | NO | — | Nội dung tin nhắn |
| `created_at` | `timestamp with time zone` | NO | `now()` | Thời điểm gửi |

- **Index:** `idx_support_messages_ticket (ticket_id, created_at, id)`.

---

### `site_settings`
Lưu cấu hình giao diện theo mùa toàn hệ thống (`site_theme`: `default`, `christmas`, `new_year`).

| Cột | Kiểu dữ liệu | Null | Mặc định | Ràng buộc & Ghi chú |
|---|---|---|---|---|
| `setting_key` | `character varying(64)` | NO | — | `PRIMARY KEY` |
| `setting_value` | `character varying(120)` | NO | — | Giá trị cấu hình |
| `updated_at` | `timestamp with time zone` | NO | `now()` | Thời điểm cập nhật |
| `updated_by` | `bigint` | YES | — | `FK -> users(id) ON DELETE SET NULL` |

---

## 7. Quản lý phiên bản schema Flyway (1 bảng)

### `flyway_schema_history`
Bảng nội bộ do Flyway tự tạo và quản lý lịch sử áp dụng các bản migration (`V1` → `V24`).

| Cột | Kiểu dữ liệu | Null | Mặc định | Ràng buộc & Ghi chú |
|---|---|---|---|---|
| `installed_rank` | `integer` | NO | — | `PRIMARY KEY` — thứ tự chạy migration |
| `version` | `character varying(50)` | YES | — | Số phiên bản (`1` .. `24`) |
| `description` | `character varying(200)` | NO | — | Mô tả migration |
| `type` | `character varying(20)` | NO | — | Loại (`SQL`) |
| `script` | `character varying(1000)` | NO | — | Tên file `Vxx__*.sql` |
| `checksum` | `integer` | YES | — | Checksum kiểm tra toàn vẹn |
| `installed_by` | `character varying(100)` | NO | — | DB user thực thi |
| `installed_on` | `timestamp without time zone` | NO | `now()` | Thời điểm chạy |
| `execution_time` | `integer` | NO | — | Thời gian thực thi (ms) |
| `success` | `boolean` | NO | — | Trạng thái thành công (`t`/`f`), có index `flyway_schema_history_s_idx` |
