# Kịch bản kiểm thử Admin: Danh mục, Thương hiệu, Sản phẩm & Tồn kho (Mochi Pet)

Tài liệu này dùng để kiểm thử thủ công (E2E) các chức năng quản trị **Danh mục**, **Thương hiệu**, **Sản phẩm (Biến thể SKU + Ảnh Cloudinary)** và **Tồn kho (Nhập kho / Điều chỉnh / Nhật ký kho)** trên hệ thống **Mochi Pet** bắt đầu từ database trống.

---

## 0. Điều kiện chuẩn bị & Tài khoản test

- **Docker, Backend, Frontend** đang chạy:
  - Frontend: <http://localhost:5173>
  - Backend: <http://localhost:8080>
  - Swagger UI (dùng cho các case API bổ sung chưa có nút trên UI): <http://localhost:8080/swagger-ui.html>
- **Tài khoản Admin mặc định** (khi chạy DB trống):
  - Email: `admin@petcare.local`
  - Mật khẩu: `Admin@123456`
- **Các màn hình kiểm thử chính**:
  - Quản lý danh mục, thương hiệu & sản phẩm: <http://localhost:5173/admin/catalog>
  - Quản lý tồn kho & nhật ký kho: <http://localhost:5173/admin/inventory>
  - Cửa hàng khách hàng (đối chiếu hiển thị): <http://localhost:5173/products>

### Bước khởi động (Pre-condition)
1. Mở <http://localhost:5173/login>, đăng nhập bằng `admin@petcare.local` / `Admin@123456`.
2. Truy cập `/admin/catalog` và `/admin/inventory`.
   - **Kỳ vọng:** Danh sách sản phẩm trống, danh sách tồn kho trống (`0` bản ghi), không báo lỗi server (`500`).

---

## 1. Kịch bản kiểm thử Danh mục (`/admin/catalog` & API)

> **Lưu ý giao diện:** Trang `/admin/catalog` hiện có form **Tạo nhanh danh mục** (trong mục `Danh mục & Thương hiệu`). Các thao tác **Sửa** và **Xóa** danh mục đã có sẵn ở Backend API (`PUT`/`DELETE /api/v1/admin/categories/{id}`) nhưng chưa có nút riêng trên UI nên kiểm thử bổ sung qua Swagger UI / Postman / `curl`.

