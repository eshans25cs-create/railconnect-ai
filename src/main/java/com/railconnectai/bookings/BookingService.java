package com.railconnectai.bookings;

import com.railconnectai.notifications.InAppNotification;
import com.railconnectai.notifications.InAppNotificationRepository;
import com.railconnectai.tickets.Ticket;
import com.railconnectai.tickets.TicketRepository;
import com.railconnectai.trains.Train;
import com.railconnectai.trains.TrainRepository;
import com.railconnectai.users.User;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@Service
public class BookingService {

    private static final BigDecimal GST_RATE = new BigDecimal("0.05");
    private static final BigDecimal CONVENIENCE_FEE = new BigDecimal("20.00");

    private final BookingRepository bookingRepository;
    private final BookingPassengerRepository passengerRepository;
    private final BookingAttemptRepository attemptRepository;
    private final TrainRepository trainRepository;
    private final TicketRepository ticketRepository;
    private final InAppNotificationRepository notificationRepository;

    public BookingService(BookingRepository bookingRepository,
                          BookingPassengerRepository passengerRepository,
                          BookingAttemptRepository attemptRepository,
                          TrainRepository trainRepository,
                          TicketRepository ticketRepository,
                          InAppNotificationRepository notificationRepository) {
        this.bookingRepository = bookingRepository;
        this.passengerRepository = passengerRepository;
        this.attemptRepository = attemptRepository;
        this.trainRepository = trainRepository;
        this.ticketRepository = ticketRepository;
        this.notificationRepository = notificationRepository;
    }

    public record PassengerInput(
            @NotBlank String name,
            @Min(1) int age,
            @NotBlank String gender,
            String berthPreference,
            String preferredCoach,
            Integer preferredBerthNumber
    ) {
    }

    public record BookingPreviewRequest(
            @NotNull Long trainId,
            @NotNull LocalDate journeyDate,
            @NotBlank String travelClass,
            @Min(1) int passengers
    ) {
    }

    public record BookingPreviewResponse(
            Long trainId,
            String trainNumber,
            String trainName,
            String sourceCode,
            String destinationCode,
            LocalDate journeyDate,
            String travelClass,
            int passengers,
            BigDecimal baseFareTotal,
            BigDecimal gstAmount,
            BigDecimal convenienceFee,
            BigDecimal totalFare,
            boolean demoData
    ) {
    }

    public record ApproveBookingRequest(
            @NotNull Long trainId,
            @NotNull LocalDate journeyDate,
            @NotBlank String travelClass,
            @NotBlank String idempotencyKey,
            @NotEmpty @Valid List<PassengerInput> passengers
    ) {
    }

    public record BookingSummaryDto(
            Long bookingId,
            String bookingReference,
            String pnrNumber,
            String trainNumber,
            String trainName,
            String sourceCode,
            String destinationCode,
            LocalDate journeyDate,
            String travelClass,
            BigDecimal totalFare,
            BookingStatus status,
            boolean demoBooking,
            Instant createdAt,
            List<PassengerSummaryDto> passengers
    ) {
    }

    public record PassengerSummaryDto(
            String name,
            int age,
            String gender,
            String allocatedCoach,
            Integer allocatedBerth,
            String seatStatus
    ) {
    }

    public BookingPreviewResponse previewBooking(BookingPreviewRequest req) {
        Train train = trainRepository.findById(req.trainId())
                .orElseThrow(() -> new IllegalArgumentException("Train not found: " + req.trainId()));
        String cls = req.travelClass().trim().toUpperCase();
        if (!train.supportsClass(cls)) {
            throw new IllegalArgumentException("Train " + train.getTrainNumber() + " does not support class " + cls);
        }
        BigDecimal unitFare = train.getFareForClass(cls);
        if (unitFare == null) {
            unitFare = train.getLowestAvailableFare();
        }
        BigDecimal baseTotal = unitFare.multiply(BigDecimal.valueOf(req.passengers())).setScale(2, RoundingMode.HALF_UP);
        BigDecimal gst = baseTotal.multiply(GST_RATE).setScale(2, RoundingMode.HALF_UP);
        BigDecimal total = baseTotal.add(gst).add(CONVENIENCE_FEE).setScale(2, RoundingMode.HALF_UP);

        return new BookingPreviewResponse(
                train.getId(),
                train.getTrainNumber(),
                train.getTrainName(),
                train.getSourceStation().getCode(),
                train.getDestinationStation().getCode(),
                req.journeyDate(),
                cls,
                req.passengers(),
                baseTotal,
                gst,
                CONVENIENCE_FEE,
                total,
                train.isDemo()
        );
    }

