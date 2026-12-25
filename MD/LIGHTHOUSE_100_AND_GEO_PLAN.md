# Kế hoạch tối ưu Lighthouse 4/4 (100) toàn bộ 29 Routes & Chiến lược GEO cho Mochi Pet

Tài liệu lập kế hoạch tổng thể để đưa **toàn bộ dự án Mochi Pet** (29 routes React + backend Spring Boot) đạt chuẩn:
- **Lighthouse 4/4 nhóm:** Accessibility **`100`**, Best Practices **`100`**, SEO **`100`**, Performance **`>= 95` (mục tiêu `98–100`)** trên cả **Mobile** và **Desktop** (đo ở bản production `npm run build && npm run preview` / domain thật).
- **GEO (Generative Engine Optimization) & Agentic Browsing:** đạt **`4/4` (`100`)** ở mục `Agentic Browsing` trên Lighthouse, chuẩn Schema.org `JSON-LD`, `/llms.txt`, ARD manifest và sẵn sàng cho Google AI Overviews, ChatGPT Search, Perplexity.

---

## Phần 1: Hiện trạng & Kiểm kê toàn bộ 29 Routes

### A. Tình trạng hiện tại
- **Đã hoàn thành (`100/100/100/100`):** Trang chủ `/` (cả Mobile và Desktop trên preview `4173`).
- **Đã phát hiện vấn đề chung ở các trang còn lại khi rà soát mã nguồn:**
  1. **Tương phản màu WCAG AA (`color-contrast`):** các badge `bg-[#FFF0EB] text-[var(--color-accent)]` vẫn còn ở `CatalogPage.tsx`, `ProductDetailPage.tsx`, `AdminCatalogPage.tsx` (tỷ lệ `4.35:1` trên theme Giáng Sinh, dưới ngưỡng `4.5:1`).
  2. **Ảnh sản phẩm & avatar chưa tối ưu:** các trang ngoài Trang chủ đang gọi URL gốc Cloudinary (~`459 KB` JPEG `1024×1024`) chưa qua `optimizeCloudinaryImageUrl(...)`, thiếu `width`/`height` hoặc `loading="lazy"`.
  3. **Thư viện nặng tải trực tiếp trong trang:** `LeafletMap.tsx` (chứa `leaflet` + CSS) import trực tiếp vào `CheckoutPage`, `OrderDetailPage`, `ShipperOrdersPage`, `ProfilePage`, `AdminBranchesPage`.
  4. **SEO & Meta động cho SPA:** hiện toàn bộ 29 route dùng chung một `<title>` và `<meta name="description">` tĩnh trong `index.html`, chưa phân biệt `noindex` cho khu vực quản trị/riêng tư và chưa có `sitemap.xml`.
  5. **GEO / Agentic Browsing (đang `2/4` = `50`):** thiếu `/llms.txt`, thiếu ARD manifest (`/.well-known/ard.json` hoặc `ai-catalog.json`), chưa có `JSON-LD` (`PetStore`, `Product`, `Service`, `FAQPage`) và chưa có cơ chế pre-render HTML cho bot không chạy JS.

### B. Phân nhóm 29 Routes trong `frontend/src/App.tsx`

| Nhóm | Routes | Số lượng | Yêu cầu SEO |
|---|---|---:|---|
| **1. Public Storefront** | `/`, `/products`, `/products/:slug`, `/services` | 4 | `index, follow` + JSON-LD + Sitemap |
| **2. Public Auth & Payment Return** | `/login`, `/register`, `/forgot-password`, `/reset-password`, `/payment/payos-return` | 5 | `noindex, follow` (trừ SEO kỹ thuật vẫn `100`) |
| **3. Customer Workspace** | `/profile`, `/pets`, `/pets/:id`, `/cart`, `/checkout`, `/orders`, `/orders/:code`, `/bookings/new`, `/bookings`, `/bookings/:code` | 10 | `noindex, nofollow` (chỉ kiểm soát perf/a11y/bp/technical-seo) |
| **4. Admin / Sales / Staff / Shipper** | `/admin/dashboard`, `/admin/users`, `/admin/services`, `/admin/branches`, `/admin/vouchers`, `/admin/support`, `/admin/reviews`, `/admin/theme`, `/admin/pos`, `/admin/catalog`, `/admin/inventory`, `/admin/orders`, `/admin/bookings`, `/staff/bookings`, `/shipper/orders` | 15 | `noindex, nofollow` + kiểm soát a11y bảng biểu & bundle chart/map |