| Mã TC | Tên kịch bản | Các bước thực hiện | Kết quả mong đợi |
|---|---|---|---|
| **TC-CAT-01** | Tạo danh mục gốc hợp lệ (UI) | 1. Tại `/admin/catalog`, bấm nút **Danh mục & Thương hiệu**.<br>2. Tại khối **Tạo nhanh danh mục**, nhập Tên: `Thức ăn hạt`.<br>3. Quan sát ô Slug tự động sinh (`thuc-an-hat`).<br>4. Để dropdown cha ở `Danh mục gốc (không có cha)`.<br>5. Bấm **Lưu danh mục**. | - Hiển thị thông báo thành công màu xanh.<br>- Ô nhập được reset.<br>- Dropdown danh mục cha và form tạo sản phẩm cập nhật ngay `Thức ăn hạt`. |
| **TC-CAT-02** | Tạo danh mục con (`parentId`) (UI) | 1. Nhập Tên danh mục: `Hạt cho chó`.<br>2. Kiểm tra Slug: `hat-cho-cho`.<br>3. Chọn danh mục cha: `Thức ăn hạt`.<br>4. Bấm **Lưu danh mục**. | - Tạo thành công.<br>- Trong dropdown danh mục hiển thị dạng phân cấp (con của `Thức ăn hạt`).<br>- API `GET /api/v1/categories` trả về danh mục con nằm trong `children` của `Thức ăn hạt`. |
| **TC-CAT-03** | Tạo danh mục trùng `slug` (UI) | 1. Nhập Tên: `Thức ăn khô`, sửa tay Slug thành `thuc-an-hat` (trùng TC-CAT-01).<br>2. Bấm **Lưu danh mục**. | - Hệ thống chặn lưu (HTTP `409`).<br>- Hiển thị thông báo lỗi tiếng Việt: `Đường dẫn (slug) danh mục đã tồn tại`. |
| **TC-CAT-04** | Kiểm tra ràng buộc trống dữ liệu danh mục (UI/API) | 1. Để trống Tên hoặc Slug và gửi form (hoặc gọi `POST /api/v1/admin/categories` với `name: ""` hoặc `slug: ""`). | - Trình duyệt chặn submit nếu dùng UI; trên API trả HTTP `400` với thông báo `Tên danh mục không được để trống` / `Đường dẫn (slug) danh mục không được để trống`. |
| **TC-CAT-05** | Sửa danh mục & chống vòng lặp cha-con (API/Swagger) | 1. Tạo thêm danh mục `Hạt cho mèo` để test.<br>2. Gọi `PUT /api/v1/admin/categories/{id_cha}` với `parentId` trỏ về chính `{id_cha}`.<br>3. Tiếp tục gọi `PUT /api/v1/admin/categories/{id_ThucAnHat}` với `parentId = {id_HatChoCho}` (con làm cha của cha). | - Tự trỏ chính mình: HTTP `400` — `Danh mục không thể là danh mục cha của chính nó`.<br>- Tạo vòng lặp cha-con: HTTP `400` — `Cấu trúc danh mục cha-con không được tạo vòng lặp`.<br>- Đổi tên/slug hợp lệ: HTTP `200`, cập nhật thành công. |
| **TC-CAT-06** | Xóa danh mục còn danh mục con hoặc còn sản phẩm (API/Swagger) | 1. Gọi `DELETE /api/v1/admin/categories/{id_ThucAnHat}` khi vẫn còn `Hạt cho chó`.<br>2. Sau khi gắn 1 sản phẩm vào `Hạt cho chó`, gọi `DELETE /api/v1/admin/categories/{id_HatChoCho}`.<br>3. Tạo 1 danh mục rỗng (`Thử nghiệm Xóa`), không có con/sản phẩm, rồi gọi `DELETE`. | - Còn danh mục con: HTTP `409` — `Không thể xóa danh mục đang có danh mục con`.<br>- Còn sản phẩm: HTTP `409` — `Không thể xóa danh mục đang có sản phẩm`.<br>- Danh mục rỗng: HTTP `200`, xóa thành công. |

---

## 2. Kịch bản kiểm thử Thương hiệu (`/admin/catalog` & API)

> **Lưu ý giao diện:** Trang `/admin/catalog` hỗ trợ **Tạo nhanh thương hiệu** (tên thương hiệu). Cập nhật thương hiệu và `logoUrl` (`PUT /api/v1/admin/brands/{id}`) kiểm thử qua Swagger UI / API.

| Mã TC | Tên kịch bản | Các bước thực hiện | Kết quả mong đợi |
|---|---|---|---|
| **TC-BRD-01** | Tạo thương hiệu mới hợp lệ (UI) | 1. Mở khối **Danh mục & Thương hiệu** trên `/admin/catalog`.<br>2. Tại **Tạo nhanh thương hiệu**, nhập: `Royal Canin`.<br>3. Bấm **Lưu thương hiệu**. | - Thông báo thành công.<br>- `Royal Canin` xuất hiện trong dropdown Thương hiệu của form **Thêm sản phẩm** và bộ lọc ở `/products`. |
| **TC-BRD-02** | Tạo thương hiệu trùng tên không phân biệt hoa/thường (UI) | 1. Nhập `royal canin` (chữ thường) vào ô **Tạo nhanh thương hiệu**.<br>2. Bấm **Lưu thương hiệu**. | - Hệ thống chặn tạo trùng (HTTP `409`).<br>- Hiển thị lỗi tiếng Việt: `Tên thương hiệu đã tồn tại`. |
| **TC-BRD-03** | Tạo/Cập nhật thương hiệu với `logoUrl` hợp lệ & không hợp lệ (API/Swagger) | 1. Gọi `PUT /api/v1/admin/brands/{id}` với `logoUrl: "ftp://bad-url"` hoặc chuỗi không phải URL `http/https`.<br>2. Gọi lại với `logoUrl: "https://example.com/logo.png"` (hoặc bỏ trống/`null`). | - URL sai định dạng: HTTP `400` (lỗi validate `URL logo`).<br>- URL `https://...` hợp lệ hoặc `null`: HTTP `200`, cập nhật thành công. |

