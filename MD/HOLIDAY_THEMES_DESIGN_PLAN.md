# Kế hoạch thiết kế hệ thống Theme Lễ Hội Việt Nam & Quốc Tế cho Mochi Pet

Tài liệu thiết kế tổng thể cho **6 chủ đề lễ hội** (+ 1 giao diện mặc định quanh năm) tích hợp đồng bộ vào hệ thống theme hiện có (`SiteTheme`, `SeasonalContext`, `SeasonalHeaderDecor`, `SeasonalHeroArt`, `SeasonalEffectCanvas`, `BrandLogo`, `AdminThemePage`), đảm bảo:
1. **Bản sắc văn hóa rõ nét:** mỗi ngày lễ có bảng màu, biểu tượng Header, tranh vector nền Hero, huy hiệu ảnh, icon Logo, banner thông báo và hiệu ứng Canvas riêng — không dùng chung một kiểu "hiệu ứng rơi" đơn điệu.
2. **Đạt chuẩn Lighthouse 4/4 (Accessibility 100, Best Practices 100, SEO 100, Performance >= 95%):** mọi cặp màu đạt tương phản WCAG AA (`>= 4.5:1`), SVG inline gọn nhẹ không gây CLS (`0.00`), hiệu ứng Canvas dùng sprite cache + giới hạn FPS + tôn trọng `prefers-reduced-motion`.
3. **Vận hành thực tế:** đồng bộ realtime qua STOMP WebSocket khi Admin chuyển chủ đề, kèm bảng gợi ý lịch lễ Âm/Dương lịch giúp Admin bật đúng mùa.

---

## 1. Tổng quan hệ thống 7 chủ đề (1 Mặc định + 6 Lễ hội)

| STT | Mã `SeasonId` | Tên hiển thị | Thời điểm gợi ý | Bản sắc thị giác chủ đạo |
|---|---|---|---|---|
| 0 | `default` | **Mặc Định Quanh Năm** | Quanh năm | Xanh ngọc – San hô tối giản, không hiệu ứng rơi |
| 1 | `tet_nguyen_dan` *(hỗ trợ alias `new_year`)* | **Tết Nguyên Đán** | 28/12 – 15/1 Âm lịch | Đỏ son – Vàng kim, dây đèn lồng & khánh Phúc, hoa mai – hoa đào, pháo hoa & bao lì xì |
| 2 | `christmas` | **Giáng Sinh An Lành** | 10/12 – 27/12 Dương lịch | Xanh thông – Đỏ Noel, dây trái châu & sao vàng, cây thông & hộp quà, bông tuyết pha lê |
| 3 | `hung_kings` | **Giỗ Tổ Hùng Vương** | 01/03 – 12/03 Âm lịch *(chính hội 10/3 ÂL)* | Đỏ nâu Lạc Việt – Vàng đồng cổ, dây cờ hội ngũ sắc, mặt Trống Đồng Đông Sơn & mái đình Nghĩa Lĩnh, hoa sen & bụi vàng |
| 4 | `national_day` | **Quốc Khánh 2/9** | 25/08 – 05/09 Dương lịch | Đỏ cờ – Vàng sao, dây cờ đỏ sao vàng & cờ tam giác lễ hội, sao vàng 5 cánh & dải lụa, pháo giấy & ngôi sao |
| 5 | `mid_autumn` | **Trung Thu & Thiếu Nhi** | 25/05 – 02/06 (1/6) & 01/08 – 18/08 ÂL (Rằm T8) | Chàm đêm trăng – Cam hổ phách, dây đèn ông sao & đèn cá chép, mặt trăng rằm & thỏ ngọc, đốm sáng hoa đăng & sao lấp lánh |
| 6 | `vietnam_culture` | **Ngày Văn Hóa Việt Nam** | Dịp 24/11 & Tuần lễ Văn hóa Việt | Ngọc bích gốm Chu Đậu – Hồng sen, dây sen & nón lá mini, hoa sen – nón lá – tre trúc, cánh hoa sen bay nhẹ |

