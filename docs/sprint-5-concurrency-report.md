# Sprint 5 — Báo Cáo Kiểm Chứng Chống Trùng Lịch GiST Đồng Thời (50 Requests)

## 1. Mục tiêu
Chứng minh cơ chế chống trùng lịch Spa/Grooming/Hotel của **Mochi Pet** bằng PostgreSQL 16 GiST Exclusion Constraint (`no_overlap_per_groomer`, SQLState `23P01`) dưới tải đồng thời 50 luồng vào cùng một `groomerId` và cùng một khung giờ.

## 2. Cơ chế bảo vệ được kiểm chứng
- **Ràng buộc PostgreSQL (`V8__init_booking_and_service_tables.sql`):**
  ```sql
  ALTER TABLE bookings
      ADD CONSTRAINT no_overlap_per_groomer
      EXCLUDE USING gist (
          groomer_id WITH =,
          tstzrange(start_time, end_time, '[)') WITH &&
      )
      WHERE (status IN ('PENDING_DEPOSIT', 'CONFIRMED', 'CHECKED_IN', 'IN_PROGRESS'));
  ```
- **Chống deadlock GiST ở tầng ứng dụng (`BookingService`):**
  - Mỗi giao dịch ghi lịch giữ `pg_advisory_xact_lock` theo `groomer_id` để tuần tự hóa thao tác ghi cùng groomer, loại bỏ deadlock `40P01` (`ShareLock` chéo trong kiểm tra GiST khi nhiều luồng chèn đồng thời).
  - Sau khi giữ khóa tư vấn giao dịch, lệnh `INSERT INTO bookings` vẫn đi trực tiếp qua PostgreSQL GiST `no_overlap_per_groomer`, phát sinh SQLState `23P01` khi trùng khoảng thời gian và được dịch thành `409 Conflict` (`SLOT_TAKEN`) trong `AppException`.

## 3. Kịch bản & Môi trường thực thi
- **Test class:** `com.petcare.booking.BookingConcurrencyIntegrationTest`
- **Cơ sở dữ liệu:** Testcontainers `pgvector/pgvector:pg16` (PostgreSQL 16 + `btree_gist`)
- **Lệnh kiểm thử:** `JAVA_HOME=/Users/trongtri/Library/Java/JavaVirtualMachines/temurin-21.0.11/Contents/Home mvn -B test`
- **Thiết lập:** 50 khách hàng (`CUSTOMER`) và 50 thú cưng riêng biệt đồng loạt gửi `POST /api/v1/bookings` qua `MockMvc` bằng `ExecutorService(50)` + `CountDownLatch`, nhắm tới **cùng 1 groomer** và **cùng khung giờ 60 phút** (`10:00–11:00 Asia/Ho_Chi_Minh`).

## 4. Kết quả quan sát thực tế
| Chỉ số | Giá trị quan sát | Kỳ vọng |
|---|---:|---:|
| Tổng số request đồng thời | `50` | `50` |
| HTTP `201 Created` (đặt lịch thành công) | `1` | `1` |
| HTTP `409 Conflict` (`error.code = SLOT_TAKEN`, SQLState `23P01`) | `49` | `49` |
| Lỗi `5xx` / lỗi không mong muốn | `0` | `0` |
| Số bản ghi active trong bảng `bookings` (`groomer_id` mục tiêu) | `1` | `1` |
| Thời gian xử lý đợt 50 luồng (`elapsed_ms`) | `244 ms` | `< 30000 ms` |
| Tổng kết quả suite Maven (`mvn -B test`) | `114 passed, 0 failed, 0 errors, 0 skipped` | `100% pass` |

## 5. Kết luận
Ràng buộc `no_overlap_per_groomer` trên PostgreSQL 16 kết hợp xử lý transaction sạch trong `BookingService` đảm bảo chỉ **duy nhất 1** booking được tạo khi 50 request cạnh tranh cùng một groomer và cùng khung giờ; 49 request còn lại đều nhận phản hồi chuẩn hóa `409 SLOT_TAKEN` mà không phát sinh lỗi `500` hay dữ liệu chồng lấn trong DB.