---

## 3. Kịch bản kiểm thử Quản lý Sản phẩm, Biến thể SKU & Ảnh (`/admin/catalog`)

### 3.1. Tạo, Sửa, Lọc, Ẩn/Hiện & Xóa Sản phẩm

| Mã TC | Tên kịch bản | Các bước thực hiện | Kết quả mong đợi |
|---|---|---|---|
| **TC-PRD-01** | Tạo sản phẩm mới thành công (UI) | 1. Bấm **Thêm sản phẩm**.<br>2. Nhập Tên: `Hạt Royal Canin Poodle Adult` (kiểm tra Slug tự sinh `hat-royal-canin-poodle-adult`).<br>3. Chọn Danh mục: `Hạt cho chó`, Thương hiệu: `Royal Canin`.<br>4. Chọn Loài: `Chó (DOG)`, Độ tuổi: `Trưởng thành (ADULT)`, tích chọn sản phẩm tiêu dùng/thức ăn (`isConsumable`).<br>5. Chọn tag dị ứng (VD: `Thịt gà`, `Ngũ cốc`).<br>6. Nhập Thành phần & Mô tả, để trạng thái `Đang bán (ACTIVE)`.<br>7. Bấm lưu sản phẩm. | - Sản phẩm xuất hiện ở đầu/trong danh sách `/admin/catalog` với badge `ACTIVE`.<br>- Giá hiển thị tạm thời chưa có biến thể / `Liên hệ` cho đến khi thêm SKU.<br>- Trang `/products` (nếu đã có hoặc kiểm tra trang chi tiết `/products/hat-royal-canin-poodle-adult`) truy cập được. |
| **TC-PRD-02** | Chặn trùng `slug` sản phẩm (UI) | 1. Bấm **Thêm sản phẩm**.<br>2. Nhập tên khác nhưng sửa Slug thành `hat-royal-canin-poodle-adult`.<br>3. Lưu sản phẩm. | - HTTP `409`.<br>- Hiện thông báo lỗi tiếng Việt: `Đường dẫn (slug) sản phẩm đã tồn tại`. |
| **TC-PRD-03** | Chỉnh sửa thông tin sản phẩm (UI) | 1. Tại dòng sản phẩm vừa tạo, bấm **Chỉnh sửa**.<br>2. Đổi tên, cập nhật mô tả, thêm/bớt `allergenTags` (VD: bỏ `Ngũ cốc`, thêm `Đậu nành`).<br>3. Lưu cập nhật. | - Danh sách cập nhật đúng tên và các tag dị ứng mới.<br>- Mở trang chi tiết sản phẩm của khách hàng thấy thông tin và tag dị ứng mới khớp 100%. |
| **TC-PRD-04** | Lọc theo trạng thái & tìm kiếm từ khóa (UI) | 1. Tạo thêm 1 sản phẩm thứ 2 với trạng thái `HIDDEN` (VD: `Pate Mèo Giáng Sinh`).<br>2. Tại thanh tìm kiếm ở `/admin/catalog`, nhập `Poodle`.<br>3. Thử lọc trạng thái `ACTIVE` rồi chuyển sang `HIDDEN`. | - Tìm `Poodle` chỉ trả sản phẩm khớp từ khóa.<br>- Lọc `ACTIVE` chỉ hiện sản phẩm đang bán; lọc `HIDDEN` chỉ hiện `Pate Mèo Giáng Sinh`. |
| **TC-PRD-05** | Đổi trạng thái Ẩn / Hiển thị sản phẩm (UI) | 1. Ở sản phẩm `Hạt Royal Canin Poodle Adult` (`ACTIVE`), bấm nút **Ẩn sản phẩm**.<br>2. Mở <http://localhost:5173/products> kiểm tra.<br>3. Quay lại `/admin/catalog`, bấm **Hiển thị** để bật lại `ACTIVE`. | - Khi `HIDDEN`: sản phẩm biến mất khỏi trang mua sắm `/products`, truy cập trực tiếp `/products/{slug}` trả lỗi không tìm thấy.<br>- Khi bật lại `ACTIVE`: hiển thị bình thường ở `/products`. |
| **TC-PRD-06** | Xóa mềm sản phẩm — bước xác nhận & ẩn khỏi kho (UI) | 1. Tạo 1 sản phẩm nháp (`Sản phẩm Test Xóa`) kèm 1 biến thể `SKU-DEL-01`.<br>2. Trên dòng sản phẩm đó, bấm **Xóa sản phẩm** -> hiện nút xác nhận 2 bước, bấm xác nhận xóa.<br>3. Kiểm tra `/admin/catalog`, `/products` và `/admin/inventory`. | - Sản phẩm biến mất khỏi `/admin/catalog` và `/products`.<br>- Biến thể `SKU-DEL-01` không còn hiện trong danh sách `/admin/inventory`. |