    @Transactional
    public BookingSummaryDto approveBooking(ApproveBookingRequest req, User user) {
        var existing = bookingRepository.findByIdempotencyKey(req.idempotencyKey());
        if (existing.isPresent()) {
            return toSummary(existing.get());
        }

        var preview = previewBooking(new BookingPreviewRequest(
                req.trainId(), req.journeyDate(), req.travelClass(), req.passengers().size()));

        Train train = trainRepository.findById(req.trainId()).orElseThrow();
        String bookingRef = "RC-DEMO-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();

        Booking booking = bookingRepository.save(new Booking(
                bookingRef,
                user,
                train,
                train.getSourceStation(),
                train.getDestinationStation(),
                req.journeyDate(),
                preview.travelClass(),
                preview.totalFare(),
                BookingStatus.APPROVED_PENDING_PAYMENT,
                true,
                req.idempotencyKey()
        ));

        for (PassengerInput p : req.passengers()) {
            passengerRepository.save(new BookingPassenger(
                    booking,
                    p.name().trim(),
                    p.age(),
                    p.gender().trim().toUpperCase(),
                    p.berthPreference(),
                    p.preferredCoach(),
                    p.preferredBerthNumber()
            ));
        }

        attemptRepository.save(new BookingAttempt(booking, "APPROVED_BY_PASSENGER", null, null));
        return toSummary(booking);
    }

    @Transactional
    public BookingSummaryDto finalizeReservationAfterPayment(Long bookingId) {
        Booking booking = bookingRepository.findById(bookingId)
                .orElseThrow(() -> new IllegalArgumentException("Booking not found: " + bookingId));

        if (booking.getBookingStatus() == BookingStatus.CONFIRMED_DEMO) {
            return toSummary(booking);
        }

        booking.setBookingStatus(BookingStatus.PAYMENT_VERIFIED);

        // Simulated Demo Railway Reservation Adapter (never claims a real IRCTC PNR)
        String demoPnr = "DEMOPNR" + String.format("%06d", Math.abs(booking.getBookingReference().hashCode()) % 1_000_000);
        booking.setPnrNumber(demoPnr);
        booking.setBookingStatus(BookingStatus.CONFIRMED_DEMO);
        bookingRepository.save(booking);

        List<BookingPassenger> passengers = passengerRepository.findByBookingId(booking.getId());
        int fallbackBerth = 12;
        for (BookingPassenger bp : passengers) {
            if (bp.getAllocatedCoach() == null || bp.getAllocatedCoach().isBlank()) {
                bp.setAllocatedCoach(defaultCoachPrefix(booking.getTravelClass()) + "1");
            }
            if (bp.getAllocatedBerth() == null) {
                bp.setAllocatedBerth(fallbackBerth++);
            }
            bp.setSeatStatus("CONFIRMED_DEMO");
            passengerRepository.save(bp);
        }

        attemptRepository.save(new BookingAttempt(booking, "DEMO_RESERVATION_CONFIRMED", demoPnr, null));

        if (ticketRepository.findByBookingId(booking.getId()).isEmpty()) {
            String ticketNo = "TKT-" + booking.getBookingReference();
            String content = buildTicketText(booking, passengers, ticketNo, demoPnr);
            ticketRepository.save(new Ticket(ticketNo, booking, demoPnr, content, true));
        }

        notificationRepository.save(new InAppNotification(
                booking.getUser(),
                "Demo Booking Confirmed (" + demoPnr + ")",
                "Your demo reservation on " + booking.getTrain().getTrainNumber() + " "
                        + booking.getTrain().getTrainName() + " for " + booking.getJourneyDate() + " is confirmed.",
                "BOOKING"
        ));

        return toSummary(booking);
    }

    @Transactional
    public void markPaymentFailed(Long bookingId, String reason) {
        Booking booking = bookingRepository.findById(bookingId)
                .orElseThrow(() -> new IllegalArgumentException("Booking not found: " + bookingId));
        booking.setBookingStatus(BookingStatus.PAYMENT_FAILED);
        bookingRepository.save(booking);
        attemptRepository.save(new BookingAttempt(booking, "PAYMENT_FAILED", null, reason));
    }

