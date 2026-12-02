package com.railconnectai.bookings;

import org.springframework.data.jpa.repository.JpaRepository;

public interface BookingAttemptRepository extends JpaRepository<BookingAttempt, Long> {
}