### 3.2. Quản lý Biến thể SKU & Hình ảnh Cloudinary (`Biến thể & Ảnh`)

| Mã TC | Tên kịch bản | Các bước thực hiện | Kết quả mong đợi |
|---|---|---|---|
| **TC-VAR-01** | Thêm biến thể SKU có tồn kho ban đầu > 0 (UI) | 1. Trên sản phẩm `Hạt Royal Canin Poodle Adult`, bấm **Biến thể & Ảnh**.<br>2. Tại **Thêm biến thể mới**, nhập:<br>   - Mã SKU: `RC-POODLE-1500G`<br>   - Tên phân loại: `Túi 1.5kg`<br>   - Giá bán: `320000`<br>   - Tồn kho ban đầu: `10`<br>3. Bấm **Thêm biến thể**. | - Biến thể `RC-POODLE-1500G` hiện trong danh sách với giá `320.000 ₫`, tồn `10`.<br>- Sang `/admin/inventory` xem nhật ký kho của `RC-POODLE-1500G`: tự động có 1 dòng `Nhập kho (IMPORT)` với `delta = +10` và ghi chú `"Initial stock on variant creation"`. |
| **TC-VAR-02** | Thêm biến thể trùng mã SKU (UI) | 1. Nhập tiếp 1 biến thể mới (trên cùng sản phẩm hoặc sản phẩm khác) có Mã SKU trùng `RC-POODLE-1500G`.<br>2. Bấm **Thêm biến thể**. | - Hệ thống chặn lưu (HTTP `409`).<br>- Hiển thị lỗi tiếng Việt: `Mã SKU phân loại đã tồn tại`. |
| **TC-VAR-03** | Cập nhật tên, SKU và giá biến thể (UI) | 1. Tại biến thể `RC-POODLE-1500G`, bấm nút sửa.<br>2. Đổi Giá bán thành `350000`, Tên phân loại thành `Túi 1.5kg (New)`.<br>3. Lưu cập nhật. | - Giá bán cập nhật thành `350.000 ₫`.<br>- Lưu ý: Form sửa biến thể không cho sửa trực tiếp số lượng tồn kho (muốn đổi tồn kho phải qua `/admin/inventory` để ghi nhật ký kiểm toán). |
| **TC-IMG-01** | Upload ảnh sản phẩm lên Cloudinary (UI) | 1. Trong panel **Hình ảnh sản phẩm**, nhập Thứ tự `0`.<br>2. Bấm **Tải ảnh sản phẩm lên Cloudinary**, chọn ảnh `.jpg`/`.png`/`.webp` dưới 5MB từ máy.<br>3. Thêm tiếp ảnh thứ 2 với Thứ tự `1`. | - Ảnh upload thành công, hiển thị ngay thumbnail trong panel.<br>- Kiểm tra trên Cloudinary Dashboard: ảnh được lưu đúng vào thư mục `mochi_pet/products`.<br>- Ở trang `/products` và `/products/{slug}`, ảnh thứ tự nhỏ nhất (`0`) làm ảnh đại diện. |
| **TC-IMG-02** | Kiểm tra giới hạn file upload & Xóa ảnh (UI) | 1. Thử chọn file sai định dạng (VD `.txt`/`.pdf`) hoặc ảnh `> 5MB`.<br>2. Ở một ảnh đã upload, bấm **Xóa ảnh**. | - File sai định dạng / quá 5MB bị chặn với thông báo tiếng Việt rõ ràng.<br>- Bấm **Xóa ảnh**: ảnh bị gỡ khỏi sản phẩm ngay lập tức. |