*(Tổng: 29 routes khai báo cụ thể + 1 fallback route `*`, trong đó `/` đã hoàn tất ở phase trước).*

---

## Phần 2: Kế hoạch tối ưu Lighthouse 4/4 cho 28 Routes còn lại

### Giai đoạn 1 — Chuẩn hóa Hạ tầng Frontend dùng chung (`Shared Foundation`)
1. **Tạo component/hook `useDocumentMeta` (`frontend/src/lib/seo.ts`):**
   - Cập nhật động `document.title`, `<meta name="description">`, `<meta name="robots">` (`index, follow` cho Public Storefront; `noindex, nofollow` cho Auth/Customer/Admin), `<link rel="canonical">` và thẻ `og:title`, `og:description` theo từng route.
   - Gắn `JSON-LD` (`<script type="application/ld+json">`) có cleanup sạch khi chuyển route để tránh trùng lặp.
2. **Sửa toàn diện lỗi Tương phản & Ảnh dùng chung:**
   - Thay toàn bộ `bg-[#FFF0EB] text-[var(--color-accent)]` ở `CatalogPage.tsx`, `ProductDetailPage.tsx`, `AdminCatalogPage.tsx`, `ProtectedRoute.tsx` sang `text-[#9A3412]` (tương phản `> 7.5:1`).
   - Áp dụng `optimizeCloudinaryImageUrl(url, width)` tại: `CatalogPage` (`480`), `ProductDetailPage` (gallery `900`, thumbnail `160`), `CartPage` (`160`), `AdminPosPage` (`160`), `AdminCatalogPage` (`320`), `PetsPage`/`PetDetailPage` (`400`), `SpaProgressTimeline` (`480`), `AiAssistantWidget` (`160`).
   - Thay mọi `<img src="/logo.png">` ở `LoginPage.tsx`, `RegisterPage.tsx`, `ForgotPasswordPage.tsx`, `ResetPasswordPage.tsx` sang `<picture>` dùng `/logo-192.webp` + `/logo-192.png` có `width`/`height` tường minh.
3. **Tách Lazy cho `LeafletMap` và Biểu đồ:**
   - Tạo wrapper `LazyLeafletMap` (`React.lazy(() => import('./LeafletMap'))`) kèm khung giữ chỗ đúng chiều cao (`min-h-[320px]`) để triệt tiêu CLS và tránh tải `leaflet` khi trang chưa mở phần bản đồ.
   - Trong `AdminDashboardPage.tsx`, tách phần 2 biểu đồ `Recharts` sang sub-component `lazy()` kèm khung giữ chỗ `h-[320px]` cố định.

### Giai đoạn 2 — Tối ưu nhóm Public Routes (`/products`, `/products/:slug`, `/services`, Auth)
1. **`/products` (`CatalogPage.tsx`):**
   - **Perf:** cố định kích thước ảnh card `width={400} height={300}` + `loading="lazy"` (trừ 4 ảnh đầu tiên màn hình dùng `decoding="async"`), giữ `min-h` cho lưới kết quả khi đang fetch tránh CLS.
   - **A11y:** kiểm tra nhãn `<label htmlFor>` cho toàn bộ ô lọc giá tối thiểu/tối đa, select danh mục/thương hiệu/sắp xếp, nút xóa bộ lọc.
   - **SEO:** title/description động theo danh mục hoặc từ khóa tìm kiếm (nếu có).