> **Ghi chú về "Trung Thu (Quốc tế thiếu nhi)":**  
> Kế hoạch thiết kế theo hướng **1 chủ đề hợp nhất `mid_autumn` ("Trung Thu & Quốc tế Thiếu nhi")** chia sẻ chung ngôn ngữ đèn ông sao – trăng rằm – sắc màu tuổi thơ, hoặc **có thể tách thành 2 preset riêng** (`children_day` 1/6 dùng bong bóng bay + kẹo cầu vồng, `mid_autumn` 15/8 ÂL dùng đèn ông sao + trăng rằm) nếu bạn muốn Admin chọn tách biệt 2 dịp này.

---

## 2. Thiết kế chi tiết từng Theme & Bảng màu chuẩn WCAG AA

> **Nguyên tắc chọn màu:** Mọi màu chữ/nút (`primary`, `primaryHover`, `accent`, `accentHover`, `ink`, `inkMuted`) đều tính tỷ lệ tương phản `>= 4.5:1` khi đặt chữ trắng trên nền màu (nút CTA, badge) hoặc chữ màu trên nền trắng / `heroBg` / `surface`.

### 2.1. Tết Nguyên Đán (`tet_nguyen_dan` / `new_year`)
- **Bảng màu:**
  - `primary`: `#B91C1C` (đỏ son đậm — `6.47:1` trên trắng) | `primaryHover`: `#991B1B`
  - `accent`: `#B45309` (hổ phách/vàng đồng đậm — `5.02:1` trên trắng) | `accentHover`: `#92400E`
  - `badge`: `#FDE047` (vàng mai — dùng với chữ `#2E1114`)
  - `surface`: `#FEE2E2` | `surfaceAlt`: `#FFFBEB` | `heroBg`: `#FFF8F0` | `darkSurface`: `#6B0F1A`
- **Trang trí Header (`lanterns`):** 12 móc treo xen kẽ đèn lồng lụa đỏ chao vàng tua đỏ và khánh vuông xoay 45° chữ "Phúc".
- **Hero SVG Backdrop + Badge:** Cành hoa đào hồng + hoa mai vàng 5 cánh ở góc trái; pháo hoa nở tia vàng–đỏ và bao lì xì + đồng xu cổ ở góc phải. Badge ảnh Hero: `🧧 Phát Tài · Đón Tết`.
- **Hiệu ứng Canvas (`petals`):** Hoa mai vàng 5 cánh + hoa đào hồng 5 cánh + hạt kim tuyến vàng rơi xoáy nhẹ.
- **Logo Accessory:** Chấm tròn đỏ với icon hoa mai `✿`.
- **Thông điệp Hero & Banner:** *"Tân trang diện mạo rạng rỡ cho bé yêu đón Tết Nguyên Đán"* — gợi ý lì xì đầu năm, lịch Spa xuyên Tết, giao hỏa tốc.

### 2.2. Giáng Sinh An Lành (`christmas`) *(đã triển khai, chuẩn hóa tương phản)*
- **Bảng màu:**
  - `primary`: `#166534` (`7.1:1`) | `primaryHover`: `#14532D`
  - `accent`: `#B91C1C` *(nâng từ `#DC2626` `4.83:1` lên `#B91C1C` `6.47:1` để dư biên an toàn trên mọi nền nhạt)* | `accentHover`: `#991B1B`
  - `badge`: `#FDE047` | `surface`: `#DCFCE7` | `surfaceAlt`: `#FEF2F2` | `heroBg`: `#F2FBF5` | `darkSurface`: `#0E3B26`
- **Trang trí Header (`garland-lights`):** Trái châu đỏ Noel, quả thông xanh ngọc, ngôi sao vàng lấp lánh.
- **Hero SVG Backdrop + Badge:** Rừng thông Noel, ngôi sao đỉnh, hộp quà ruy băng vàng. Badge: `🎄 Giáng Sinh An Lành`.
- **Hiệu ứng Canvas (`snow`):** Bông tuyết pha lê 6 cánh & sương tuyết mềm.
- **Logo Accessory:** Icon bông tuyết `❄`.