---

## 4. Kịch bản kiểm thử Quản lý Tồn kho & Nhật ký kho (`/admin/inventory`)

| Mã TC | Tên kịch bản | Các bước thực hiện | Kết quả mong đợi |
|---|---|---|---|
| **TC-INV-01** | Tìm kiếm SKU & lọc hàng sắp hết (UI) | 1. Tạo thêm 1 biến thể khác có tồn kho ban đầu `3` (VD: `RC-POODLE-500G`, `stockQty = 3`).<br>2. Mở `/admin/inventory`.<br>3. Nhập `500G` vào ô tìm kiếm.<br>4. Xóa ô tìm kiếm, tích chọn **Chỉ hiện sắp hết (<= 5)**. | - Tìm `500G` chỉ hiện `RC-POODLE-500G`.<br>- Khi bật `Chỉ hiện sắp hết (<= 5)`: chỉ hiện `RC-POODLE-500G` (tồn `3`), ẩn `RC-POODLE-1500G` (tồn `10`). |
| **TC-INV-02** | Nhập kho bổ sung thành công (UI) | 1. Tại dòng `RC-POODLE-500G` (đang tồn `3`), bấm **Nhập kho**.<br>2. Nhập Số lượng nhập: `12`.<br>3. Ghi chú: `Nhập thêm lô Giáng Sinh`.<br>4. Bấm **Xác nhận nhập kho**. | - Thông báo thành công, tồn kho tăng lên `15`.<br>- SKU này không còn xuất hiện trong bộ lọc `<= 5`.<br>- Bấm xem lịch sử của `RC-POODLE-500G`: có dòng `Nhập kho (IMPORT)`, `delta = +12`, ghi chú `Nhập thêm lô Giáng Sinh`. |
| **TC-INV-03** | Kiểm tra validate khi nhập kho `<= 0` (UI/API) | 1. Mở form **Nhập kho**, nhập `0` hoặc `-5` và bấm xác nhận. | - UI/Backend chặn và hiển thị thông báo lỗi tiếng Việt (`Số lượng nhập kho phải là số nguyên lớn hơn 0.`). |
| **TC-INV-04** | Điều chỉnh tồn kho dương & âm hợp lệ (UI) | 1. Tại dòng `RC-POODLE-1500G` (tồn `10`), bấm **Điều chỉnh**.<br>2. Nhập biến động (delta): `-2`, ghi chú: `Xuất hủy 2 túi rách bao bì`, xác nhận.<br>3. Thử điều chỉnh tiếp delta `+1`, ghi chú: `Kiểm kê thừa 1 túi`, xác nhận. | - Sau lần 1: tồn kho còn `8`.<br>- Sau lần 2: tồn kho lên `9`.<br>- Nhật ký kho ghi đủ 2 bản ghi `Điều chỉnh (ADJUST)` theo thứ tự mới nhất trước, kèm đúng `delta`, ghi chú và ID người thực hiện. |
| **TC-INV-05** | Điều chỉnh âm vượt quá tồn kho hiện tại (UI) | 1. Tại dòng `RC-POODLE-1500G` (đang tồn `9`), bấm **Điều chỉnh**.<br>2. Nhập delta: `-20`, ghi chú: `Test trừ âm vượt mức`.<br>3. Bấm xác nhận. | - Hệ thống chặn giao dịch (HTTP `409`).<br>- Hiện thông báo lỗi tiếng Việt: `Tồn kho không đủ để thực hiện điều chỉnh`.<br>- Số lượng tồn vẫn giữ nguyên `9`, không phát sinh bản ghi mới trong nhật ký kho. |
| **TC-INV-06** | Điều chỉnh `delta = 0` hoặc thiếu ghi chú (UI) | 1. Mở form **Điều chỉnh**, nhập delta `0` (hoặc nhập `-1` nhưng bỏ trống ô ghi chú).<br>2. Bấm xác nhận. | - Bị chặn với thông báo lỗi tiếng Việt (`Biến động điều chỉnh (delta) phải là số nguyên khác 0.` / `Vui lòng nhập ghi chú lý do điều chỉnh tồn kho.`). |
| **TC-INV-07** | Đối chiếu biến động kho khi khách đặt & hủy đơn (E2E) | 1. Mở trình duyệt ẩn danh/tài khoản `CUSTOMER`, thêm `2` túi `RC-POODLE-1500G` (tồn `9`) vào giỏ và đặt đơn COD.<br>2. Quay lại Admin `/admin/inventory`, kiểm tra tồn kho và Nhật ký của `RC-POODLE-1500G`.<br>3. Hủy đơn hàng vừa tạo ở `/admin/orders` (hoặc phía khách nếu đơn `PENDING`) rồi xem lại Nhật ký kho. | - Khi đặt đơn: tồn kho trừ ngay còn `7`; nhật ký thêm dòng `Đơn hàng (ORDER)` với `delta = -2`, `refId = <mã đơn>`.<br>- Khi hủy đơn: tồn kho hoàn lại `9`; nhật ký thêm dòng `Hoàn hủy đơn (CANCEL)` với `delta = +2`. |

