package com.petcare.ai.service;

import com.petcare.ai.dto.AssistantActionLink;
import com.petcare.ai.dto.AssistantProductCard;
import com.petcare.common.domain.MembershipTier;
import com.petcare.common.domain.UserRole;
import com.petcare.common.domain.UserStatus;
import com.petcare.common.port.BookingLifecyclePort;
import com.petcare.common.port.BookingLifecyclePort.GroomerBusyWindow;
import com.petcare.common.port.BookingLifecyclePort.GroomerShiftWindow;
import com.petcare.common.port.BookingLifecyclePort.ServiceSummaryInfo;
import com.petcare.common.port.CatalogQueryPort;
import com.petcare.common.port.CatalogQueryPort.BranchSummaryInfo;
import com.petcare.common.port.CatalogQueryPort.ProductCardInfo;
import com.petcare.common.port.CatalogQueryPort.VoucherSummaryInfo;
import com.petcare.common.port.IdentityPort;
import com.petcare.common.port.IdentityPort.UserSnapshot;
import com.petcare.common.port.OrderLifecyclePort;
import com.petcare.common.security.AuthPrincipal;
import java.text.NumberFormat;
import java.time.Clock;
import java.time.DayOfWeek;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Retrieves storefront snapshots, groomer availability, Vietnam clock,
 * and customer context via bounded-context ports to ground AI Assistant responses.
 */
@Service
public class AiGroundingService {

    private static final ZoneId VN_ZONE = ZoneId.of("Asia/Ho_Chi_Minh");
    private static final DateTimeFormatter VN_TIME_FORMATTER =
            DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm").withZone(VN_ZONE);
    private static final DateTimeFormatter VN_DATE_FORMATTER =
            DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter VN_CLOCK_FORMATTER =
            DateTimeFormatter.ofPattern("HH:mm");
    private static final int SLOT_STEP_MINUTES = 30;
    private static final int MIN_BOOKING_LEAD_MINUTES = 15;

    private static final Map<String, String> ALLERGEN_ALIASES = Map.ofEntries(
            Map.entry("chicken", "thịt gà"),
            Map.entry("gà", "thịt gà"),
            Map.entry("beef", "thịt bò"),
            Map.entry("bò", "thịt bò"),
            Map.entry("fish", "cá"),
            Map.entry("cá", "cá"),
            Map.entry("seafood", "hải sản"),
            Map.entry("dairy", "sữa"),
            Map.entry("sữa", "sữa"),
            Map.entry("grain", "ngũ cốc"),
            Map.entry("soy", "đậu nành"),
            Map.entry("egg", "trứng")
    );

    private final CatalogQueryPort catalogQueryPort;
    private final BookingLifecyclePort bookingLifecyclePort;
    private final OrderLifecyclePort orderLifecyclePort;
    private final IdentityPort identityPort;
    private final Clock clock;

    @Autowired
    public AiGroundingService(
            CatalogQueryPort catalogQueryPort,
            BookingLifecyclePort bookingLifecyclePort,
            OrderLifecyclePort orderLifecyclePort,
            IdentityPort identityPort
    ) {
        this(catalogQueryPort, bookingLifecyclePort, orderLifecyclePort, identityPort, Clock.systemUTC());
    }