2. **`/products/:slug` (`ProductDetailPage.tsx`):**
   - **Perf:** ảnh chính sản phẩm gắn `fetchpriority="high"`, `width={600} height={600}`, ảnh phụ gắn `loading="lazy"`.
   - **A11y:** `aria-label` rõ ràng cho nút tăng/giảm số lượng (`Giảm số lượng`, `Tăng số lượng`), widget chọn 1–5 sao đánh giá (dùng `radiogroup` hoặc `aria-pressed`), contrast nút reply Admin.
   - **SEO/GEO:** inject `JSON-LD Product` (tên, mô tả, ảnh, thương hiệu, giá min/max VND, tình trạng kho, `AggregateRating`).
3. **`/services` (`ServicesPage.tsx`):**
   - **Perf:** tối ưu ảnh banner/minh họa sang WebP có `width`/`height`.
   - **A11y:** kiểm tra thứ tự heading `h1 -> h2 -> h3`, contrast pill giá và thời lượng.
   - **SEO/GEO:** inject `JSON-LD Service` + `OfferCatalog` liệt kê các gói Spa/Grooming/Hotel.
4. **Nhóm Auth & Payment Return (`/login`, `/register`, `/forgot-password`, `/reset-password`, `/payment/payos-return`):**
   - **A11y:** chuẩn hóa thuộc tính `autoComplete` (`email`, `current-password`, `new-password`, `name`, `tel`), gắn `aria-describedby` cho lỗi validation từng input, `role="alert"` cho banner lỗi.
   - **BP:** đảm bảo `/payment/payos-return` khi thiếu query params hiển thị trạng thái rõ ràng không ném lỗi Console/4xx gây rớt Best Practices.

### Giai đoạn 3 — Tối ưu nhóm Customer Workspace (10 routes)
1. **Hồ sơ & Thú cưng (`/profile`, `/pets`, `/pets/:id`):**
   - Dùng `LazyLeafletMap` khi mở phần chỉnh sửa/thêm địa chỉ.
   - Gắn `width`/`height` & `loading="lazy"` cho ảnh thú cưng và ảnh sổ tiêm phòng; bổ sung `aria-label` cho các nút thao tác icon (xóa thú cưng, xóa mũi tiêm, xóa địa chỉ).
2. **Giỏ hàng & Thanh toán (`/cart`, `/checkout`):**
   - Dùng `LazyLeafletMap` cho bản đồ chọn vị trí giao hàng & tuyến đường OSRM.
   - Đảm bảo contrast các badge mã giảm giá đơn hàng (`ORDER`) vs mã giảm phí vận chuyển (`SHIPPING`), thêm `aria-live="polite"` khi tổng tiền/phí ship cập nhật.
   - Ảnh QR thanh toán PayOS hoặc ảnh sản phẩm có `width`/`height` cố định để CLS = `0`.
3. **Đơn hàng & Đặt lịch Spa (`/orders`, `/orders/:code`, `/bookings/new`, `/bookings`, `/bookings/:code`):**
   - `OrderDetailPage` & `BookingDetailPage`: dùng `LazyLeafletMap` cho live tracking Shipper; ảnh minh họa `SpaProgressTimeline` dùng `optimizeCloudinaryImageUrl(..., 480)` + `loading="lazy"`; form hoàn tiền VietQR có `<label htmlFor>` đầy đủ.
   - `BookSpaPage`: các nút chọn khung giờ `09:00`, `09:30`... dùng `aria-pressed` và contrast đạt `>= 4.5:1` cả trạng thái chọn/chưa chọn/hết chỗ.

### Giai đoạn 4 — Tối ưu nhóm Admin, Sales, Groomer, Shipper (15 routes)
1. **Dashboard (`/admin/dashboard`):**
   - Tách biểu đồ Recharts sang `lazy()`, giữ khung KPI cards render ngay lập tức; đảm bảo tooltip/legend đủ tương phản.