---

## 5. Kịch bản kiểm thử Phân quyền (RBAC)

| Mã TC | Vai trò đăng nhập | Hành động kiểm thử | Kết quả mong đợi |
|---|---|---|---|
| **TC-RBAC-01** | `CUSTOMER` hoặc `GROOMER` | Truy cập trực tiếp `/admin/catalog` hoặc `/admin/inventory` (hoặc gọi API `/api/v1/admin/products`, `/api/v1/admin/inventory`). | - UI điều hướng/chặn truy cập; API trả HTTP `403 Forbidden` (thông báo tiếng Việt: `Bạn không có quyền thực hiện thao tác này`). |
| **TC-RBAC-02** | `SALES` | 1. Tạo/sửa danh mục, thương hiệu, sản phẩm, biến thể, nhập/điều chỉnh tồn kho.<br>2. Kiểm tra nút **Xóa sản phẩm** trên UI và gọi thử `DELETE /api/v1/admin/products/{id}` hoặc `DELETE /api/v1/admin/categories/{id}`. | - Các thao tác quản lý danh mục, sản phẩm, kho hoạt động bình thường (`200`/`201`).<br>- Không được phép xóa sản phẩm hoặc xóa danh mục: UI ẩn nút xóa đối với `SALES` và API trả HTTP `403`. |
| **TC-RBAC-03** | `ADMIN` | Thực hiện toàn bộ thao tác kể cả xóa sản phẩm (`DELETE /api/v1/admin/products/{id}`) và xóa danh mục rỗng (`DELETE /api/v1/admin/categories/{id}`). | - Đầy đủ quyền thực hiện thành công. |

---

## Gợi ý thứ tự thực thi nhanh trên Database trống

1. **Đăng nhập Admin** (`admin@petcare.local` / `Admin@123456`) → vào `/admin/catalog`.
2. **Tạo Danh mục & Thương hiệu** (`TC-CAT-01` → `TC-CAT-03`, `TC-BRD-01` → `TC-BRD-02`).
3. **Tạo Sản phẩm** (`TC-PRD-01` → `TC-PRD-05`).
4. **Thêm Biến thể SKU & Upload ảnh Cloudinary** (`TC-VAR-01` → `TC-IMG-02`).
5. **Chuyển sang `/admin/inventory` kiểm tra Nhập kho, Điều chỉnh & Nhật ký** (`TC-INV-01` → `TC-INV-07`).
6. **Kiểm tra Xóa mềm & Phân quyền** (`TC-PRD-06`, `TC-CAT-05` → `TC-CAT-06`, `TC-RBAC-01` → `TC-RBAC-03`).
