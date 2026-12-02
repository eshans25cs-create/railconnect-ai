package com.railconnectai.cancellations;

import com.railconnectai.bookings.*;
import com.railconnectai.notifications.InAppNotification;
import com.railconnectai.notifications.InAppNotificationRepository;
import com.railconnectai.payments.Payment;
import com.railconnectai.payments.PaymentRepository;
import com.railconnectai.payments.PaymentStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Service
public class CancellationService {

    private final BookingRepository bookingRepository;
    private final BookingPassengerRepository passengerRepository;
    private final PaymentRepository paymentRepository;
    private final CancellationRepository cancellationRepository;
    private final RefundRepository refundRepository;
    private final InAppNotificationRepository notificationRepository;

    public CancellationService(BookingRepository bookingRepository,
                               BookingPassengerRepository passengerRepository,
                               PaymentRepository paymentRepository,
                               CancellationRepository cancellationRepository,
                               RefundRepository refundRepository,
                               InAppNotificationRepository notificationRepository) {
        this.bookingRepository = bookingRepository;
        this.passengerRepository = passengerRepository;
        this.paymentRepository = paymentRepository;
        this.cancellationRepository = cancellationRepository;
        this.refundRepository = refundRepository;
        this.notificationRepository = notificationRepository;
    }

    public record CancellationPreviewDto(
            Long bookingId,
            String bookingReference,
            BigDecimal totalFarePaid,
            BigDecimal cancellationCharge,
            BigDecimal refundableAmount,
            String demoRuleNotice
    ) {
    }

    public record CancellationResultDto(
            String cancellationReference,
            String refundReference,
            BigDecimal cancellationCharge,
            BigDecimal refundAmount,
            String refundStatus,
            BookingStatus bookingStatus,
            Instant cancelledAt
    ) {
    }

    @Transactional(readOnly = true)
    public CancellationPreviewDto previewCancellation(Long bookingId, Long userId, boolean isAdmin) {
        Booking booking = loadAndAuthorize(bookingId, userId, isAdmin);
        if (booking.getBookingStatus() != BookingStatus.CONFIRMED_DEMO) {
            throw new IllegalStateException("Only confirmed bookings can be cancelled. Current status: " + booking.getBookingStatus());
        }
        BigDecimal charge = computeDemoCharge(booking.getTravelClass(), booking.getTotalFare());
        BigDecimal refundable = booking.getTotalFare().subtract(charge).max(BigDecimal.ZERO);
        return new CancellationPreviewDto(
                booking.getId(),
                booking.getBookingReference(),
                booking.getTotalFare(),
                charge,
                refundable,
                "DEMO MODE: Configurable demonstration cancellation rules applied (not official IRCTC refund terms)."
        );
    }

    @Transactional
    public CancellationResultDto cancelBooking(Long bookingId, String reason, Long userId, boolean isAdmin) {
        Booking booking = loadAndAuthorize(bookingId, userId, isAdmin);
        if (booking.getBookingStatus() == BookingStatus.CANCELLED) {
            throw new IllegalStateException("This booking is already cancelled.");
        }
        if (booking.getBookingStatus() != BookingStatus.CONFIRMED_DEMO) {
            throw new IllegalStateException("Only confirmed bookings can be cancelled.");
        }

        BigDecimal charge = computeDemoCharge(booking.getTravelClass(), booking.getTotalFare());
        BigDecimal refundable = booking.getTotalFare().subtract(charge).max(BigDecimal.ZERO);

        String cancelRef = "CXL-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        Cancellation cancellation = cancellationRepository.save(
                new Cancellation(booking, cancelRef, charge, refundable, reason));

        booking.setBookingStatus(BookingStatus.CANCELLED);
        bookingRepository.save(booking);

        List<BookingPassenger> passengers = passengerRepository.findByBookingId(booking.getId());
        for (BookingPassenger bp : passengers) {
            bp.setSeatStatus("CANCELLED");
        }
        passengerRepository.saveAll(passengers);

        Payment payment = paymentRepository.findTopByBookingIdOrderByCreatedAtDesc(booking.getId())
                .orElseThrow(() -> new IllegalStateException("No payment record found for confirmed booking."));

        String refundRef = "RFD-SBX-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        Refund refund = new Refund(refundRef, cancellation, payment, refundable, "REFUNDED", true);
        refund.setCompletedAt(Instant.now());
        refundRepository.save(refund);

        payment.setPaymentStatus(PaymentStatus.REFUNDED);
        paymentRepository.save(payment);

        notificationRepository.save(new InAppNotification(
                booking.getUser(),
                "Ticket Cancelled & Sandbox Refund Processed (" + cancelRef + ")",
                "Booking " + booking.getBookingReference() + " cancelled. Demo refund of ₹" + refundable
                        + " processed (Ref: " + refundRef + ").",
                "REFUND"
        ));

        return new CancellationResultDto(
                cancelRef,
                refundRef,
                charge,
                refundable,
                refund.getRefundStatus(),
                booking.getBookingStatus(),
                cancellation.getCancelledAt()
        );
    }

    @Transactional(readOnly = true)
    public Optional<String> getRefundSummaryForBooking(Long bookingId) {
        return cancellationRepository.findByBookingId(bookingId)
                .flatMap(c -> refundRepository.findByCancellationId(c.getId()))
                .map(r -> r.getRefundStatus() + " (₹" + r.getRefundAmount() + ")");
    }

    private Booking loadAndAuthorize(Long bookingId, Long userId, boolean isAdmin) {
        Booking booking = bookingRepository.findById(bookingId)
                .orElseThrow(() -> new IllegalArgumentException("Booking not found: " + bookingId));
        if (!isAdmin && !booking.getUser().getId().equals(userId)) {
            throw new AccessDeniedException("You are not authorized to cancel this booking.");
        }
        return booking;
    }

    private BigDecimal computeDemoCharge(String travelClass, BigDecimal totalFare) {
        BigDecimal flat = "SL".equalsIgnoreCase(travelClass)
                ? new BigDecimal("120.00")
                : new BigDecimal("240.00");
        return flat.min(totalFare);
    }
}