2. **Các trang quản lý bảng & thẻ (`/admin/*`, `/staff/bookings`, `/shipper/orders`):**
   - **A11y:** mọi `<table>` phải có `<caption>` hoặc `aria-label`, `<th scope="col">`; mọi nút chỉ có icon (Sửa, Xóa, Chi tiết, Khóa) phải có `aria-label` mô tả cụ thể đối tượng; các ô màu đỏ nhạt cảnh báo đơn cần chuẩn bị / đơn cần hoàn tiền giữ chữ đậm `#991B1B` trên nền `#FEF2F2` (tương phản `> 7:1`).
   - **Perf:** `AdminPosPage` tối ưu ảnh gợi ý sản phẩm `w_160`, `ShipperOrdersPage` lazy-load bản đồ điều hướng khi shipper mở chi tiết tuyến đường.
   - **BP:** rà soát toàn bộ hook/query tránh phát sinh console warning/error 4xx trong luồng bình thường.

---

## Phần 3: Kế hoạch triển khai GEO (Generative Engine Optimization)

### GEO-1: Đưa `Agentic Browsing` trên Lighthouse từ `2/4` (`50`) lên `4/4` (`100`)
1. **Tạo `frontend/public/llms.txt` (chuẩn `https://llmstxt.org/`):**
   - Bắt buộc có tiêu đề `# Mochi Pet` (`H1`), đoạn mô tả ngắn giá trị cốt lõi (cửa hàng dinh dưỡng chọn lọc theo dị ứng + đặt lịch Spa 5 bước + giao hàng theo dõi bản đồ), các mục `## Cửa hàng & Sản phẩm`, `## Dịch vụ Spa & Đặt lịch`, `## Chi nhánh & Hỗ trợ`, `## Chính sách`, kèm URL markdown tương ứng.
2. **Tạo `frontend/public/llms-full.txt` (tùy chọn nâng cao):**
   - Bản đầy đủ hơn tổng hợp FAQ, bảng hạng thành viên (Đồng 0%, Bạc 2%, Vàng 4%, Bạch Kim 6%, Kim Cương 10%), quy định đặt cọc 30% & hoàn tiền VietQR.
3. **Tạo ARD Manifest (`frontend/public/.well-known/ard.json` + link trong `index.html`):**
   - Khai báo `<link rel="ard" href="/.well-known/ard.json" />` (hoặc `/.well-known/ai-catalog.json`) theo chuẩn Google Lighthouse `ard-schema` (`https://developer.chrome.com/docs/lighthouse/agentic-browsing/ard`), mô tả rõ tên dịch vụ, điểm vào công khai (`/`, `/products`, `/services`), `/llms.txt`, và API public read-only (`/api/v1/products`, `/api/v1/services`, `/api/v1/branches`).
   - Kiểm tra `vite build` copy thư mục `.well-known/` sang `dist/.well-known/` với header JSON hợp lệ.
4. **(Nâng cao) WebMCP Annotations (`webmcp-form-coverage`):**
   - Gắn chú thích WebMCP chuẩn cho form tìm kiếm ở `/products` và form lọc khung giờ ở `/services` / `/bookings/new` để AI Agent trong trình duyệt hiểu tham số đầu vào.

### GEO-2: Dữ liệu có cấu trúc Schema.org (`JSON-LD`) động theo ngữ cảnh thật
| Trang | Schema.org JSON-LD | Dữ liệu nguồn từ DB |
|---|---|---|
| `/` (Trang chủ) | `PetStore` / `Organization` + `FAQPage` | Chi nhánh từ `/api/v1/branches`, giờ `09:00–20:00`, FAQ chính sách Spa/Dị ứng/Ship |
| `/products/:slug` | `Product` + `Offer` + `AggregateRating` + `BreadcrumbList` | Tên, slug, mô tả, thương hiệu, giá biến thể, tồn kho, `averageRating`, `reviewCount` |
| `/services` | `Service` + `OfferCatalog` | Tên gói Spa/Grooming/Hotel, khoảng giá, thời lượng từ `/api/v1/services` |