### 2.3. Giỗ Tổ Hùng Vương — 10/3 Âm lịch (`hung_kings`)
- **Bảng màu (Hào khí Lạc Việt — Đỏ đồng & Nâu đất ấm):**
  - `primary`: `#991B1B` (đỏ trầm son cổ — `8.3:1` trên trắng) | `primaryHover`: `#7F1D1D`
  - `accent`: `#92400E` (vàng đồng sẫm — `7.05:1` trên trắng) | `accentHover`: `#78350F`
  - `badge`: `#FCD34D` (vàng đồng sáng — dùng với chữ `#2B1810`)
  - `surface`: `#FDE8D7` | `surfaceAlt`: `#FEF7EC` | `heroBg`: `#FDF9F3` | `darkSurface`: `#3F160E`
  - `ink`: `#2B1810` | `inkMuted`: `#5C4438`
- **Trang trí Header (`hung-kings-flags`):** Dây cờ hội ngũ sắc truyền thống Đền Hùng (cờ tam giác đuôi nheo xếp xen kẽ Đỏ – Vàng – Xanh – Cam đất) kết hợp khánh trống đồng mini ở hai đầu.
- **Hero SVG Backdrop + Badge:**
  - Góc trái trên: **Mặt Trống Đồng Đông Sơn** vector mờ (`opacity: 0.14–0.22`) với ngôi sao 12 cánh ở tâm và các vòng chim Lạc.
  - Góc phải dưới: Đường nét **mái đình cong Đền Hùng & dãy núi Nghĩa Lĩnh** hòa cùng cành sen đất Tổ.
  - Badge ảnh Hero: `🥁 Hướng Về Nguồn Cội · 10/3 ÂL`.
- **Hiệu ứng Canvas (`gold-embers`):** Các hạt ánh vàng đồng & cánh hoa sen vàng rơi/lơ lửng chậm rãi, tạo cảm giác trang trọng, không rối mắt.
- **Logo Accessory:** Huy hiệu đồng cổ với biểu tượng sao Lạc `✦`.
- **Thông điệp Hero & Banner:** *"Nghỉ lễ Giỗ Tổ trọn vẹn — Chăm bé yêu chu toàn cùng Mochi Pet"* (khách đi lễ/du lịch dịp 10/3 ÂL đặt Spa chăm sóc hoặc mua sẵn dinh dưỡng giao tận cửa).

### 2.4. Quốc Khánh 2/9 (`national_day`)
- **Bảng màu (Tự hào Cờ Đỏ Sao Vàng):**
  - `primary`: `#B91C1C` (`6.47:1`) | `primaryHover`: `#991B1B`
  - `accent`: `#A16207` (vàng nghệ đậm đạt WCAG AA `4.92:1` trên trắng) | `accentHover`: `#854D0E`
  - `badge`: `#FACC15` (vàng sao — dùng với chữ `#261214`)
  - `surface`: `#FEE2E2` | `surfaceAlt`: `#FEFCE8` | `heroBg`: `#FFF9F7` | `darkSurface`: `#5C0F14`
  - `ink`: `#261214` | `inkMuted`: `#5B4245`
- **Trang trí Header (`national-bunting`):** Dây cờ lễ hội gồm cờ chữ nhật đỏ sao vàng thu nhỏ xen kẽ cờ đuôi nheo vàng & đỏ dọc thanh Navbar.
- **Hero SVG Backdrop + Badge:**
  - Góc trái: Dải lụa đỏ uốn lượn & **Ngôi sao vàng 5 cánh** tỏa sáng nhẹ.
  - Góc phải: Pháo hoa mừng Đại lễ 2/9 (tia đỏ – vàng) & chim bồ câu hòa bình.
  - Badge ảnh Hero: `🇻🇳 Mừng Quốc Khánh 2/9`.
- **Hiệu ứng Canvas (`confetti-stars`):** Ngôi sao vàng 5 cánh nhỏ & dải pháo giấy đỏ – vàng rơi nhẹ nhàng, tốc độ chậm, số lượng 24 hạt.
- **Logo Accessory:** Ngôi sao vàng `★` trên huy hiệu đỏ cờ.
- **Thông điệp Hero & Banner:** *"Mừng Quốc Khánh 2/9 — Ưu đãi đại lễ cho bé yêu khỏe đẹp suốt kỳ nghỉ"*.

