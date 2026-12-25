package com.petcare.ai.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.petcare.ai.service.AiGroundingService.GroundingSnapshot;
import com.petcare.booking.domain.Booking;
import com.petcare.booking.domain.ServiceType;
import com.petcare.booking.domain.StaffShift;
import com.petcare.booking.dto.ServiceSummaryResponse;
import com.petcare.booking.repository.BookingRepository;
import com.petcare.booking.repository.StaffShiftRepository;
import com.petcare.booking.service.ServiceCatalogService;
import com.petcare.branch.service.StoreBranchService;
import com.petcare.catalog.domain.TargetAgeGroup;
import com.petcare.catalog.domain.TargetSpecies;
import com.petcare.catalog.dto.ProductSummaryResponse;
import com.petcare.catalog.service.PublicCatalogService;
import com.petcare.pet.repository.PetRepository;
import com.petcare.order.repository.OrderRepository;
import com.petcare.user.domain.User;
import com.petcare.user.domain.UserRole;
import com.petcare.user.domain.UserStatus;
import com.petcare.user.repository.UserRepository;
import com.petcare.voucher.service.VoucherService;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.PageImpl;
import org.springframework.test.util.ReflectionTestUtils;

class AiGroundingServiceTest {

    private static final ZoneId VN_ZONE = ZoneId.of("Asia/Ho_Chi_Minh");

    @Test
    void groundsRealTimeVietnamClockEverydayPromptAndLiveGroomerFreeWindows() {
        // 2026-12-25 12:30 Asia/Ho_Chi_Minh (Friday, dayOfWeek = 5)
        Instant fixedNow = Instant.parse("2026-12-25T05:30:00Z");
        Clock fixedClock = Clock.fixed(fixedNow, ZoneId.of("UTC"));

        PublicCatalogService publicCatalogService = mock(PublicCatalogService.class);
        ServiceCatalogService serviceCatalogService = mock(ServiceCatalogService.class);
        StoreBranchService storeBranchService = mock(StoreBranchService.class);
        VoucherService voucherService = mock(VoucherService.class);
        PetRepository petRepository = mock(PetRepository.class);
        OrderRepository orderRepository = mock(OrderRepository.class);
        BookingRepository bookingRepository = mock(BookingRepository.class);
        StaffShiftRepository staffShiftRepository = mock(StaffShiftRepository.class);
        UserRepository userRepository = mock(UserRepository.class);

        ProductSummaryResponse dogFood = new ProductSummaryResponse(
                1L, "Hạt Royal Canin", "hat-royal-canin", 1L, "Thức ăn", "thuc-an",
                1L, "Royal Canin", TargetSpecies.DOG, TargetAgeGroup.ADULT,
                true, List.of(), 120_000L, 120_000L, 10, 5.0, 2L,
                null, List.of(), List.of(), fixedNow
        );
        when(publicCatalogService.listProducts(any(), any(), any(), any(), any(), any(), any(), any(), any(), any(Integer.class), any(Integer.class)))
                .thenReturn(new PageImpl<>(List.of(dogFood)));

        ServiceSummaryResponse spaService = new ServiceSummaryResponse(
                10L, "Tắm Spa Thư Giãn", ServiceType.SPA, "Mô tả", true,
                100_000L, 200_000L, 60, 1
        );
        when(serviceCatalogService.listPublicServices(null)).thenReturn(List.of(spaService));
        when(storeBranchService.listActiveBranches()).thenReturn(List.of());
        when(voucherService.listAvailableVouchers()).thenReturn(List.of());

        User groomer = new User();
        ReflectionTestUtils.setField(groomer, "id", 7L);
        groomer.setFullName("Groomer Lan Anh");
        groomer.setRole(UserRole.GROOMER);
        groomer.setStatus(UserStatus.ACTIVE);

        StaffShift shiftToday = new StaffShift();
        shiftToday.setStaff(groomer);
        shiftToday.setDayOfWeek((short) 5);
        shiftToday.setStartTime(LocalTime.of(9, 0));
        shiftToday.setEndTime(LocalTime.of(17, 0));

        StaffShift shiftTomorrow = new StaffShift();
        shiftTomorrow.setStaff(groomer);
        shiftTomorrow.setDayOfWeek((short) 6);
        shiftTomorrow.setStartTime(LocalTime.of(9, 0));
        shiftTomorrow.setEndTime(LocalTime.of(17, 0));

        when(staffShiftRepository.findByDayOfWeekAndStaffStatusOrderByStaffIdAsc((short) 5, UserStatus.ACTIVE))
                .thenReturn(List.of(shiftToday));
        when(staffShiftRepository.findByDayOfWeekAndStaffStatusOrderByStaffIdAsc((short) 6, UserStatus.ACTIVE))
                .thenReturn(List.of(shiftTomorrow));

        // Booking on Dec 25 from 14:00 to 15:00 VN time blocks 14:00-15:00; 12:30+15m = 12:45 -> 13:00-14:00 & 15:00-17:00 stay free
        Booking existingToday = new Booking();
        existingToday.setGroomer(groomer);
        existingToday.setStartTime(Instant.parse("2026-12-25T07:00:00Z"));
        existingToday.setEndTime(Instant.parse("2026-12-25T08:00:00Z"));

        when(bookingRepository.findActiveOverlappingForGroomersInWindow(
                List.of(7L),
                fixedNow.atZone(VN_ZONE).toLocalDate().atStartOfDay(VN_ZONE).toInstant(),
                fixedNow.atZone(VN_ZONE).toLocalDate().plusDays(1).atStartOfDay(VN_ZONE).toInstant()
        )).thenReturn(List.of(existingToday));
        when(bookingRepository.findActiveOverlappingForGroomersInWindow(
                List.of(7L),
                fixedNow.atZone(VN_ZONE).toLocalDate().plusDays(1).atStartOfDay(VN_ZONE).toInstant(),
                fixedNow.atZone(VN_ZONE).toLocalDate().plusDays(2).atStartOfDay(VN_ZONE).toInstant()
        )).thenReturn(List.of());

        AiGroundingService service = new AiGroundingService(
                publicCatalogService,
                serviceCatalogService,
                storeBranchService,
                voucherService,
                petRepository,
                orderRepository,
                bookingRepository,
                staffShiftRepository,
                userRepository,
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
