package com.petcare.report.repository;

import com.petcare.report.dto.DashboardSummaryResponse;
import com.petcare.report.dto.LowStockReportItem;
import com.petcare.report.dto.RevenueGroupBy;
import com.petcare.report.dto.RevenuePointResponse;
import com.petcare.report.dto.TopProductReportItem;
import java.sql.Timestamp;
import java.time.Instant;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

/**
 * Read-optimized PostgreSQL aggregation queries for admin dashboard and management reports.
 */
@Repository
public class ReportQueryRepository {

    private final NamedParameterJdbcTemplate jdbcTemplate;

    public ReportQueryRepository(NamedParameterJdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    /**
     * Computes 100% net revenue breakdown, refunded amount, order/booking counts, active customers, and low-stock count.
     */
    public DashboardSummaryResponse findDashboardSummary(
            LocalDate from,
            LocalDate to,
            Instant start,
            Instant end,
            int lowStockThreshold
    ) {
        String sql = """
                SELECT
                    p_agg.order_revenue,
                    p_agg.booking_deposit_revenue,
                    p_agg.booking_balance_revenue,
                    p_agg.refunded_amount,
                    o_agg.total_orders,
                    o_agg.completed_orders,
                    b_agg.total_bookings,
                    b_agg.completed_bookings,
                    (SELECT COUNT(*) FROM users WHERE role = 'CUSTOMER' AND status = 'ACTIVE') AS active_customers,
                    (SELECT COUNT(*)
                     FROM product_variants pv
                     JOIN products p ON p.id = pv.product_id
                     WHERE p.deleted_at IS NULL AND pv.stock_qty <= :lowStockThreshold) AS low_stock_count
                FROM (
                    SELECT
                        COALESCE(SUM(CASE WHEN status = 'SUCCESS' AND payment_type = 'ORDER_FULL' AND paid_at >= :start AND paid_at < :end THEN amount ELSE 0 END), 0) AS order_revenue,
                        COALESCE(SUM(CASE WHEN status = 'SUCCESS' AND payment_type = 'BOOKING_DEPOSIT' AND paid_at >= :start AND paid_at < :end THEN amount ELSE 0 END), 0) AS booking_deposit_revenue,
                        COALESCE(SUM(CASE WHEN status = 'SUCCESS' AND payment_type = 'BOOKING_BALANCE' AND paid_at >= :start AND paid_at < :end THEN amount ELSE 0 END), 0) AS booking_balance_revenue,
                        COALESCE(SUM(CASE WHEN status = 'REFUNDED' AND COALESCE(paid_at, created_at) >= :start AND COALESCE(paid_at, created_at) < :end THEN amount ELSE 0 END), 0) AS refunded_amount
                    FROM payments
                    WHERE (status = 'SUCCESS' AND paid_at >= :start AND paid_at < :end)
                       OR (status = 'REFUNDED' AND COALESCE(paid_at, created_at) >= :start AND COALESCE(paid_at, created_at) < :end)
                ) p_agg
                CROSS JOIN (
                    SELECT
                        COUNT(*) AS total_orders,
                        COUNT(*) FILTER (WHERE status = 'COMPLETED') AS completed_orders
                    FROM orders
                    WHERE created_at >= :start AND created_at < :end
                ) o_agg
                CROSS JOIN (
                    SELECT
                        COUNT(*) AS total_bookings,
                        COUNT(*) FILTER (WHERE status = 'COMPLETED') AS completed_bookings
                    FROM bookings
                    WHERE created_at >= :start AND created_at < :end
                ) b_agg
                """;

        MapSqlParameterSource params = new MapSqlParameterSource()
                .addValue("start", Timestamp.from(start))
                .addValue("end", Timestamp.from(end))
                .addValue("lowStockThreshold", lowStockThreshold);

        return jdbcTemplate.queryForObject(sql, params, (rs, rowNum) -> {
            long orderRevenue = rs.getLong("order_revenue");
            long bookingDepositRevenue = rs.getLong("booking_deposit_revenue");
            long bookingBalanceRevenue = rs.getLong("booking_balance_revenue");
            long totalRevenue = orderRevenue + bookingDepositRevenue + bookingBalanceRevenue;
            return new DashboardSummaryResponse(
                    from,
                    to,
                    totalRevenue,
                    orderRevenue,
                    bookingDepositRevenue,
                    bookingBalanceRevenue,
                    rs.getLong("refunded_amount"),
                    rs.getLong("total_orders"),
                    rs.getLong("completed_orders"),
                    rs.getLong("total_bookings"),
                    rs.getLong("completed_bookings"),
                    rs.getLong("active_customers"),
                    rs.getLong("low_stock_count")
            );
        });
    }

    /**
     * Aggregates SUCCESS payments grouped by day or month in {@code Asia/Ho_Chi_Minh}.
     */
    public Map<String, RevenuePointResponse> findRevenuePointsByPeriod(
            Instant start,
            Instant end,
            RevenueGroupBy groupBy
    ) {
        String pattern = groupBy == RevenueGroupBy.MONTH ? "YYYY-MM" : "YYYY-MM-DD";
        String sql = """
                SELECT
                    TO_CHAR(paid_at AT TIME ZONE 'Asia/Ho_Chi_Minh', :pattern) AS period,
                    COALESCE(SUM(CASE WHEN payment_type = 'ORDER_FULL' THEN amount ELSE 0 END), 0) AS order_revenue,
                    COALESCE(SUM(CASE WHEN payment_type = 'BOOKING_DEPOSIT' THEN amount ELSE 0 END), 0) AS booking_deposit_revenue,
                    COALESCE(SUM(CASE WHEN payment_type = 'BOOKING_BALANCE' THEN amount ELSE 0 END), 0) AS booking_balance_revenue,
                    COUNT(*) AS transaction_count
                FROM payments
                WHERE status = 'SUCCESS'
                  AND paid_at >= :start
                  AND paid_at < :end
                  AND payment_type IN ('ORDER_FULL', 'BOOKING_DEPOSIT', 'BOOKING_BALANCE')
                GROUP BY period
                ORDER BY period ASC
                """;

        MapSqlParameterSource params = new MapSqlParameterSource()
                .addValue("pattern", pattern)
                .addValue("start", Timestamp.from(start))
                .addValue("end", Timestamp.from(end));

        List<RevenuePointResponse> rows = jdbcTemplate.query(sql, params, (rs, rowNum) -> {
            long orderRevenue = rs.getLong("order_revenue");
            long depositRevenue = rs.getLong("booking_deposit_revenue");
            long balanceRevenue = rs.getLong("booking_balance_revenue");
            return new RevenuePointResponse(
                    rs.getString("period"),
                    orderRevenue + depositRevenue + balanceRevenue,
                    orderRevenue,
                    depositRevenue,
                    balanceRevenue,
                    rs.getLong("transaction_count")
            );
        });

        Map<String, RevenuePointResponse> byPeriod = new LinkedHashMap<>();
        for (RevenuePointResponse row : rows) {
            byPeriod.put(row.period(), row);
        }
        return byPeriod;
    }

    /**
     * Queries top-selling product variants from non-cancelled, confirmed/completed orders.
     */
    public List<TopProductReportItem> findTopProducts(Instant start, Instant end, int limit) {
        String sql = """
                SELECT
                    pv.product_id AS product_id,
                    oi.variant_id AS variant_id,
                    p.name AS product_name,
                    pv.name AS variant_name,
                    pv.sku AS sku,
                    COALESCE(SUM(oi.quantity), 0) AS units_sold,
                    COALESCE(SUM(oi.unit_price * oi.quantity), 0) AS gross_revenue
                FROM order_items oi
                JOIN orders o ON o.id = oi.order_id
                JOIN product_variants pv ON pv.id = oi.variant_id
                JOIN products p ON p.id = pv.product_id
                WHERE o.created_at >= :start
                  AND o.created_at < :end
                  AND o.status IN ('CONFIRMED', 'PROCESSING', 'READY_FOR_SHIPPING', 'SHIPPING', 'COMPLETED')
                GROUP BY pv.product_id, oi.variant_id, p.name, pv.name, pv.sku
                ORDER BY units_sold DESC, gross_revenue DESC, oi.variant_id ASC
                LIMIT :limit
                """;

        MapSqlParameterSource params = new MapSqlParameterSource()
                .addValue("start", Timestamp.from(start))
                .addValue("end", Timestamp.from(end))
                .addValue("limit", limit);

        return jdbcTemplate.query(sql, params, (rs, rowNum) -> new TopProductReportItem(
                rs.getLong("product_id"),
                rs.getLong("variant_id"),
                rs.getString("product_name"),
                rs.getString("variant_name"),
                rs.getString("sku"),
                rs.getLong("units_sold"),
                rs.getLong("gross_revenue")
        ));
    }

    /**
     * Loads all active groomers ordered deterministically by full name and ID.
     */
    public List<GroomerProjection> findActiveGroomers() {
        String sql = """
                SELECT id, full_name, email
                FROM users
                WHERE role = 'GROOMER' AND status = 'ACTIVE'
                ORDER BY full_name ASC, id ASC
                """;

        return jdbcTemplate.query(sql, (rs, rowNum) -> new GroomerProjection(
                rs.getLong("id"),
                rs.getString("full_name"),
                rs.getString("email")
        ));
    }

    /**
     * Loads recurring weekly shift durations in minutes for all active groomers.
     */
    public List<GroomerShiftProjection> findActiveGroomerShifts() {
        String sql = """
                SELECT
                    ss.staff_id AS groomer_id,
                    ss.day_of_week AS day_of_week,
                    (EXTRACT(EPOCH FROM (ss.end_time - ss.start_time))::bigint / 60) AS duration_minutes
                FROM staff_shifts ss
                JOIN users u ON u.id = ss.staff_id
                WHERE u.role = 'GROOMER' AND u.status = 'ACTIVE'
                """;

        return jdbcTemplate.query(sql, (rs, rowNum) -> new GroomerShiftProjection(
                rs.getLong("groomer_id"),
                rs.getShort("day_of_week"),
                rs.getLong("duration_minutes")
        ));
    }

    /**
     * Aggregates clamped overlapping booking minutes and counts per active groomer in {@code [start, end)}.
     */
    public Map<Long, GroomerBookingStatsProjection> findBookingUtilizationStats(Instant start, Instant end) {
        String sql = """
                SELECT
                    b.groomer_id AS groomer_id,
                    COALESCE(SUM(GREATEST(0, (EXTRACT(EPOCH FROM (LEAST(b.end_time, :end) - GREATEST(b.start_time, :start)))::bigint / 60))), 0) AS booked_minutes,
                    COUNT(*) AS booking_count,
                    COUNT(*) FILTER (WHERE b.status = 'COMPLETED') AS completed_count
                FROM bookings b
                JOIN users u ON u.id = b.groomer_id
                WHERE u.role = 'GROOMER'
                  AND u.status = 'ACTIVE'
                  AND b.status IN ('CONFIRMED', 'CHECKED_IN', 'IN_PROGRESS', 'COMPLETED')
                  AND b.start_time < :end
                  AND b.end_time > :start
                GROUP BY b.groomer_id
                """;

        MapSqlParameterSource params = new MapSqlParameterSource()
                .addValue("start", Timestamp.from(start))
                .addValue("end", Timestamp.from(end));

        List<GroomerBookingStatsProjection> rows = jdbcTemplate.query(
                sql,
                params,
                (rs, rowNum) -> new GroomerBookingStatsProjection(
                        rs.getLong("groomer_id"),
                        rs.getLong("booked_minutes"),
                        rs.getLong("booking_count"),
                        rs.getLong("completed_count")
                )
        );

        Map<Long, GroomerBookingStatsProjection> byGroomer = new LinkedHashMap<>();
        for (GroomerBookingStatsProjection row : rows) {
            byGroomer.put(row.groomerId(), row);
        }
        return byGroomer;
    }

    /**
     * Returns paginated low-stock variants for non-deleted products ordered by ascending stock quantity.
     */
    public Page<LowStockReportItem> findLowStockItems(int threshold, Pageable pageable) {
        String countSql = """
                SELECT COUNT(*)
                FROM product_variants pv
                JOIN products p ON p.id = pv.product_id
                WHERE p.deleted_at IS NULL
                  AND pv.stock_qty <= :threshold
                """;

        MapSqlParameterSource countParams = new MapSqlParameterSource()
                .addValue("threshold", threshold);

        Long totalObj = jdbcTemplate.queryForObject(countSql, countParams, Long.class);
        long total = totalObj != null ? totalObj : 0L;
        if (total == 0L || pageable.getOffset() >= total) {
            return new PageImpl<>(List.of(), pageable, total);
        }

        String dataSql = """
                SELECT
                    pv.id AS variant_id,
                    p.id AS product_id,
                    p.name AS product_name,
                    p.slug AS product_slug,
                    pv.name AS variant_name,
                    pv.sku AS sku,
                    pv.stock_qty AS stock_qty,
                    pv.price AS price,
                    p.status AS product_status
                FROM product_variants pv
                JOIN products p ON p.id = pv.product_id
                WHERE p.deleted_at IS NULL
                  AND pv.stock_qty <= :threshold
                ORDER BY pv.stock_qty ASC, pv.id ASC
                LIMIT :limit OFFSET :offset
                """;

        MapSqlParameterSource dataParams = new MapSqlParameterSource()
                .addValue("threshold", threshold)
                .addValue("limit", pageable.getPageSize())
                .addValue("offset", pageable.getOffset());

        List<LowStockReportItem> items = jdbcTemplate.query(dataSql, dataParams, (rs, rowNum) -> new LowStockReportItem(
                rs.getLong("variant_id"),
                rs.getLong("product_id"),
                rs.getString("product_name"),
                rs.getString("product_slug"),
                rs.getString("variant_name"),
                rs.getString("sku"),
                rs.getInt("stock_qty"),
                rs.getLong("price"),
                rs.getString("product_status")
        ));

        return new PageImpl<>(items, pageable, total);
    }

    public record GroomerProjection(Long id, String fullName, String email) {
    }

    public record GroomerShiftProjection(Long groomerId, short dayOfWeek, long durationMinutes) {
    }

    public record GroomerBookingStatsProjection(
            Long groomerId,
            long bookedMinutes,
            long bookingCount,
            long completedCount
    ) {
    }
}
