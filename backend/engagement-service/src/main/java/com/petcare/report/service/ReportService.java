package com.petcare.report.service;

import com.petcare.common.exception.AppException;
import com.petcare.common.exception.ErrorCode;
import com.petcare.report.dto.BookingUtilizationItem;
import com.petcare.report.dto.DashboardSummaryResponse;
import com.petcare.report.dto.LowStockReportItem;
import com.petcare.report.dto.RevenueGroupBy;
import com.petcare.report.dto.RevenuePointResponse;
import com.petcare.report.dto.RevenueReportResponse;
import com.petcare.report.dto.TopProductReportItem;
import com.petcare.report.repository.ReportQueryRepository;
import com.petcare.report.repository.ReportQueryRepository.GroomerBookingStatsProjection;
import com.petcare.report.repository.ReportQueryRepository.GroomerProjection;
import com.petcare.report.repository.ReportQueryRepository.GroomerShiftProjection;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Business service for Mochi Pet admin dashboard KPIs, revenue time-series, top products,
 * groomer utilization, and low-stock reporting in {@code Asia/Ho_Chi_Minh}.
 */
@Service
public class ReportService {

    static final ZoneId VN_ZONE = ZoneId.of("Asia/Ho_Chi_Minh");
    private static final int DEFAULT_WINDOW_DAYS = 29;
    private static final int MAX_TOP_PRODUCTS_LIMIT = 50;
    private static final int MAX_LOW_STOCK_PAGE_SIZE = 100;
    private static final DateTimeFormatter MONTH_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM");

    private final ReportQueryRepository reportQueryRepository;
    private final Clock clock;

    @Autowired
    public ReportService(ReportQueryRepository reportQueryRepository) {
        this(reportQueryRepository, Clock.systemUTC());
    }

    ReportService(ReportQueryRepository reportQueryRepository, Clock clock) {
        this.reportQueryRepository = reportQueryRepository;
        this.clock = clock;
    }

    /**
     * Returns high-level dashboard KPIs including 100% net revenue across orders and bookings.
     */
    @Transactional(readOnly = true)
    public DashboardSummaryResponse getDashboardSummary(LocalDate from, LocalDate to, int lowStockThreshold) {
        DateRange range = resolveDateRange(from, to);
        int effectiveThreshold = Math.max(0, lowStockThreshold);
        return reportQueryRepository.findDashboardSummary(
                range.from(),
                range.to(),
                range.start(),
                range.end(),
                effectiveThreshold
        );
    }

    /**
     * Returns chronological revenue points in {@code Asia/Ho_Chi_Minh} with zero-filled gaps.
     */
    @Transactional(readOnly = true)
    public RevenueReportResponse getRevenueReport(LocalDate from, LocalDate to, RevenueGroupBy groupBy) {
        DateRange range = resolveDateRange(from, to);
        RevenueGroupBy effectiveGroupBy = groupBy != null ? groupBy : RevenueGroupBy.DAY;

        Map<String, RevenuePointResponse> aggregated = reportQueryRepository.findRevenuePointsByPeriod(
                range.start(),
                range.end(),
                effectiveGroupBy
        );

        List<RevenuePointResponse> points = fillMissingPeriods(range.from(), range.to(), effectiveGroupBy, aggregated);
        long totalRevenue = points.stream().mapToLong(RevenuePointResponse::totalRevenue).sum();

        return new RevenueReportResponse(
                range.from(),
                range.to(),
                effectiveGroupBy,
                totalRevenue,
                points
        );
    }

    /**
     * Returns top-selling product variants ordered by units sold and gross revenue.
     */
    @Transactional(readOnly = true)
    public List<TopProductReportItem> getTopProducts(LocalDate from, LocalDate to, int limit) {
        DateRange range = resolveDateRange(from, to);
        int effectiveLimit = Math.max(1, Math.min(limit, MAX_TOP_PRODUCTS_LIMIT));
        return reportQueryRepository.findTopProducts(range.start(), range.end(), effectiveLimit);
    }

