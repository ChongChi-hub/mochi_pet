package com.petcare.report.controller;

import com.petcare.common.api.ApiMeta;
import com.petcare.common.api.ApiResponse;
import com.petcare.report.dto.BookingUtilizationItem;
import com.petcare.report.dto.DashboardSummaryResponse;
import com.petcare.report.dto.LowStockReportItem;
import com.petcare.report.dto.RevenueGroupBy;
import com.petcare.report.dto.RevenueReportResponse;
import com.petcare.report.dto.TopProductReportItem;
import com.petcare.report.service.ReportService;
import java.time.LocalDate;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Admin and sales REST endpoints for Mochi Pet revenue KPIs, time-series, top products,
 * groomer utilization, and low-stock reporting.
 */
@RestController
@RequestMapping("/api/v1/admin")
public class AdminReportController {

    private final ReportService reportService;

    public AdminReportController(ReportService reportService) {
        this.reportService = reportService;
    }

    @GetMapping("/dashboard/summary")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<DashboardSummaryResponse>> getDashboardSummary(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            @RequestParam(required = false, defaultValue = "5") int lowStockThreshold
    ) {
        return ResponseEntity.ok(ApiResponse.ok(
                reportService.getDashboardSummary(from, to, lowStockThreshold)
        ));
    }

    @GetMapping("/reports/revenue")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<RevenueReportResponse>> getRevenueReport(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            @RequestParam(required = false, defaultValue = "DAY") RevenueGroupBy groupBy
    ) {
        return ResponseEntity.ok(ApiResponse.ok(
                reportService.getRevenueReport(from, to, groupBy)
        ));
    }

    @GetMapping("/reports/top-products")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<List<TopProductReportItem>>> getTopProducts(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            @RequestParam(required = false, defaultValue = "10") int limit
    ) {
        return ResponseEntity.ok(ApiResponse.ok(
                reportService.getTopProducts(from, to, limit)
        ));
    }

    @GetMapping("/reports/booking-utilization")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<List<BookingUtilizationItem>>> getBookingUtilization(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to
    ) {
        return ResponseEntity.ok(ApiResponse.ok(
                reportService.getBookingUtilization(from, to)
        ));
    }

    @GetMapping("/reports/low-stock")
    @PreAuthorize("hasAnyRole('ADMIN', 'SALES')")
    public ResponseEntity<ApiResponse<List<LowStockReportItem>>> getLowStockReport(
            @RequestParam(required = false, defaultValue = "5") int threshold,
            @RequestParam(required = false, defaultValue = "0") int page,
            @RequestParam(required = false, defaultValue = "20") int size
    ) {
        Page<LowStockReportItem> result = reportService.getLowStockReport(threshold, page, size);
        return ResponseEntity.ok(ApiResponse.ok(result.getContent(), ApiMeta.from(result)));
    }
}
