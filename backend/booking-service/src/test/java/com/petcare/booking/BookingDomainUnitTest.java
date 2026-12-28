package com.petcare.booking;

import static org.assertj.core.api.Assertions.assertThat;

import com.petcare.booking.domain.Booking;
import com.petcare.common.domain.BookingStatus;
import com.petcare.common.domain.PetSpecies;
import java.math.BigDecimal;
import org.junit.jupiter.api.Test;

class BookingDomainUnitTest {

    @Test
    void bookingRetainsScalarIdentityAndPetSnapshots() {
        Booking booking = new Booking();
        booking.setCode("BKG-20261228-UNIT01");
        booking.setCustomerId(10L);
        booking.setCustomerName("Nguyễn An");
        booking.setPetId(20L);
        booking.setPetName("Bông");
        booking.setPetSpecies(PetSpecies.DOG);
        booking.setPetWeightKg(new BigDecimal("6.50"));
        booking.setGroomerId(30L);
        booking.setGroomerName("Linh Mochi");
        booking.setStatus(BookingStatus.PENDING_DEPOSIT);

        assertThat(booking.getCustomerId()).isEqualTo(10L);
        assertThat(booking.getPetName()).isEqualTo("Bông");
        assertThat(booking.getGroomerId()).isEqualTo(30L);
    }
}