    public AiGroundingService(
            CatalogQueryPort catalogQueryPort,
            BookingLifecyclePort bookingLifecyclePort,
            OrderLifecyclePort orderLifecyclePort,
            IdentityPort identityPort,
            Clock clock
    ) {
        this.catalogQueryPort = catalogQueryPort;
        this.bookingLifecyclePort = bookingLifecyclePort;
        this.orderLifecyclePort = orderLifecyclePort;
        this.identityPort = identityPort;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public GroundingSnapshot captureSnapshot(AuthPrincipal principal) {
        ZonedDateTime nowVn = ZonedDateTime.now(clock).withZoneSameInstant(VN_ZONE);
        List<ProductCardInfo> products = catalogQueryPort.listRecentActiveProducts(25);
        List<ServiceSummaryInfo> services = bookingLifecyclePort.listPublicServices();
        List<BranchSummaryInfo> branches = catalogQueryPort.listActiveBranches();
        List<VoucherSummaryInfo> vouchers = catalogQueryPort.listAvailableVouchers();
        List<DailyGroomerAvailability> groomerAvailability = captureGroomerAvailability(nowVn, services);

        boolean isCustomer = principal != null && principal.role() == UserRole.CUSTOMER;
        List<PetSnapshot> pets = List.of();
        List<OrderSnapshot> orders = List.of();
        List<BookingSnapshot> bookings = List.of();
        MembershipSnapshot membership = null;

        if (isCustomer) {
            Long userId = principal.userId();
            UserSnapshot customer = identityPort.findUserById(userId).orElse(null);
            if (customer != null) {
                MembershipTier currentTier = customer.membershipTier();
                MembershipTier nextTier = currentTier.nextTier();
                long totalSpent = customer.totalSpent();
                long remaining = nextTier != null ? Math.max(0L, nextTier.getMinSpendVnd() - totalSpent) : 0L;
                membership = new MembershipSnapshot(
                        currentTier.getLabelVi(),
                        currentTier.getDiscountPercent(),
                        totalSpent,
                        nextTier != null ? nextTier.getLabelVi() : null,
                        remaining
                );
            }
            pets = identityPort.findActivePetsByOwnerId(userId).stream()
                    .limit(6)
                    .map(AiGroundingService::toPetSnapshot)
                    .toList();
            orders = orderLifecyclePort.listRecentCustomerOrders(userId, 5).stream()
                    .map(o -> new OrderSnapshot(o.code(), o.status(), o.total()))
                    .toList();
            bookings = bookingLifecyclePort.listRecentCustomerBookings(userId, 5).stream()
                    .map(b -> new BookingSnapshot(
                            b.code(),
                            b.serviceName(),
                            b.petName(),
                            b.status(),
                            VN_TIME_FORMATTER.format(b.startTime())
                    ))
                    .toList();
        }

        return new GroundingSnapshot(
                nowVn,
                products,
                services,
                branches,
                vouchers,
                groomerAvailability,
                isCustomer,
                membership,
                pets,
                orders,
                bookings
        );
    }

    public String buildSystemInstruction(GroundingSnapshot snapshot) {
        ZonedDateTime nowVn = snapshot.currentVnTime() != null
                ? snapshot.currentVnTime()
                : ZonedDateTime.now(clock).withZoneSameInstant(VN_ZONE);
        ZonedDateTime tomorrowVn = nowVn.plusDays(1);

        StringBuilder sb = new StringBuilder();
        sb.append("""
                Bạn là Mochai — trợ lý AI thân thiện của cửa hàng thú cưng & Spa Mochi Pet.
                Nhiệm vụ:
                - Trả lời tự nhiên, hữu ích các câu hỏi thường ngày của người dùng: hỏi ngày giờ hiện tại (theo [Thời gian thực tại Việt Nam]), chào hỏi, trò chuyện, kiến thức phổ thông, mẹo chăm sóc/dinh dưỡng/huấn luyện chó mèo hằng ngày, dịch thuật, tính toán và lời khuyên đời sống.
                - Tư vấn sản phẩm dinh dưỡng/phụ kiện, cảnh báo dị ứng, tư vấn dịch vụ Spa, lịch trống Groomer, mã giảm giá, hạng thành viên, chi nhánh và hỗ trợ tra cứu thông tin thú cưng/đơn hàng/lịch hẹn tại Mochi Pet bằng tiếng Việt có dấu, ngắn gọn và chính xác.
                Quy tắc bắt buộc:
                1. Đối với DỮ LIỆU CỬA HÀNG (giá, tồn kho, mã giảm giá, chi nhánh, lịch trống Groomer, trạng thái đơn/lịch Spa, hạng thành viên): CHỈ dùng thông tin có trong DỮ LIỆU THỰC TẾ bên dưới; tuyệt đối không tự bịa số liệu, sản phẩm hoặc khung giờ trống không tồn tại.
                2. Đối với câu hỏi thường ngày / kiến thức chung: trả lời chính xác, tự nhiên, lịch sự. Riêng thông tin trực tuyến thay đổi theo từng phút bên ngoài hệ thống (như thời tiết ngoài trời trực tiếp, tỷ giá, tin tức vừa diễn ra) nếu không có trong dữ liệu thì nói rõ Mochai chưa kết nối nguồn cập nhật trực tiếp và gợi ý cách xem nhanh, tuyệt đối không bịa đặt.
                3. Nếu khách hỏi về dị ứng hoặc bé cưng có thẻ dị ứng, ưu tiên gợi ý sản phẩm KHÔNG chứa thành phần dị ứng đó và còn tồn kho.
                4. Khi tư vấn sản phẩm cụ thể của cửa hàng, ghi rõ ĐÚNG TÊN sản phẩm trong danh sách để hệ thống tự tạo thẻ sản phẩm trực quan cho khách. Với câu hỏi thường ngày hoặc hỏi lịch Groomer không liên quan mua hàng, không cần chèn tên sản phẩm vào câu trả lời.
                5. Với yêu cầu hoàn tiền thủ công, khiếu nại giao hàng hoặc vấn đề cần nhân viên can thiệp, hướng dẫn khách bấm nút CSKH ở góc dưới màn hình.
                6. Trình bày súc tích (khoảng 3-6 dòng hoặc gạch đầu dòng ngắn), dễ đọc trên cửa sổ chat nhỏ.

                === THỜI GIAN THỰC TẠI VIỆT NAM (GMT+7) ===
                """);

        sb.append("- Hôm nay: ").append(vietnameseDayOfWeek(nowVn.getDayOfWeek()))
                .append(", ngày ").append(VN_DATE_FORMATTER.format(nowVn))
                .append(" · Giờ hiện tại: ").append(VN_CLOCK_FORMATTER.format(nowVn)).append("\n");
        sb.append("- Ngày mai: ").append(vietnameseDayOfWeek(tomorrowVn.getDayOfWeek()))
                .append(", ngày ").append(VN_DATE_FORMATTER.format(tomorrowVn)).append("\n");

        sb.append("\n=== DỮ LIỆU THỰC TẾ MOCHI PET ===\n");

        sb.append("\n[Sản phẩm đang mở bán]\n");
        if (snapshot.products().isEmpty()) {
            sb.append("- Hiện chưa có sản phẩm nào đang mở bán.\n");
        } else {
            for (ProductCardInfo p : snapshot.products()) {
                double rating = p.averageRating() != null ? p.averageRating() : 5.0d;
                long reviews = p.reviewCount() != null ? p.reviewCount() : 0L;
                sb.append("- ").append(p.name())
                        .append(" (slug: ").append(p.slug())
                        .append(", loại: ").append(p.categoryName())
                        .append(", đối tượng: ").append(p.targetSpecies()).append('/').append(p.targetAgeGroup())
                        .append(", giá: ").append(formatPriceRange(p.minPrice(), p.maxPrice()))
                        .append(", đánh giá: ").append(String.format(Locale.US, "%.1f★ (%d lượt)", rating, reviews))
                        .append(", tồn kho: ").append(p.totalStock() != null ? p.totalStock() : 0);
                if (p.allergenTags() != null && !p.allergenTags().isEmpty()) {
                    sb.append(", chứa dị ứng: ").append(String.join(", ", p.allergenTags()));
                } else {
                    sb.append(", không gắn cảnh báo dị ứng");
                }
                sb.append(")\n");
            }
        }

        sb.append("\n[Dịch vụ Spa & Lưu trú]\n");
        if (snapshot.services().isEmpty()) {
            sb.append("- Hiện chưa có dịch vụ đang mở.\n");
        } else {
            for (ServiceSummaryInfo s : snapshot.services()) {
                sb.append("- ").append(s.name())
                        .append(" (").append(s.type())
                        .append(", giá: ").append(formatPriceRange(s.minPrice(), s.maxPrice()))
                        .append(", từ ").append(s.minDurationMinutes() != null ? s.minDurationMinutes() : 30)
                        .append(" phút)\n");
            }
        }

        sb.append("\n[Lịch trống Groomer hôm nay & ngày mai]\n");
        if (snapshot.groomerAvailability().isEmpty()) {
            sb.append("- Chưa có dữ liệu ca làm việc của Groomer.\n");
        } else {
            for (DailyGroomerAvailability day : snapshot.groomerAvailability()) {
                sb.append(day.isToday() ? "Hôm nay" : "Ngày mai")
                        .append(" (").append(day.dayOfWeekLabel()).append(", ").append(day.dateLabel()).append("):\n");
                if (day.groomers().isEmpty()) {
                    sb.append("  • Không có Groomer nào xếp ca làm việc trong ngày này.\n");
                } else {
                    for (GroomerDaySchedule g : day.groomers()) {
                        sb.append("  • ").append(g.groomerName())
                                .append(" (Ca ").append(g.shiftWindow()).append("): ");
                        if (g.freeWindows().isEmpty()) {
                            sb.append("Đã kín lịch hoặc hết ca nhận khách");
                        } else {
                            sb.append("Còn trống ").append(String.join(", ", g.freeWindows()));
                        }
                        sb.append("\n");
                    }
                }
            }
        }

        sb.append("\n[Mã giảm giá đang khả dụng]\n");
        if (snapshot.vouchers().isEmpty()) {
            sb.append("- Hiện chưa có mã giảm giá đang mở.\n");
        } else {
            for (VoucherSummaryInfo v : snapshot.vouchers()) {
                String scopeLabel = "SHIPPING".equalsIgnoreCase(v.voucherType())
                        ? "[Mã vận chuyển]"
                        : "[Giảm giá đơn]";
                sb.append("- ").append(v.code()).append(" ").append(scopeLabel).append(": ").append(v.name())
                        .append(" (còn ").append(v.remainingQty()).append(" lượt)\n");
            }
        }

        sb.append("\n[Hệ thống chi nhánh]\n");
        for (BranchSummaryInfo b : snapshot.branches()) {
            sb.append("- ").append(b.name());
            if (b.isHeadquarters()) sb.append(" [Cơ sở chính]");
            sb.append(": ").append(b.address()).append(" · ĐT: ").append(b.phone()).append("\n");
        }

        if (snapshot.isCustomer()) {
            sb.append("\n[Hồ sơ khách hàng đang đăng nhập]\n");
            if (snapshot.membership() != null) {
                MembershipSnapshot m = snapshot.membership();
                sb.append("Hạng thành viên hiện tại: ").append(m.tierLabel())
                        .append(" (giảm ").append(m.discountPercent()).append("% đơn hàng & Spa, cộng dồn với Voucher)")
                        .append(" · Tổng chi tiêu trọn đời: ").append(formatVnd(m.totalSpent()));
                if (m.nextTierLabel() != null) {
                    sb.append(" · Còn thiếu ").append(formatVnd(m.remainingToNextTier()))
                            .append(" để lên hạng ").append(m.nextTierLabel());
                }
                sb.append("\n");
            }
            if (!snapshot.pets().isEmpty()) {
                sb.append("Thú cưng:\n");
                for (PetSnapshot pet : snapshot.pets()) {
                    sb.append("- ").append(pet.name()).append(" (").append(pet.species());
                    if (pet.breed() != null && !pet.breed().isBlank()) sb.append(", ").append(pet.breed());
                    if (pet.weightKg() != null) sb.append(", ").append(pet.weightKg()).append("kg");
                    if (!pet.allergens().isEmpty()) {
                        sb.append(", DỊ ỨNG: ").append(String.join(", ", pet.allergens()));
                    }
                    sb.append(")\n");
                }
            }
            if (!snapshot.orders().isEmpty()) {
                sb.append("Đơn hàng gần đây:\n");
                for (OrderSnapshot order : snapshot.orders()) {
                    sb.append("- #").append(order.code())
                            .append(" | Trạng thái: ").append(order.status())
                            .append(" | Tổng: ").append(formatVnd(order.total())).append("\n");
                }
            }
            if (!snapshot.bookings().isEmpty()) {
                sb.append("Lịch Spa gần đây:\n");
                for (BookingSnapshot booking : snapshot.bookings()) {
                    sb.append("- #").append(booking.code())
                            .append(" | ").append(booking.serviceName())
                            .append(" cho ").append(booking.petName())
                            .append(" | Lúc: ").append(booking.startTimeLabel())
                            .append(" | Trạng thái: ").append(booking.status()).append("\n");
                }
            }
        }

        return sb.toString();
    }

    public List<AssistantActionLink> suggestLinks(String userQuery, GroundingSnapshot snapshot) {
        String lower = userQuery == null ? "" : userQuery.toLowerCase(Locale.ROOT);
        Map<String, AssistantActionLink> links = new LinkedHashMap<>();

        for (ProductCardInfo p : snapshot.products()) {
            String pNameLower = p.name().toLowerCase(Locale.ROOT);
            String species = p.targetSpecies() != null ? p.targetSpecies() : "";
            if (containsAnyKeyword(lower, pNameLower)
                    || (lower.contains("mèo") && species.contains("CAT"))
                    || (lower.contains("chó") && species.contains("DOG"))) {
                links.putIfAbsent("/products/" + p.slug(),
                        new AssistantActionLink("Xem: " + truncate(p.name(), 28), "/products/" + p.slug()));
                if (links.size() >= 2) break;
            }
        }

        if (lower.contains("spa") || lower.contains("tắm") || lower.contains("cắt") || lower.contains("lịch")
                || lower.contains("groomer") || lower.contains("khung giờ") || lower.contains("còn trống")) {
            links.putIfAbsent("/services", new AssistantActionLink("Xem bảng giá Spa", "/services"));
            if (snapshot.isCustomer()) {
                links.putIfAbsent("/bookings/new", new AssistantActionLink("Đặt lịch Spa ngay", "/bookings/new"));
            }
        }

        if (snapshot.isCustomer() && (lower.contains("đơn") || lower.contains("giao"))) {
            links.putIfAbsent("/orders", new AssistantActionLink("Đơn hàng của tôi", "/orders"));
        }

        if (snapshot.isCustomer() && (lower.contains("bé") || lower.contains("thú cưng") || lower.contains("dị ứng"))) {
            links.putIfAbsent("/pets", new AssistantActionLink("Hồ sơ thú cưng", "/pets"));
        }

        if (links.isEmpty()) {
            links.put("/catalog", new AssistantActionLink("Khám phá cửa hàng", "/catalog"));
            links.put("/services", new AssistantActionLink("Đặt lịch Spa", "/services"));
        }

        return new ArrayList<>(links.values());
    }

    public List<AssistantProductCard> suggestProductCards(
            String userQuery,
            String replyText,
            GroundingSnapshot snapshot
    ) {
        if (snapshot.products().isEmpty()) {
            return List.of();
        }

        String lowerReply = replyText == null ? "" : replyText.toLowerCase(Locale.ROOT);
        String lowerQuery = userQuery == null ? "" : userQuery.toLowerCase(Locale.ROOT);

        List<AssistantProductCard> mentionedCards = new ArrayList<>();
        Map<Long, Integer> mentionOffsets = new LinkedHashMap<>();

        for (ProductCardInfo p : snapshot.products()) {
            String lowerName = p.name().toLowerCase(Locale.ROOT);
            int idx = lowerReply.indexOf(lowerName);
            if (idx < 0 && p.slug() != null) {
                idx = lowerReply.indexOf(p.slug().toLowerCase(Locale.ROOT));
            }
            if (idx >= 0) {
                mentionOffsets.put(p.id(), idx);
            }
        }

        if (!mentionOffsets.isEmpty()) {
            snapshot.products().stream()
                    .filter(p -> mentionOffsets.containsKey(p.id()))
                    .sorted(Comparator.comparingInt(p -> mentionOffsets.get(p.id())))
                    .limit(4)
                    .map(AssistantProductCard::from)
                    .forEach(mentionedCards::add);
            return mentionedCards;
        }

        boolean looksNonProductQuery = lowerQuery.contains("đơn hàng")
                || lowerQuery.contains("lịch spa")
                || lowerQuery.contains("đặt lịch")
                || lowerQuery.contains("bảng giá dịch vụ")
                || lowerQuery.contains("chi nhánh")
                || lowerQuery.contains("mã giảm giá")
                || lowerQuery.contains("voucher")
                || lowerQuery.contains("coupon")
                || lowerQuery.contains("groomer")
                || lowerQuery.contains("lịch trống")
                || lowerQuery.contains("còn trống")
                || lowerQuery.contains("khung giờ")
                || lowerQuery.contains("ngày bao nhiêu")
                || lowerQuery.contains("hôm nay ngày")
                || lowerQuery.contains("ngày mấy")
                || lowerQuery.contains("thứ mấy")
                || lowerQuery.contains("mấy giờ")
                || lowerQuery.contains("thời tiết")
                || lowerQuery.contains("xin chào")
                || lowerQuery.contains("cảm ơn")
                || lowerQuery.contains("bạn là ai");
        if (looksNonProductQuery) {
            return List.of();
        }

        return snapshot.products().stream()
                .filter(p -> p.totalStock() != null && p.totalStock() > 0)
                .filter(p -> scoreProductMatch(p, lowerQuery) > 0)
                .sorted(Comparator.comparingInt((ProductCardInfo p) -> scoreProductMatch(p, lowerQuery)).reversed())
                .limit(4)
                .map(AssistantProductCard::from)
                .toList();
    }

    public String buildLocalFallbackReply(String userMessage, GroundingSnapshot snapshot) {
        String lower = userMessage == null ? "" : userMessage.toLowerCase(Locale.ROOT).trim();
        StringBuilder reply = new StringBuilder();
        ZonedDateTime nowVn = snapshot.currentVnTime() != null
                ? snapshot.currentVnTime()
                : ZonedDateTime.now(clock).withZoneSameInstant(VN_ZONE);

        if (lower.contains("đơn") && snapshot.isCustomer()) {
            if (snapshot.orders().isEmpty()) {
                reply.append("Bạn chưa có đơn hàng nào tại Mochi Pet. Bạn có thể chọn mua sản phẩm tại mục Cửa hàng nhé.");
            } else {
                reply.append("Đơn hàng gần nhất của bạn:\n");
                snapshot.orders().stream().limit(3).forEach(o ->
                        reply.append("• #").append(o.code()).append(" — Trạng thái: ").append(o.status())
                                .append(" (").append(formatVnd(o.total())).append(")\n"));
            }
            return reply.toString().trim();
        }

        if (containsAnyPhrase(lower, "groomer", "lịch trống", "còn trống", "khung giờ", "ca làm", "rảnh")) {
            appendGroomerAvailabilityReply(reply, snapshot);
            return reply.toString().trim();
        }

        if ((lower.contains("lịch") || lower.contains("spa") || lower.contains("tắm") || lower.contains("cắt"))
                && !snapshot.services().isEmpty()) {
            reply.append("Hiện Mochi Pet đang mở các dịch vụ Spa nổi bật:\n");
            snapshot.services().stream().limit(4).forEach(s ->
                    reply.append("• ").append(s.name()).append(": ")
                            .append(formatPriceRange(s.minPrice(), s.maxPrice())).append("\n"));
            appendTodayAvailabilitySummaryLine(reply, snapshot);
            if (snapshot.isCustomer() && !snapshot.bookings().isEmpty()) {
                BookingSnapshot latest = snapshot.bookings().getFirst();
                reply.append("\nLịch gần nhất của bạn: #").append(latest.code())
                        .append(" (").append(latest.serviceName()).append(" cho ").append(latest.petName())
                        .append(" lúc ").append(latest.startTimeLabel()).append(" — ").append(latest.status()).append(").");
            }
            return reply.toString().trim();
        }

        if (containsAnyPhrase(lower, "ngày bao nhiêu", "hôm nay ngày", "ngày mấy", "mấy giờ", "thứ mấy", "bây giờ là")) {
            return String.format(
                    "Hôm nay là %s, ngày %s (bây giờ là %s theo giờ Việt Nam). Bạn cần Mochai hỗ trợ tư vấn sản phẩm, kiểm tra lịch trống Spa hay đơn hàng nào không?",
                    vietnameseDayOfWeek(nowVn.getDayOfWeek()),
                    VN_DATE_FORMATTER.format(nowVn),
                    VN_CLOCK_FORMATTER.format(nowVn)
            );
        }

        if (containsAnyPhrase(lower, "xin chào", "chào bạn", "hello", "bạn là ai", "cảm ơn", "thanks")
                || lower.equals("hi")
                || lower.equals("chào")) {
            return String.format(
                    "Xin chào! Mình là Mochai — trợ lý AI của Mochi Pet. Hôm nay là %s (%s). Bạn có thể hỏi mình chuyện thường ngày, mẹo chăm sóc thú cưng, sản phẩm phù hợp, lịch trống Groomer hoặc mã giảm giá nhé!",
                    vietnameseDayOfWeek(nowVn.getDayOfWeek()),
                    VN_DATE_FORMATTER.format(nowVn)
            );
        }

        if (lower.contains("giảm giá") || lower.contains("voucher") || lower.contains("coupon") || lower.contains("mã")) {
            if (snapshot.vouchers().isEmpty()) {
                reply.append("Hiện chưa có mã giảm giá nào đang mở.");
            } else {
                reply.append("Các mã giảm giá đang áp dụng tại Mochi Pet:\n");
                snapshot.vouchers().stream().limit(4).forEach(v -> {
                    String scopeLabel = "SHIPPING".equalsIgnoreCase(v.voucherType())
                            ? "Phí vận chuyển"
                            : "Đơn hàng";
                    reply.append("• ").append(v.code()).append(" [").append(scopeLabel).append("] — ").append(v.name())
                            .append(" (còn ").append(v.remainingQty()).append(" lượt)\n");
                });
            }
            return reply.toString().trim();
        }

        if (lower.contains("chi nhánh") || lower.contains("địa chỉ") || lower.contains("cửa hàng ở đâu")) {
            reply.append("Hệ thống chi nhánh Mochi Pet đang hoạt động:\n");
            snapshot.branches().forEach(b ->
                    reply.append("• ").append(b.name()).append(": ").append(b.address())
                            .append(" (ĐT: ").append(b.phone()).append(")\n"));
            return reply.toString().trim();
        }

        List<String> excludedTags = new ArrayList<>();
        for (Map.Entry<String, String> entry : ALLERGEN_ALIASES.entrySet()) {
            if (lower.contains("dị ứng " + entry.getKey()) || lower.contains("không " + entry.getKey())) {
                excludedTags.add(entry.getKey());
                excludedTags.add(entry.getValue());
            }
        }
        if (snapshot.isCustomer()) {
            for (PetSnapshot pet : snapshot.pets()) {
                excludedTags.addAll(pet.allergens().stream().map(a -> a.toLowerCase(Locale.ROOT)).toList());
            }
        }

        List<ProductCardInfo> eligible = snapshot.products().stream()
                .filter(p -> p.totalStock() != null && p.totalStock() > 0)
                .filter(p -> !hasMatchingAllergen(p.allergenTags(), excludedTags))
                .toList();

        List<ProductCardInfo> scoredMatches = eligible.stream()
                .filter(p -> scoreProductMatch(p, lower) > 0)
                .sorted(Comparator.comparingInt((ProductCardInfo p) -> scoreProductMatch(p, lower)).reversed())
                .limit(4)
                .toList();

        boolean explicitProductIntent = containsAnyPhrase(
                lower,
                "sản phẩm", "mua", "gợi ý", "tư vấn", "dị ứng", "thức ăn", "đồ ăn",
                "hạt", "pate", "sữa tắm", "cát", "đồ chơi", "phụ kiện", "thú cưng", "chó", "mèo"
        );

        if (scoredMatches.isEmpty() && !explicitProductIntent) {
            return String.format(
                    "Hôm nay là %s, ngày %s (%s). Hiện hệ thống đang ở chế độ trả lời nhanh theo dữ liệu cửa hàng; bạn có thể hỏi về sản phẩm, dị ứng thú cưng, lịch trống Groomer, bảng giá Spa, mã giảm giá hoặc chi nhánh Mochi Pet nhé!",
                    vietnameseDayOfWeek(nowVn.getDayOfWeek()),
                    VN_DATE_FORMATTER.format(nowVn),
                    VN_CLOCK_FORMATTER.format(nowVn)
            );
        }

        List<ProductCardInfo> matches = scoredMatches.isEmpty()
                ? eligible.stream().limit(4).toList()
                : scoredMatches;

        if (!matches.isEmpty()) {
            reply.append("Gợi ý sản phẩm phù hợp và còn hàng tại Mochi Pet:\n");
            for (ProductCardInfo p : matches) {
                reply.append("• ").append(p.name()).append(" — ")
                        .append(formatPriceRange(p.minPrice(), p.maxPrice()))
                        .append(" (còn ").append(p.totalStock()).append(")\n");
            }
            if (!excludedTags.isEmpty()) {
                reply.append("Đã tự động lọc tránh thành phần dị ứng liên quan.");
            }
        } else {
            reply.append("Mochi Pet có đầy đủ thức ăn dinh dưỡng, phụ kiện và dịch vụ Spa cho chó mèo. Bạn có thể hỏi về sản phẩm, dị ứng thú cưng, bảng giá Spa, lịch trống Groomer, mã giảm giá hoặc chi nhánh nhé!");
        }
        return reply.toString().trim();
    }

    private List<DailyGroomerAvailability> captureGroomerAvailability(
            ZonedDateTime nowVn,
            List<ServiceSummaryInfo> services
    ) {
        if (bookingLifecyclePort == null || identityPort == null) {
            return List.of();
        }
        int minServiceDuration = Math.max(
                SLOT_STEP_MINUTES,
                services.stream()
                        .map(ServiceSummaryInfo::minDurationMinutes)
                        .filter(Objects::nonNull)
                        .min(Integer::compareTo)
                        .orElse(60)
        );
        Instant minBookableInstant = nowVn.toInstant().plus(MIN_BOOKING_LEAD_MINUTES, ChronoUnit.MINUTES);
        Map<Long, UserSnapshot> activeGroomersById = identityPort
                .findUsersByRoleAndStatus(UserRole.GROOMER, UserStatus.ACTIVE)
                .stream()
                .collect(Collectors.toMap(UserSnapshot::id, Function.identity()));
        List<DailyGroomerAvailability> days = new ArrayList<>();

        for (int offset = 0; offset <= 1; offset++) {
            LocalDate date = nowVn.toLocalDate().plusDays(offset);
            short dayOfWeek = (short) date.getDayOfWeek().getValue();
            List<GroomerShiftWindow> shifts = bookingLifecyclePort.listShiftsByDayOfWeek(dayOfWeek)
                    .stream()
                    .filter(s -> activeGroomersById.containsKey(s.staffId()))
                    .toList();

            if (shifts.isEmpty()) {
                days.add(new DailyGroomerAvailability(
                        VN_DATE_FORMATTER.format(date),
                        vietnameseDayOfWeek(date.getDayOfWeek()),
                        offset == 0,
                        List.of()
                ));
                continue;
            }

            List<Long> groomerIds = shifts.stream()
                    .map(GroomerShiftWindow::staffId)
                    .distinct()
                    .toList();
            Instant dayStart = date.atStartOfDay(VN_ZONE).toInstant();
            Instant dayEnd = date.plusDays(1).atStartOfDay(VN_ZONE).toInstant();
            Map<Long, List<GroomerBusyWindow>> activeBookingsByGroomer = bookingLifecyclePort
                    .listActiveOverlappingBookings(groomerIds, dayStart, dayEnd)
                    .stream()
                    .collect(Collectors.groupingBy(GroomerBusyWindow::groomerId));

            List<GroomerDaySchedule> schedules = new ArrayList<>();
            for (GroomerShiftWindow shift : shifts) {
                UserSnapshot groomer = activeGroomersById.get(shift.staffId());
                if (groomer == null) {
                    continue;
                }
                List<GroomerBusyWindow> groomerBookings = activeBookingsByGroomer.getOrDefault(groomer.id(), List.of());
                List<String> freeWindows = extractFreeWindows(
                        date,
                        shift,
                        groomerBookings,
                        minBookableInstant,
                        minServiceDuration
                );
                String shiftWindow = VN_CLOCK_FORMATTER.format(shift.startTime())
                        + "-" + VN_CLOCK_FORMATTER.format(shift.endTime());
                schedules.add(new GroomerDaySchedule(groomer.fullName(), shiftWindow, freeWindows));
            }
            days.add(new DailyGroomerAvailability(
                    VN_DATE_FORMATTER.format(date),
                    vietnameseDayOfWeek(date.getDayOfWeek()),
                    offset == 0,
                    schedules
            ));
        }

        return days;
    }

    private static List<String> extractFreeWindows(
            LocalDate date,
            GroomerShiftWindow shift,
            List<GroomerBusyWindow> groomerBookings,
            Instant minBookableInstant,
            int minServiceDurationMinutes
    ) {
        LocalDateTime shiftStart = date.atTime(shift.startTime());
        LocalDateTime shiftEnd = date.atTime(shift.endTime());
        List<String> windows = new ArrayList<>();
        LocalTime runStart = null;
        LocalTime runEnd = null;

        for (LocalDateTime cursor = shiftStart;
                !cursor.plusMinutes(SLOT_STEP_MINUTES).isAfter(shiftEnd);
                cursor = cursor.plusMinutes(SLOT_STEP_MINUTES)) {
            Instant blockStart = cursor.atZone(VN_ZONE).toInstant();
            Instant blockEnd = blockStart.plus(SLOT_STEP_MINUTES, ChronoUnit.MINUTES);
            boolean open = !blockStart.isBefore(minBookableInstant)
                    && !hasOverlappingBooking(groomerBookings, blockStart, blockEnd);

            if (open) {
                if (runStart == null) {
                    runStart = cursor.toLocalTime();
                }
                runEnd = cursor.plusMinutes(SLOT_STEP_MINUTES).toLocalTime();
            } else if (runStart != null) {
                if (ChronoUnit.MINUTES.between(runStart, runEnd) >= minServiceDurationMinutes) {
                    windows.add(VN_CLOCK_FORMATTER.format(runStart) + "-" + VN_CLOCK_FORMATTER.format(runEnd));
                }
                runStart = null;
                runEnd = null;
            }
        }

        if (runStart != null && ChronoUnit.MINUTES.between(runStart, runEnd) >= minServiceDurationMinutes) {
            windows.add(VN_CLOCK_FORMATTER.format(runStart) + "-" + VN_CLOCK_FORMATTER.format(runEnd));
        }
        return windows;
    }

    private static boolean hasOverlappingBooking(List<GroomerBusyWindow> bookings, Instant slotStart, Instant slotEnd) {
        return bookings.stream()
                .anyMatch(b -> b.startTime().isBefore(slotEnd) && b.endTime().isAfter(slotStart));
    }

    private static void appendGroomerAvailabilityReply(StringBuilder reply, GroundingSnapshot snapshot) {
        if (snapshot.groomerAvailability().isEmpty()) {
            reply.append("Hiện chưa có dữ liệu ca làm việc của Groomer. Bạn vui lòng xem trực tiếp ở mục Lịch Spa nhé.");
            return;
        }
        reply.append("Lịch làm việc & khung giờ trống của Groomer:\n");
        for (DailyGroomerAvailability day : snapshot.groomerAvailability()) {
            reply.append("• ").append(day.isToday() ? "Hôm nay" : "Ngày mai")
                    .append(" (").append(day.dateLabel()).append("): ");
            if (day.groomers().isEmpty()) {
                reply.append("Chưa có Groomer xếp ca.\n");
            } else {
                reply.append("\n");
                for (GroomerDaySchedule g : day.groomers()) {
                    reply.append("  - ").append(g.groomerName())
                            .append(" (ca ").append(g.shiftWindow()).append("): ");
                    if (g.freeWindows().isEmpty()) {
                        reply.append("đã kín lịch hoặc hết ca nhận khách\n");
                    } else {
                        reply.append("còn trống ").append(String.join(", ", g.freeWindows())).append("\n");
                    }
                }
            }
        }
    }

    private static void appendTodayAvailabilitySummaryLine(StringBuilder reply, GroundingSnapshot snapshot) {
        snapshot.groomerAvailability().stream()
                .filter(DailyGroomerAvailability::isToday)
                .findFirst()
                .ifPresent(today -> {
                    List<String> availableNames = today.groomers().stream()
                            .filter(g -> !g.freeWindows().isEmpty())
                            .map(g -> g.groomerName() + " (" + String.join(", ", g.freeWindows()) + ")")
                            .toList();
                    if (!availableNames.isEmpty()) {
                        reply.append("\nGroomer còn lịch trống hôm nay: ")
                                .append(String.join("; ", availableNames)).append(".");
                    }
                });
    }

    private static String vietnameseDayOfWeek(DayOfWeek dayOfWeek) {
        return switch (dayOfWeek) {
            case MONDAY -> "Thứ Hai";
            case TUESDAY -> "Thứ Ba";
            case WEDNESDAY -> "Thứ Tư";
            case THURSDAY -> "Thứ Năm";
            case FRIDAY -> "Thứ Sáu";
            case SATURDAY -> "Thứ Bảy";
            case SUNDAY -> "Chủ Nhật";
        };
    }

    private static boolean containsAnyPhrase(String text, String... phrases) {
        if (text == null || text.isBlank()) {
            return false;
        }
        for (String phrase : phrases) {
            if (text.contains(phrase)) {
                return true;
            }
        }
        return false;
    }

    private static int scoreProductMatch(ProductCardInfo p, String lowerQuery) {
        if (lowerQuery == null || lowerQuery.isBlank()) {
            return 0;
        }
        int score = 0;
        String haystack = (p.name() + " " + p.categoryName() + " "
                + (p.brandName() != null ? p.brandName() : "")).toLowerCase(Locale.ROOT);
        String species = p.targetSpecies() != null ? p.targetSpecies() : "";

        if (lowerQuery.contains("mèo") && species.contains("CAT")) {
            score += 3;
        }
        if (lowerQuery.contains("chó") && species.contains("DOG")) {
            score += 3;
        }
        if (lowerQuery.contains("đồ chơi")
                && (haystack.contains("đồ chơi")
                || haystack.contains("cần câu")
                || haystack.contains("trụ cào")
                || haystack.contains("bóng"))) {
            score += 6;
        }
        for (String token : lowerQuery.split("[\\s,.;?!]+")) {
            if (token.length() >= 3 && !token.equals("cho") && !token.equals("cần")
                    && !token.equals("tôi") && !token.equals("bạn") && haystack.contains(token)) {
                score += 4;
            }
        }
        return score;
    }

    private static boolean hasMatchingAllergen(List<String> productTags, List<String> excluded) {
        if (productTags == null || productTags.isEmpty() || excluded.isEmpty()) {
            return false;
        }
        for (String tag : productTags) {
            String lowerTag = tag.toLowerCase(Locale.ROOT);
            for (String ex : excluded) {
                if (lowerTag.contains(ex) || ex.contains(lowerTag)) {
                    return true;
                }
            }
        }
        return false;
    }

    private static boolean containsAnyKeyword(String userQueryLower, String productNameLower) {
        for (String token : productNameLower.split("\\s+")) {
            if (token.length() >= 4 && userQueryLower.contains(token)) {
                return true;
            }
        }
        return false;
    }

    private static PetSnapshot toPetSnapshot(IdentityPort.PetSnapshot pet) {
        List<String> allergens = new ArrayList<>();
        if (pet.allergenTags() != null) {
            allergens.addAll(pet.allergenTags());
        }
        if (pet.allergies() != null && !pet.allergies().isBlank()) {
            allergens.add(pet.allergies());
        }
        return new PetSnapshot(
                pet.name(),
                pet.species() != null ? pet.species().name() : "",
                pet.breed(),
                pet.weightKg() != null ? pet.weightKg().toPlainString() : null,
                Set.copyOf(allergens).stream().toList()
        );
    }

    private static String formatPriceRange(Long minPrice, Long maxPrice) {
        if (minPrice == null) return "Liên hệ";
        if (maxPrice == null || minPrice.equals(maxPrice)) return formatVnd(minPrice);
        return formatVnd(minPrice) + " - " + formatVnd(maxPrice);
    }

    private static String formatVnd(Long amount) {
        if (amount == null) return "0 đ";
        NumberFormat nf = NumberFormat.getInstance(Locale.forLanguageTag("vi-VN"));
        return nf.format(amount) + " đ";
    }

    private static String truncate(String value, int maxLen) {
        if (value == null || value.length() <= maxLen) return value;
        return value.substring(0, maxLen - 1) + "…";
    }

    public record PetSnapshot(
            String name,
            String species,
            String breed,
            String weightKg,
            List<String> allergens
    ) {
    }

    public record OrderSnapshot(
            String code,
            String status,
            Long total
    ) {
    }

    public record BookingSnapshot(
            String code,
            String serviceName,
            String petName,
            String status,
            String startTimeLabel
    ) {
    }

    public record MembershipSnapshot(
            String tierLabel,
            int discountPercent,
            long totalSpent,
            String nextTierLabel,
            long remainingToNextTier
    ) {
    }

    public record GroomerDaySchedule(
            String groomerName,
            String shiftWindow,
            List<String> freeWindows
    ) {
    }

    public record DailyGroomerAvailability(
            String dateLabel,
            String dayOfWeekLabel,
            boolean isToday,
            List<GroomerDaySchedule> groomers
    ) {
    }

    public record GroundingSnapshot(
            ZonedDateTime currentVnTime,
            List<ProductCardInfo> products,
            List<ServiceSummaryInfo> services,
            List<BranchSummaryInfo> branches,
            List<VoucherSummaryInfo> vouchers,
            List<DailyGroomerAvailability> groomerAvailability,
            boolean isCustomer,
            MembershipSnapshot membership,
            List<PetSnapshot> pets,
            List<OrderSnapshot> orders,
            List<BookingSnapshot> bookings
    ) {
        public GroundingSnapshot(
                List<ProductCardInfo> products,
                List<ServiceSummaryInfo> services,
                List<BranchSummaryInfo> branches,
                List<VoucherSummaryInfo> vouchers,
                boolean isCustomer,
                MembershipSnapshot membership,
                List<PetSnapshot> pets,
                List<OrderSnapshot> orders,
                List<BookingSnapshot> bookings
        ) {
            this(null, products, services, branches, vouchers, List.of(), isCustomer, membership, pets, orders, bookings);
        }

        public GroundingSnapshot(
                List<ProductCardInfo> products,
                List<ServiceSummaryInfo> services,
                List<BranchSummaryInfo> branches,
                List<VoucherSummaryInfo> vouchers,
                boolean isCustomer,
                List<PetSnapshot> pets,
                List<OrderSnapshot> orders,
                List<BookingSnapshot> bookings
        ) {
            this(null, products, services, branches, vouchers, List.of(), isCustomer, null, pets, orders, bookings);
        }
    }
}
