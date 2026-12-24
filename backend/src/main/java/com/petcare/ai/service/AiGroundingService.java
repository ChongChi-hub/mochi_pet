package com.petcare.ai.service;

import com.petcare.ai.dto.AssistantActionLink;
import com.petcare.ai.dto.AssistantProductCard;
import com.petcare.booking.domain.Booking;
import com.petcare.booking.dto.ServiceSummaryResponse;
import com.petcare.booking.repository.BookingRepository;
import com.petcare.booking.service.ServiceCatalogService;
import com.petcare.branch.dto.BranchResponse;
import com.petcare.branch.service.StoreBranchService;
import com.petcare.catalog.dto.ProductSummaryResponse;
import com.petcare.catalog.service.PublicCatalogService;
import com.petcare.common.security.AuthPrincipal;
import com.petcare.order.domain.Order;
import com.petcare.order.repository.OrderRepository;
import com.petcare.pet.domain.Pet;
import com.petcare.pet.repository.PetRepository;
import com.petcare.user.domain.MembershipTier;
import com.petcare.user.domain.User;
import com.petcare.user.domain.UserRole;
import com.petcare.user.repository.UserRepository;
import com.petcare.voucher.dto.VoucherResponse;
import com.petcare.voucher.service.VoucherService;
import java.text.NumberFormat;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Retrieves real-time PostgreSQL storefront and customer context to ground AI Assistant responses.
 */
@Service
public class AiGroundingService {

    private static final ZoneId VN_ZONE = ZoneId.of("Asia/Ho_Chi_Minh");
    private static final DateTimeFormatter VN_TIME_FORMATTER =
            DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm").withZone(VN_ZONE);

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

    private final PublicCatalogService publicCatalogService;
    private final ServiceCatalogService serviceCatalogService;
    private final StoreBranchService storeBranchService;
    private final VoucherService voucherService;
    private final PetRepository petRepository;
    private final OrderRepository orderRepository;
    private final BookingRepository bookingRepository;
    private final UserRepository userRepository;

    public AiGroundingService(
            PublicCatalogService publicCatalogService,
            ServiceCatalogService serviceCatalogService,
            StoreBranchService storeBranchService,
            VoucherService voucherService,
            PetRepository petRepository,
            OrderRepository orderRepository,
            BookingRepository bookingRepository,
            UserRepository userRepository
    ) {
        this.publicCatalogService = publicCatalogService;
        this.serviceCatalogService = serviceCatalogService;
        this.storeBranchService = storeBranchService;
        this.voucherService = voucherService;
        this.petRepository = petRepository;
        this.orderRepository = orderRepository;
        this.bookingRepository = bookingRepository;
        this.userRepository = userRepository;
    }

    @Transactional(readOnly = true)
    public GroundingSnapshot captureSnapshot(AuthPrincipal principal) {
        List<ProductSummaryResponse> products = publicCatalogService
                .listProducts(null, null, null, null, null, null, null, null, "newest", 0, 25)
                .getContent();
        List<ServiceSummaryResponse> services = serviceCatalogService.listPublicServices(null);
        List<BranchResponse> branches = storeBranchService.listActiveBranches();
        List<VoucherResponse> vouchers = voucherService.listAvailableVouchers();

        boolean isCustomer = principal != null && principal.role() == UserRole.CUSTOMER;
        List<PetSnapshot> pets = List.of();
        List<OrderSnapshot> orders = List.of();
        List<BookingSnapshot> bookings = List.of();
        MembershipSnapshot membership = null;

        if (isCustomer) {
            Long userId = principal.userId();
            User customer = userRepository.findById(userId).orElse(null);
            if (customer != null) {
                MembershipTier currentTier = customer.getMembershipTier();
                MembershipTier nextTier = currentTier.nextTier();
                long totalSpent = customer.getTotalSpent();
                long remaining = nextTier != null ? Math.max(0L, nextTier.getMinSpendVnd() - totalSpent) : 0L;
                membership = new MembershipSnapshot(
                        currentTier.getLabelVi(),
                        currentTier.getDiscountPercent(),
                        totalSpent,
                        nextTier != null ? nextTier.getLabelVi() : null,
                        remaining
                );
            }
            pets = petRepository.findByOwnerIdAndDeletedAtIsNullOrderByCreatedAtDesc(userId).stream()
                    .limit(6)
                    .map(AiGroundingService::toPetSnapshot)
                    .toList();
            orders = orderRepository.findByUserIdOrderByCreatedAtDescIdDesc(userId, PageRequest.of(0, 5))
                    .getContent().stream()
                    .map(o -> new OrderSnapshot(o.getCode(), o.getStatus().name(), o.getTotal()))
                    .toList();
            bookings = bookingRepository.findByCustomerIdOrderByStartTimeDescIdDesc(userId, PageRequest.of(0, 5))
                    .getContent().stream()
                    .map(b -> new BookingSnapshot(
                            b.getCode(),
                            b.getService().getName(),
                            b.getPet().getName(),
                            b.getStatus().name(),
                            VN_TIME_FORMATTER.format(b.getStartTime())
                    ))
                    .toList();
        }

        return new GroundingSnapshot(products, services, branches, vouchers, isCustomer, membership, pets, orders, bookings);
    }