### GEO-3: Sitemap động & Chiến lược AI Crawler (`robots.txt` + Pre-render khi deploy)
1. **Endpoint `/sitemap.xml` từ Backend (hoặc file tĩnh + script cập nhật khi build):**
   - Tự động sinh URL cho `/`, `/products`, `/services` và toàn bộ `/products/{slug}` đang `ACTIVE` (`deleted_at IS NULL`).
2. **Nâng cấp `frontend/public/robots.txt`:**
   - Khai báo `Sitemap: <DOMAIN>/sitemap.xml` và cho phép rõ `OAI-SearchBot`, `GPTBot`, `PerplexityBot`, `Google-Extended` truy cập `/`, `/products`, `/services`, `/llms.txt`, `/llms-full.txt`, trong khi giữ `Disallow` với khu vực riêng tư (`/admin/`, `/staff/`, `/shipper/`, `/cart`, `/checkout`, `/orders`, `/bookings`, `/profile`).
3. **Chiến lược HTML cho bot không chạy JS (Pre-render / SSR Edge khi ra Production):**
   - Khi triển khai sau lớp Nginx/Cloudflare VPS: dùng **Prerender / Playwright snapshot cache** (hoặc nhẹ nhất: **Nginx/Spring Boot trả thẻ `<title>`, `<meta>`, `JSON-LD` và tóm tắt nội dung HTML vào `<noscript>`/`#root` cho User-Agent là search/AI crawler**) ở 4 route công khai `/`, `/products`, `/products/:slug`, `/services`.

### GEO-4: Tự động hóa kiểm thử & Đo lường định kỳ
1. **Script kiểm tra Lighthouse hàng loạt (`scripts/audit-lighthouse.mjs`):**
   - Build production (`npm run build`), khởi chạy `vite preview` + backend test/dev, chạy Lighthouse CLI cho toàn bộ public routes + script đăng nhập cho đại diện route Customer/Admin/Staff/Shipper; assert `Accessibility = 100`, `Best Practices = 100`, `SEO = 100`, `Performance >= 95`, `Agentic Browsing = 100`.
2. **Kiểm tra độ phủ trích dẫn GEO sau khi lên domain công khai:**
   - Bộ **25 câu hỏi thực tế của khách hàng** chạy định kỳ hằng tháng trên ChatGPT Search, Perplexity, Google AI Overviews; theo dõi Mention Rate, Citation Rate và độ chính xác giá/dị ứng/chi nhánh.

---

## Phần 4: Lộ trình thực hiện đề xuất (Theo thứ tự ưu tiên)

1. **Bước 1 (Tác động cao nhất — làm ngay):**
   - Hoàn thiện **GEO-1** (`/llms.txt`, `/.well-known/ard.json`) + **Giai đoạn 1** (`seo.ts`, sửa toàn bộ tương phản `#9A3412`, `optimizeCloudinaryImageUrl`, `LazyLeafletMap`, tối ưu logo ở Auth pages).
   - Mục tiêu: Trang chủ đạt thêm `Agentic Browsing 4/4 (100)` và toàn bộ Public Auth + Catalog/ProductDetail/Services đạt **4/4 (100 / >=95)**.
2. **Bước 2 (Công khai thương mại & GEO-2/3):**
   - Gắn `JSON-LD` cho `/`, `/products/:slug`, `/services`, tạo endpoint `/sitemap.xml` và nâng cấp `robots.txt` cho AI bots.
3. **Bước 3 (10 Customer routes):**
   - Audit & tối ưu toàn bộ form/table/timeline/map ở `/profile`, `/pets`, `/cart`, `/checkout`, `/orders`, `/bookings` bằng Lighthouse Playwright script.
4. **Bước 4 (15 Admin/Staff/Shipper routes + Automation Script):**
   - Tách lazy chart ở `AdminDashboardPage`, chuẩn hóa `aria-label` & `<th>` cho các bảng quản trị, chạy script audit tất cả 29 routes làm cổng kiểm tra trước mỗi lần phát hành.
