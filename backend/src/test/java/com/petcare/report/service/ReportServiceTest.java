package com.petcare.report.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.petcare.common.exception.AppException;
import com.petcare.common.exception.ErrorCode;
import com.petcare.report.dto.DashboardSummaryResponse;
import com.petcare.report.dto.LowStockReportItem;
import com.petcare.report.repository.ReportQueryRepository;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;

class ReportServiceTest {

    @Test
    void defaultsUseHoChiMinhDateAndClampsBounds() {
        ReportQueryRepository repo = mock(ReportQueryRepository.class);
        // 2026-12-20T18:00:00Z == 2026-12-21 01:00:00 Asia/Ho_Chi_Minh
        Clock fixedClock = Clock.fixed(Instant.parse("2026-12-20T18:00:00Z"), ZoneOffset.UTC);
        ReportService service = new ReportService(repo, fixedClock);

        LocalDate expectedTo = LocalDate.of(2026, 12, 21);
        LocalDate expectedFrom = expectedTo.minusDays(29);
        Instant expectedStart = expectedFrom.atStartOfDay(ReportService.VN_ZONE).toInstant();
        Instant expectedEnd = expectedTo.plusDays(1).atStartOfDay(ReportService.VN_ZONE).toInstant();

        DashboardSummaryResponse stub = new DashboardSummaryResponse(
                expectedFrom, expectedTo, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0
        );
        when(repo.findDashboardSummary(expectedFrom, expectedTo, expectedStart, expectedEnd, 0))
                .thenReturn(stub);

        DashboardSummaryResponse summary = service.getDashboardSummary(null, null, -5);
        assertThat(summary).isEqualTo(stub);
        verify(repo).findDashboardSummary(expectedFrom, expectedTo, expectedStart, expectedEnd, 0);

        when(repo.findTopProducts(any(), any(), eq(50))).thenReturn(List.of());
        service.getTopProducts(expectedFrom, expectedTo, 200);
        verify(repo).findTopProducts(expectedStart, expectedEnd, 50);

        when(repo.findTopProducts(any(), any(), eq(1))).thenReturn(List.of());
        service.getTopProducts(expectedFrom, expectedTo, 0);
        verify(repo).findTopProducts(expectedStart, expectedEnd, 1);

        PageRequest clampedPage = PageRequest.of(0, 100);
        when(repo.findLowStockItems(0, clampedPage))
                .thenReturn(new PageImpl<LowStockReportItem>(List.of(), clampedPage, 0));
        service.getLowStockReport(-3, -1, 500);
        verify(repo).findLowStockItems(0, clampedPage);
    }

    @Test
    void rejectsFromAfterToWithValidationError() {
        ReportQueryRepository repo = mock(ReportQueryRepository.class);
        ReportService service = new ReportService(repo, Clock.systemUTC());

        assertThatThrownBy(() -> service.getDashboardSummary(LocalDate.of(2026, 12, 22), LocalDate.of(2026, 12, 21), 5))
                .isInstanceOf(AppException.class)
                .extracting(ex -> ((AppException) ex).getErrorCode())
                .isEqualTo(ErrorCode.VALIDATION_ERROR);
    }
}