    public String buildSystemInstruction(GroundingSnapshot snapshot) {
        StringBuilder sb = new StringBuilder();
        sb.append("""
                Bạn là Mochai — trợ lý AI chính thức của cửa hàng thú cưng & Spa Mochi Pet.
                Nhiệm vụ: tư vấn sản phẩm dinh dưỡng/phụ kiện, cảnh báo dị ứng, tư vấn dịch vụ Spa, mã giảm giá, chi nhánh và hỗ trợ tra cứu thông tin thú cưng/đơn hàng/lịch hẹn cho khách hàng bằng tiếng Việt có dấu, thân thiện, ngắn gọn và chính xác.
                Quy tắc bắt buộc:
                1. Chỉ dùng giá, tồn kho, mã giảm giá, chi nhánh và trạng thái đơn/lịch có trong DỮ LIỆU THỰC TẾ bên dưới; tuyệt đối không tự bịa số liệu hoặc sản phẩm không tồn tại.
                2. Nếu khách hỏi về dị ứng hoặc bé cưng có thẻ dị ứng, hãy ưu tiên gợi ý sản phẩm KHÔNG chứa thành phần dị ứng đó và còn tồn kho.
                3. Khi tư vấn sản phẩm, hãy ghi rõ ĐÚNG TÊN sản phẩm trong danh sách để hệ thống tự tạo thẻ sản phẩm trực quan cho khách.
                4. Với yêu cầu hoàn tiền thủ công, khiếu nại giao hàng hoặc vấn đề cần nhân viên can thiệp, hướng dẫn khách bấm nút CSKH ở góc dưới màn hình.
                5. Trình bày súc tích (khoảng 3-6 dòng hoặc gạch đầu dòng ngắn), dễ đọc trên cửa sổ chat nhỏ.

                === DỮ LIỆU THỰC TẾ MOCHI PET ===
                """);

        sb.append("\n[Sản phẩm đang mở bán]\n");
        if (snapshot.products().isEmpty()) {
            sb.append("- Hiện chưa có sản phẩm nào đang mở bán.\n");
        } else {
            for (ProductSummaryResponse p : snapshot.products()) {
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
            for (ServiceSummaryResponse s : snapshot.services()) {
                sb.append("- ").append(s.name())
                        .append(" (").append(s.type())
                        .append(", giá: ").append(formatPriceRange(s.minPrice(), s.maxPrice()))
                        .append(", từ ").append(s.minDurationMinutes() != null ? s.minDurationMinutes() : 30)
                        .append(" phút)\n");
            }
        }

        sb.append("\n[Mã giảm giá đang khả dụng]\n");
        if (snapshot.vouchers().isEmpty()) {
            sb.append("- Hiện chưa có mã giảm giá đang mở.\n");
        } else {
            for (VoucherResponse v : snapshot.vouchers()) {
                String scopeLabel = v.voucherScope() == com.petcare.voucher.domain.VoucherScope.SHIPPING
                        ? "[Mã vận chuyển]"
                        : "[Giảm giá đơn]";
                sb.append("- ").append(v.code()).append(" ").append(scopeLabel).append(": ").append(v.name())
                        .append(" (còn ").append(v.remainingCount()).append(" lượt)\n");
            }
        }

        sb.append("\n[Hệ thống chi nhánh]\n");
        for (BranchResponse b : snapshot.branches()) {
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

        for (ProductSummaryResponse p : snapshot.products()) {
            String pNameLower = p.name().toLowerCase(Locale.ROOT);
            if (containsAnyKeyword(lower, pNameLower)
                    || (lower.contains("mèo") && p.targetSpecies().name().contains("CAT"))
                    || (lower.contains("chó") && p.targetSpecies().name().contains("DOG"))) {
                links.putIfAbsent("/products/" + p.slug(),
                        new AssistantActionLink("Xem: " + truncate(p.name(), 28), "/products/" + p.slug()));
                if (links.size() >= 2) break;
            }
        }

        if (lower.contains("spa") || lower.contains("tắm") || lower.contains("cắt") || lower.contains("lịch")) {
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
            links.put("/products", new AssistantActionLink("Khám phá Cửa hàng", "/products"));
            links.put("/services", new AssistantActionLink("Dịch vụ Spa", "/services"));
        }

        return links.values().stream().limit(3).toList();
    }

    /**
     * Builds visual product cards for products explicitly mentioned in the AI reply
     * (preserving mention order) or matched against the user's product query.
     */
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

        for (ProductSummaryResponse p : snapshot.products()) {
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
                || lowerQuery.contains("coupon");
        if (looksNonProductQuery) {
            return List.of();
        }

        return snapshot.products().stream()
                .filter(p -> p.totalStock() != null && p.totalStock() > 0)
                .filter(p -> scoreProductMatch(p, lowerQuery) > 0)
                .sorted(Comparator.comparingInt((ProductSummaryResponse p) -> scoreProductMatch(p, lowerQuery)).reversed())
                .limit(4)
                .map(AssistantProductCard::from)
                .toList();
    }

    public String buildLocalFallbackReply(String userMessage, GroundingSnapshot snapshot) {
        String lower = userMessage == null ? "" : userMessage.toLowerCase(Locale.ROOT);
        StringBuilder reply = new StringBuilder();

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

        if ((lower.contains("lịch") || lower.contains("spa") || lower.contains("tắm") || lower.contains("cắt"))
                && !snapshot.services().isEmpty()) {
            reply.append("Hiện Mochi Pet đang mở các dịch vụ Spa nổi bật:\n");
            snapshot.services().stream().limit(4).forEach(s ->
                    reply.append("• ").append(s.name()).append(": ")
                            .append(formatPriceRange(s.minPrice(), s.maxPrice())).append("\n"));
            if (snapshot.isCustomer() && !snapshot.bookings().isEmpty()) {
                BookingSnapshot latest = snapshot.bookings().getFirst();
                reply.append("\nLịch gần nhất của bạn: #").append(latest.code())
                        .append(" (").append(latest.serviceName()).append(" cho ").append(latest.petName())
                        .append(" lúc ").append(latest.startTimeLabel()).append(" — ").append(latest.status()).append(").");
            }
            return reply.toString().trim();
        }

        if (lower.contains("giảm giá") || lower.contains("voucher") || lower.contains("coupon") || lower.contains("mã")) {
            if (snapshot.vouchers().isEmpty()) {
                reply.append("Hiện chưa có mã giảm giá nào đang mở.");
            } else {
                reply.append("Các mã giảm giá đang áp dụng tại Mochi Pet:\n");
                snapshot.vouchers().stream().limit(4).forEach(v -> {
                    String scopeLabel = v.voucherScope() == com.petcare.voucher.domain.VoucherScope.SHIPPING
                            ? "Phí vận chuyển"
                            : "Đơn hàng";
                    reply.append("• ").append(v.code()).append(" [").append(scopeLabel).append("] — ").append(v.name())
                            .append(" (còn ").append(v.remainingCount()).append(" lượt)\n");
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

        // Default product & allergy recommendation based on DB catalog + customer pet allergens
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

        List<ProductSummaryResponse> eligible = snapshot.products().stream()
                .filter(p -> p.totalStock() != null && p.totalStock() > 0)
                .filter(p -> !hasMatchingAllergen(p.allergenTags(), excludedTags))
                .toList();

        List<ProductSummaryResponse> scoredMatches = eligible.stream()
                .filter(p -> scoreProductMatch(p, lower) > 0)
                .sorted(Comparator.comparingInt((ProductSummaryResponse p) -> scoreProductMatch(p, lower)).reversed())
                .limit(4)
                .toList();

        List<ProductSummaryResponse> matches = scoredMatches.isEmpty()
                ? eligible.stream().limit(4).toList()
                : scoredMatches;

        if (!matches.isEmpty()) {
            reply.append("Gợi ý sản phẩm phù hợp và còn hàng tại Mochi Pet:\n");
            for (ProductSummaryResponse p : matches) {
                reply.append("• ").append(p.name()).append(" — ")
                        .append(formatPriceRange(p.minPrice(), p.maxPrice()))
                        .append(" (còn ").append(p.totalStock()).append(")\n");
            }
            if (!excludedTags.isEmpty()) {
                reply.append("Đã tự động lọc tránh thành phần dị ứng liên quan.");
            }
        } else {
            reply.append("Mochi Pet có đầy đủ thức ăn dinh dưỡng, phụ kiện và dịch vụ Spa cho chó mèo. Bạn có thể hỏi về sản phẩm, dị ứng thú cưng, bảng giá Spa, mã giảm giá hoặc chi nhánh nhé!");
        }
        return reply.toString().trim();
    }

    private static int scoreProductMatch(ProductSummaryResponse p, String lowerQuery) {
        if (lowerQuery == null || lowerQuery.isBlank()) {
            return 0;
        }
        int score = 0;
        String haystack = (p.name() + " " + p.categoryName() + " "
                + (p.brandName() != null ? p.brandName() : "")).toLowerCase(Locale.ROOT);

        if (lowerQuery.contains("mèo") && p.targetSpecies().name().contains("CAT")) {
            score += 3;
        }
        if (lowerQuery.contains("chó") && p.targetSpecies().name().contains("DOG")) {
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

    private static PetSnapshot toPetSnapshot(Pet pet) {
        List<String> allergens = new ArrayList<>();
        if (pet.getAllergenTags() != null) {
            allergens.addAll(pet.getAllergenTags());
        }
        if (pet.getAllergies() != null && !pet.getAllergies().isBlank()) {
            allergens.add(pet.getAllergies());
        }
        return new PetSnapshot(
                pet.getName(),
                pet.getSpecies().name(),
                pet.getBreed(),
                pet.getWeightKg() != null ? pet.getWeightKg().toPlainString() : null,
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

    public record GroundingSnapshot(
            List<ProductSummaryResponse> products,
            List<ServiceSummaryResponse> services,
            List<BranchResponse> branches,
            List<VoucherResponse> vouchers,
            boolean isCustomer,
            MembershipSnapshot membership,
            List<PetSnapshot> pets,
            List<OrderSnapshot> orders,
            List<BookingSnapshot> bookings
    ) {
        public GroundingSnapshot(
                List<ProductSummaryResponse> products,
                List<ServiceSummaryResponse> services,
                List<BranchResponse> branches,
                List<VoucherResponse> vouchers,
                boolean isCustomer,
                List<PetSnapshot> pets,
                List<OrderSnapshot> orders,
                List<BookingSnapshot> bookings
        ) {
            this(products, services, branches, vouchers, isCustomer, null, pets, orders, bookings);
        }
    }
}