### 2.5. Trung Thu & Quốc tế Thiếu nhi (`mid_autumn`)
- **Bảng màu (Đêm Trăng Rằm & Tuổi Thơ Rực Rỡ):**
  - `primary`: `#4338CA` (chàm đêm trăng — `8.2:1` trên trắng) | `primaryHover`: `#3730A3`
  - `accent`: `#C2410C` (cam đèn lồng — `5.18:1` trên trắng) | `accentHover`: `#9A3412`
  - `badge`: `#FDE047` (vàng trăng rằm — dùng với chữ `#1E1B4B`)
  - `surface`: `#E0E7FF` | `surfaceAlt`: `#FFF7ED` | `heroBg`: `#F8F7FF` | `darkSurface`: `#1E1B4B`
  - `ink`: `#1E1B4B` | `inkMuted`: `#4C4978`
- **Trang trí Header (`star-lanterns`):** Dây treo **Đèn Ông Sao 5 cánh** khung tre đỏ-vàng xen kẽ **đèn cá chép cam** và sao nhỏ lung linh.
- **Hero SVG Backdrop + Badge:**
  - Góc phải trên: **Vầng trăng tròn vành vạnh** tỏa hào quang ấm áp, mây ngũ sắc cách điệu và bóng chú **Thỏ Ngọc** / bé thú cưng ngắm trăng.
  - Góc trái: Đèn kéo quân & đèn ông sao treo dịu nhẹ.
  - Badge ảnh Hero: `🏮 Đêm Hội Trăng Rằm & Bé Yêu`.
- **Hiệu ứng Canvas (`lantern-glow`):** Các ngôi sao 4–5 cánh lấp lánh vàng và đốm hoa đăng cam-vàng bay bổng nhẹ.
- **Logo Accessory:** Biểu tượng trăng sao `☾` nền cam đèn lồng.
- **Thông điệp Hero & Banner:** *"Vui Tết Trung Thu & Thiếu Nhi — Sắm quà xinh, đặt Spa cho bé diện đi rước đèn"*.

### 2.6. Ngày Văn Hóa Việt Nam (`vietnam_culture`)
- **Bảng màu (Gốm Chu Đậu Ngọc Bích & Hồng Sen Lụa):**
  - `primary`: `#0F766E` (ngọc bích gốm cổ — `5.47:1` trên trắng) | `primaryHover`: `#115E59`
  - `accent`: `#BE185D` (hồng sen đậm — `5.90:1` trên trắng) | `accentHover`: `#9D174D`
  - `badge`: `#FCD34D` (vàng tơ tằm — dùng với chữ `#132A27`)
  - `surface`: `#CCFBF1` | `surfaceAlt`: `#FDF2F8` | `heroBg`: `#F6FBF9` | `darkSurface`: `#134E4A`
  - `ink`: `#132A27` | `inkMuted`: `#435E59`
- **Trang trí Header (`lotus-conical`):** Dây trang trí gồm **bông hoa sen hồng** xen kẽ **nón lá Việt Nam thu nhỏ** và tua vàng tơ tằm.
- **Hero SVG Backdrop + Badge:**
  - Góc trái: Cành **tre trúc thanh mảnh** & **nón lá** cách điệu nét mảnh.
  - Góc phải: **Đóa hoa sen hồng nhiều lớp** nở trên mặt nước họa tiết sóng thủy ba cổ truyền.
  - Badge ảnh Hero: `🪷 Tôn Vinh Văn Hóa Việt Nam`.
- **Hiệu ứng Canvas (`lotus-petals`):** Cánh hoa sen hồng phớt & lá tre/bụi tơ vàng bay chéo dịu nhẹ.
- **Logo Accessory:** Búp sen hồng `✿` trên nền ngọc bích.
- **Thông điệp Hero & Banner:** *"Ngày Văn Hóa Việt Nam — Nét đẹp bản sắc & chăm sóc bé yêu tinh tế mỗi ngày"*.

---

## 3. Kiến trúc triển khai kỹ thuật (Backend & Frontend)

