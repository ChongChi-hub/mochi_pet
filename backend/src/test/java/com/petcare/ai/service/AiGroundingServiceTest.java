package com.petcare.ai.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.petcare.ai.service.AiGroundingService.GroundingSnapshot;
import com.petcare.common.domain.MembershipTier;
import com.petcare.common.domain.UserRole;
import com.petcare.common.domain.UserStatus;
import com.petcare.common.port.BookingLifecyclePort;
import com.petcare.common.port.BookingLifecyclePort.GroomerBusyWindow;
import com.petcare.common.port.BookingLifecyclePort.GroomerShiftWindow;
import com.petcare.common.port.BookingLifecyclePort.ServiceSummaryInfo;
import com.petcare.common.port.CatalogQueryPort;
import com.petcare.common.port.CatalogQueryPort.ProductCardInfo;
import com.petcare.common.port.IdentityPort;
import com.petcare.common.port.IdentityPort.UserSnapshot;
import com.petcare.common.port.OrderLifecyclePort;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.List;
import org.junit.jupiter.api.Test;

class AiGroundingServiceTest {

    private static final ZoneId VN_ZONE = ZoneId.of("Asia/Ho_Chi_Minh");

    @Test
    void groundsRealTimeVietnamClockEverydayPromptAndLiveGroomerFreeWindows() {
        // 2026-12-25 12:30 Asia/Ho_Chi_Minh (Friday, dayOfWeek = 5)
        Instant fixedNow = Instant.parse("2026-12-25T05:30:00Z");
        Clock fixedClock = Clock.fixed(fixedNow, ZoneId.of("UTC"));

        CatalogQueryPort catalogQueryPort = mock(CatalogQueryPort.class);
        BookingLifecyclePort bookingLifecyclePort = mock(BookingLifecyclePort.class);
        OrderLifecyclePort orderLifecyclePort = mock(OrderLifecyclePort.class);
        IdentityPort identityPort = mock(IdentityPort.class);

        ProductCardInfo dogFood = new ProductCardInfo(
                1L, "hat-royal-canin", "Hạt Royal Canin", "Thức ăn", "Royal Canin",
                "DOG", "ADULT", null, 120_000L, 120_000L, 10, 5.0, 2L, List.of()
        );
        when(catalogQueryPort.listRecentActiveProducts(25)).thenReturn(List.of(dogFood));
        when(catalogQueryPort.listActiveBranches()).thenReturn(List.of());
        when(catalogQueryPort.listAvailableVouchers()).thenReturn(List.of());

        ServiceSummaryInfo spaService = new ServiceSummaryInfo(
                10L, "Tắm Spa Thư Giãn", "SPA", 100_000L, 200_000L, 60
        );
        when(bookingLifecyclePort.listPublicServices()).thenReturn(List.of(spaService));

        UserSnapshot groomer = new UserSnapshot(
                7L, "lananh@mochipet.local", "Groomer Lan Anh", "0900000000",
                UserRole.GROOMER, UserStatus.ACTIVE, MembershipTier.BRONZE, 0L
        );
        when(identityPort.findUsersByRoleAndStatus(UserRole.GROOMER, UserStatus.ACTIVE))
                .thenReturn(List.of(groomer));

        GroomerShiftWindow shiftWindow = new GroomerShiftWindow(7L, LocalTime.of(9, 0), LocalTime.of(17, 0));
        when(bookingLifecyclePort.listShiftsByDayOfWeek((short) 5)).thenReturn(List.of(shiftWindow));
        when(bookingLifecyclePort.listShiftsByDayOfWeek((short) 6)).thenReturn(List.of(shiftWindow));

        // Booking on Dec 25 from 14:00 to 15:00 VN time blocks 14:00-15:00; 12:30+15m = 12:45 -> 13:00-14:00 & 15:00-17:00 stay free
        GroomerBusyWindow busyToday = new GroomerBusyWindow(
                7L,
                Instant.parse("2026-12-25T07:00:00Z"),
                Instant.parse("2026-12-25T08:00:00Z")
        );
        when(bookingLifecyclePort.listActiveOverlappingBookings(
                eq(List.of(7L)),
                eq(fixedNow.atZone(VN_ZONE).toLocalDate().atStartOfDay(VN_ZONE).toInstant()),
                any(Instant.class)
        )).thenReturn(List.of(busyToday));
        when(bookingLifecyclePort.listActiveOverlappingBookings(
                eq(List.of(7L)),
                eq(fixedNow.atZone(VN_ZONE).toLocalDate().plusDays(1).atStartOfDay(VN_ZONE).toInstant()),
                any(Instant.class)
        )).thenReturn(List.of());

        AiGroundingService service = new AiGroundingService(
                catalogQueryPort,
                bookingLifecyclePort,
                orderLifecyclePort,
                identityPort,
                fixedClock
        );

        GroundingSnapshot snapshot = service.captureSnapshot(null);
        String prompt = service.buildSystemInstruction(snapshot);

        assertThat(prompt)
                .contains("Thứ Sáu, ngày 25/12/2026")
                .contains("12:30")
                .contains("câu hỏi thường ngày")
                .contains("Groomer Lan Anh")
                .contains("13:00-14:00, 15:00-17:00")
                .contains("09:00-17:00");

        String dateFallback = service.buildLocalFallbackReply("Hôm nay ngày bao nhiêu thế?", snapshot);
        assertThat(dateFallback).contains("Thứ Sáu, ngày 25/12/2026").contains("12:30");
        assertThat(service.suggestProductCards("Hôm nay ngày bao nhiêu thế?", dateFallback, snapshot)).isEmpty();

        String groomerFallback = service.buildLocalFallbackReply("Hôm nay có groomer nào có lịch trống không?", snapshot);
        assertThat(groomerFallback)
                .contains("Groomer Lan Anh")
                .contains("13:00-14:00, 15:00-17:00");
        assertThat(service.suggestProductCards("Hôm nay có groomer nào có lịch trống không?", groomerFallback, snapshot)).isEmpty();
    }
}