    @Transactional(readOnly = true)
    public List<BookingSummaryDto> getUserBookings(Long userId) {
        return bookingRepository.findByUserIdOrderByCreatedAtDesc(userId).stream()
                .map(this::toSummary)
                .toList();
    }

    @Transactional(readOnly = true)
    public BookingSummaryDto getBookingForUser(Long bookingId, Long userId, boolean isAdmin) {
        Booking booking = bookingRepository.findById(bookingId)
                .orElseThrow(() -> new IllegalArgumentException("Booking not found: " + bookingId));
        if (!isAdmin && !booking.getUser().getId().equals(userId)) {
            throw new AccessDeniedException("You are not authorized to access this booking.");
        }
        return toSummary(booking);
    }

    @Transactional(readOnly = true)
    public Ticket getTicketForUser(Long bookingId, Long userId, boolean isAdmin) {
        Booking booking = bookingRepository.findById(bookingId)
                .orElseThrow(() -> new IllegalArgumentException("Booking not found: " + bookingId));
        if (!isAdmin && !booking.getUser().getId().equals(userId)) {
            throw new AccessDeniedException("You are not authorized to download this ticket.");
        }
        return ticketRepository.findByBookingId(bookingId)
                .orElseThrow(() -> new IllegalStateException("Ticket is not issued yet for booking: " + bookingId));
    }

    private String defaultCoachPrefix(String cls) {
        return switch (cls) {
            case "SL" -> "S";
            case "2A" -> "A";
            case "1A" -> "H";
            case "CC", "EC" -> "C";
            default -> "B";
        };
    }

    private String buildTicketText(Booking b, List<BookingPassenger> passengers, String ticketNo, String pnr) {
        StringBuilder sb = new StringBuilder();
        sb.append("========================================================\n");
        sb.append("         RAILCONNECT AI - DEMONSTRATION E-TICKET        \n");
        sb.append("   NOTE: SIMULATED DEMO BOOKING (NOT A REAL IRCTC PNR)  \n");
        sb.append("========================================================\n");
        sb.append("Ticket No   : ").append(ticketNo).append("\n");
        sb.append("Booking Ref : ").append(b.getBookingReference()).append("\n");
        sb.append("Demo PNR    : ").append(pnr).append("\n");
        sb.append("Train       : ").append(b.getTrain().getTrainNumber()).append(" - ").append(b.getTrain().getTrainName()).append("\n");
        sb.append("Route       : ").append(b.getSourceStation().getCode()).append(" -> ").append(b.getDestinationStation().getCode()).append("\n");
        sb.append("Date/Class  : ").append(b.getJourneyDate()).append(" | Class ").append(b.getTravelClass()).append("\n");
        sb.append("Total Fare  : INR ").append(b.getTotalFare()).append("\n");
        sb.append("--------------------------------------------------------\n");
        sb.append("Passengers:\n");
        for (BookingPassenger p : passengers) {
            sb.append(" - ").append(p.getPassengerName())
                    .append(" (").append(p.getAge()).append("/").append(p.getGender()).append(")")
                    .append(" -> Coach ").append(p.getAllocatedCoach())
                    .append(", Berth #").append(p.getAllocatedBerth())
                    .append(" [").append(p.getSeatStatus()).append("]\n");
        }
        sb.append("========================================================\n");
        return sb.toString();
    }

    private BookingSummaryDto toSummary(Booking b) {
        List<PassengerSummaryDto> pax = passengerRepository.findByBookingId(b.getId()).stream()
                .map(p -> new PassengerSummaryDto(
                        p.getPassengerName(), p.getAge(), p.getGender(),
                        p.getAllocatedCoach(), p.getAllocatedBerth(), p.getSeatStatus()))
                .toList();
        return new BookingSummaryDto(
                b.getId(),
                b.getBookingReference(),
                b.getPnrNumber(),
                b.getTrain().getTrainNumber(),
                b.getTrain().getTrainName(),
                b.getSourceStation().getCode(),
                b.getDestinationStation().getCode(),
                b.getJourneyDate(),
                b.getTravelClass(),
                b.getTotalFare(),
                b.getBookingStatus(),
                b.isDemo(),
                b.getCreatedAt(),
                pax
        );
    }
}
