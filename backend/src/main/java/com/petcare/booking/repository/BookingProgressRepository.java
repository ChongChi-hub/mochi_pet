package com.petcare.booking.repository;

import com.petcare.booking.domain.BookingProgress;
import java.util.Collection;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Spring Data JPA repository for {@link BookingProgress} timeline entries.
 */
public interface BookingProgressRepository extends JpaRepository<BookingProgress, Long> {

    List<BookingProgress> findByBookingIdOrderByCreatedAtAscIdAsc(Long bookingId);

    List<BookingProgress> findByBookingIdInOrderByCreatedAtAscIdAsc(Collection<Long> bookingIds);
}