### Giai đoạn 1 — Backend (`SiteTheme` & Validation)
1. **Mở rộng enum [SiteTheme.java](file:///Users/trongtri/Documents/mochi_pet/backend/src/main/java/com/petcare/theme/domain/SiteTheme.java):**
   - Thêm các hằng số: `TET_NGUYEN_DAN("tet_nguyen_dan")`, `HUNG_KINGS("hung_kings")`, `NATIONAL_DAY("national_day")`, `MID_AUTUMN("mid_autumn")`, `VIETNAM_CULTURE("vietnam_culture")` bên cạnh `DEFAULT` và `CHRISTMAS`.
   - Trong `SiteTheme.fromId(...)`: ánh xạ `"new_year"` về `TET_NGUYEN_DAN` để tương thích 100% với bản ghi cũ nếu DB đang lưu `"new_year"`.
2. **Cập nhật [SiteThemeService.java](file:///Users/trongtri/Documents/mochi_pet/backend/src/main/java/com/petcare/theme/service/SiteThemeService.java) & `ThemeIntegrationTest.java`:**
   - Cập nhật thông báo lỗi validation tiếng Việt liệt kê đủ 7 chủ đề (hoặc sinh động từ `SiteTheme.values()`).
   - Bổ sung test case chuyển đổi qua lại toàn bộ 7 giá trị hợp lệ + kiểm tra alias `new_year` -> `tet_nguyen_dan` + reject ID không hợp lệ.
   - *(Không cần Flyway migration mới vì bảng `site_settings.setting_value` là chuỗi text linh hoạt.)*

### Giai đoạn 2 — Kiến trúc Frontend Theme Registry & Hiệu ứng Canvas
1. **Cập nhật [types.ts](file:///Users/trongtri/Documents/mochi_pet/frontend/src/themes/types.ts):**
   - Mở rộng `SeasonId`: `'default' | 'tet_nguyen_dan' | 'christmas' | 'hung_kings' | 'national_day' | 'mid_autumn' | 'vietnam_culture'`.
   - Mở rộng `SeasonalEffectType`: `'none' | 'snow' | 'petals' | 'gold-embers' | 'confetti-stars' | 'lantern-glow' | 'lotus-petals'`.
   - Mở rộng `SeasonalDecorationStyle`: `'none' | 'garland-lights' | 'lanterns' | 'hung-kings-flags' | 'national-bunting' | 'star-lanterns' | 'lotus-conical'`.
   - Mở rộng `SeasonalLogoAccessory`: `'none' | 'santa-hat' | 'new-year' | 'hung-kings' | 'national-day' | 'mid-autumn' | 'vietnam-culture'`.
   - Thêm trường tùy chọn `calendarHint: string` (ví dụ `"10/3 Âm lịch"`, `"02/09 Dương lịch"`) để hiển thị ở trang Admin.
2. **Tạo thư mục định nghĩa từng mùa trong `frontend/src/themes/seasons/`:**
   - Đổi/nâng cấp `newYear.ts` -> `tetNguyenDan.ts` (giữ backward-compat alias `'new_year'` trong `resolveSeasonTheme` của [registry.ts](file:///Users/trongtri/Documents/mochi_pet/frontend/src/themes/registry.ts)).
   - Tạo mới: `hungKings.ts`, `nationalDay.ts`, `midAutumn.ts`, `vietnamCulture.ts`.
   - Kiểm tra [christmas.ts](file:///Users/trongtri/Documents/mochi_pet/frontend/src/themes/seasons/christmas.ts) và [defaultTheme.ts](file:///Users/trongtri/Documents/mochi_pet/frontend/src/themes/seasons/defaultTheme.ts) đồng bộ field mới.
3. **Nâng cấp các component hiển thị lễ hội (dùng lookup table/component map, tránh `if/else` trùng lặp):**
   - **[SeasonalEffectCanvas.tsx](file:///Users/trongtri/Documents/mochi_pet/frontend/src/components/SeasonalEffectCanvas.tsx):** mở rộng `buildSprites(...)` thêm 4 bộ sprite cache offscreen (`gold-embers`, `confetti-stars`, `lantern-glow`, `lotus-petals`), giữ nguyên cơ chế `requestIdleCallback` + 30fps cap + DPR <= 1.5 để không lag và không giảm điểm Performance.
   - **[SeasonalHeaderDecor.tsx](file:///Users/trongtri/Documents/mochi_pet/frontend/src/components/SeasonalHeaderDecor.tsx):** thêm 4 dải trang trí mới (`hung-kings-flags`, `national-bunting`, `star-lanterns`, `lotus-conical`) với `aria-hidden="true"`, chỉ dùng CSS & div nhẹ.
   - **[SeasonalHeroArt.tsx](file:///Users/trongtri/Documents/mochi_pet/frontend/src/components/SeasonalHeroArt.tsx):** tách từng SVG Backdrop & Photo Badge theo từng `SeasonId` (Trống đồng/Đền Hùng, Cờ sao 2/9, Trăng rằm/Đèn ông sao, Hoa sen/Nón lá).
   - **[BrandLogo.tsx](file:///Users/trongtri/Documents/mochi_pet/frontend/src/components/BrandLogo.tsx):** ánh xạ `ACCESSORY_MAP` cho 6 icon góc logo.

### Giai đoạn 3 — Nâng cấp trang quản trị [AdminThemePage.tsx](file:///Users/trongtri/Documents/mochi_pet/frontend/src/pages/AdminThemePage.tsx)
1. Hiển thị lưới 7 thẻ chủ đề (`lg:grid-cols-3`) gọn đẹp, mỗi thẻ có **Mini Storefront Preview** phản ánh đúng bảng màu, thanh thông báo, emoji/biểu tượng đặc trưng và `calendarHint` (ngày Âm/Dương lịch áp dụng).
2. Thêm bộ helper tính ngày lễ sắp tới (bao gồm ngày lễ Dương lịch cố định và bảng tra Âm lịch Tết Nguyên Đán, Giỗ Tổ 10/3, Trung Thu 15/8 giai đoạn 2026–2030) để gợi ý banner *"Lễ sắp tới / Nên bật"* ngay trên đầu trang AdminThemePage (tùy chọn thủ công vẫn do Admin bấm **Áp dụng chủ đề này**, đảm bảo không tự đổi ngoài ý muốn).
3. Cập nhật [AdminThemePage.test.tsx](file:///Users/trongtri/Documents/mochi_pet/frontend/src/pages/AdminThemePage.test.tsx).

### Giai đoạn 4 — Kiểm thử tự động Contrast WCAG AA, Lighthouse & CI/CD
1. **Unit test kiểm soát tương phản WCAG AA ([seasonalThemes.test.ts](file:///Users/trongtri/Documents/mochi_pet/frontend/src/themes/christmasTheme.test.ts)):**
   - Duyệt toàn bộ `SEASON_LIST` (tất cả 7 themes) và tự động tính contrast ratio:
     - `white` trên `primary`, `primaryHover`, `accent`, `accentHover`, `darkSurface` đều `>= 4.5`.
     - `primary` trên `#FFFFFF`, `heroBg`, `surface` đều `>= 4.5`.
     - `ink` và `inkMuted` trên `#FFFFFF`, `heroBg`, `surface`, `surfaceAlt` đều `>= 4.5`.
     - `ink` trên `badge` đều `>= 4.5`.
2. **Kiểm tra thực tế sau triển khai:**
   - Test chuyển từng theme trong `/admin/theme` -> xác nhận Trang chủ `/` đổi đồng bộ bảng màu, SVG Hero, Header Decor, Canvas và vẫn giữ **Lighthouse 4/4 (100/100/100/100 + Performance >= 95%)**.
   - Chạy full Vitest + Maven integration tests + GitHub Actions CI/CD pass 100%.

---

## 4. Điểm cần bạn xác nhận trước khi triển khai
1. **Trung Thu & Quốc tế Thiếu nhi (1/6):** Bạn muốn **gộp làm 1 chủ đề** (`Trung Thu & Thiếu Nhi`) hay **tách riêng 2 chủ đề** (1/6 riêng với bong bóng/kẹo ngọt, Trung Thu riêng với đèn ông sao/trăng rằm)?
2. **Tết Nguyên Đán & Năm Mới:** Bạn muốn đổi nhãn `Năm Mới Rộn Ràng` hiện có thành **`Tết Nguyên Đán`** (với toàn bộ lồng đèn, hoa mai đào, lì xì đang có + nâng cấp thêm) hay giữ riêng cả Dương lịch (1/1) lẫn Âm lịch?