    /**
     * Computes shift capacity, booked minutes, booking counts, and utilization percentage for all active groomers.
     */
    @Transactional(readOnly = true)
    public List<BookingUtilizationItem> getBookingUtilization(LocalDate from, LocalDate to) {
        DateRange range = resolveDateRange(from, to);

        List<GroomerProjection> groomers = reportQueryRepository.findActiveGroomers();
        if (groomers.isEmpty()) {
            return List.of();
        }

        List<GroomerShiftProjection> shifts = reportQueryRepository.findActiveGroomerShifts();
        Map<Long, GroomerBookingStatsProjection> statsByGroomer =
                reportQueryRepository.findBookingUtilizationStats(range.start(), range.end());

        int[] dayOccurrences = countIsoDaysInRange(range.from(), range.to());
        Map<Long, Long> shiftMinutesByGroomer = new HashMap<>();
        for (GroomerShiftProjection shift : shifts) {
            int dayIndex = shift.dayOfWeek();
            if (dayIndex >= 1 && dayIndex <= 7) {
                long minutes = shift.durationMinutes() * dayOccurrences[dayIndex];
                shiftMinutesByGroomer.merge(shift.groomerId(), minutes, Long::sum);
            }
        }

        List<BookingUtilizationItem> results = new ArrayList<>(groomers.size());
        for (GroomerProjection groomer : groomers) {
            long shiftMinutes = shiftMinutesByGroomer.getOrDefault(groomer.id(), 0L);
            GroomerBookingStatsProjection stats = statsByGroomer.get(groomer.id());
            long bookedMinutes = stats != null ? stats.bookedMinutes() : 0L;
            long bookingCount = stats != null ? stats.bookingCount() : 0L;
            long completedCount = stats != null ? stats.completedCount() : 0L;
            double utilizationPercent = shiftMinutes <= 0
                    ? 0.0
                    : Math.round(Math.min(100.0, bookedMinutes * 100.0 / shiftMinutes) * 10.0) / 10.0;

            results.add(new BookingUtilizationItem(
                    groomer.id(),
                    groomer.fullName(),
                    groomer.email(),
                    bookedMinutes,
                    shiftMinutes,
                    bookingCount,
                    completedCount,
                    utilizationPercent
            ));
        }
        return results;
    }

    /**
     * Returns paginated low-stock product variants sorted by stock ascending.
     */
    @Transactional(readOnly = true)
    public Page<LowStockReportItem> getLowStockReport(int threshold, int page, int size) {
        int effectiveThreshold = Math.max(0, threshold);
        int effectivePage = Math.max(0, page);
        int effectiveSize = Math.max(1, Math.min(size, MAX_LOW_STOCK_PAGE_SIZE));
        Pageable pageable = PageRequest.of(effectivePage, effectiveSize);
        return reportQueryRepository.findLowStockItems(effectiveThreshold, pageable);
    }

    private DateRange resolveDateRange(LocalDate from, LocalDate to) {
        LocalDate effectiveTo = to != null ? to : LocalDate.now(clock.withZone(VN_ZONE));
        LocalDate effectiveFrom = from != null ? from : effectiveTo.minusDays(DEFAULT_WINDOW_DAYS);
        if (effectiveFrom.isAfter(effectiveTo)) {
            throw new AppException(ErrorCode.VALIDATION_ERROR, "Ngày bắt đầu không được lớn hơn ngày kết thúc");
        }
        Instant start = effectiveFrom.atStartOfDay(VN_ZONE).toInstant();
        Instant end = effectiveTo.plusDays(1).atStartOfDay(VN_ZONE).toInstant();
        return new DateRange(effectiveFrom, effectiveTo, start, end);
    }

    private List<RevenuePointResponse> fillMissingPeriods(
            LocalDate from,
            LocalDate to,
            RevenueGroupBy groupBy,
            Map<String, RevenuePointResponse> aggregated
    ) {
        List<RevenuePointResponse> points = new ArrayList<>();
        if (groupBy == RevenueGroupBy.MONTH) {
            YearMonth current = YearMonth.from(from);
            YearMonth endMonth = YearMonth.from(to);
            while (!current.isAfter(endMonth)) {
                String key = current.format(MONTH_FORMATTER);
                points.add(aggregated.getOrDefault(key, zeroPoint(key)));
                current = current.plusMonths(1);
            }
            return points;
        }

        LocalDate current = from;
        while (!current.isAfter(to)) {
            String key = current.toString();
            points.add(aggregated.getOrDefault(key, zeroPoint(key)));
            current = current.plusDays(1);
        }
        return points;
    }

    private RevenuePointResponse zeroPoint(String period) {
        return new RevenuePointResponse(period, 0L, 0L, 0L, 0L, 0L);
    }

    private int[] countIsoDaysInRange(LocalDate from, LocalDate to) {
        int[] counts = new int[8];
        LocalDate current = from;
        while (!current.isAfter(to)) {
            counts[current.getDayOfWeek().getValue()]++;
            current = current.plusDays(1);
        }
        return counts;
    }

    private record DateRange(LocalDate from, LocalDate to, Instant start, Instant end) {
    }
}
