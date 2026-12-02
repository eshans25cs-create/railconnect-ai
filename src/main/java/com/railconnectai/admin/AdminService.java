package com.railconnectai.admin;

import com.railconnectai.bookings.Booking;
import com.railconnectai.bookings.BookingRepository;
import com.railconnectai.bookings.BookingStatus;
import com.railconnectai.incidents.IncidentReportRepository;
import com.railconnectai.luggage.ComplaintStatus;
import com.railconnectai.luggage.LostLuggageReportRepository;
import com.railconnectai.payments.PaymentRepository;
import com.railconnectai.payments.PaymentStatus;
import com.railconnectai.users.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

@Service
public class AdminService {

    private final UserRepository userRepository;
    private final BookingRepository bookingRepository;
    private final PaymentRepository paymentRepository;
    private final LostLuggageReportRepository luggageRepository;
    private final IncidentReportRepository incidentRepository;

    public AdminService(UserRepository userRepository,
                        BookingRepository bookingRepository,
                        PaymentRepository paymentRepository,
                        LostLuggageReportRepository luggageRepository,
                        IncidentReportRepository incidentRepository) {
        this.userRepository = userRepository;
        this.bookingRepository = bookingRepository;
        this.paymentRepository = paymentRepository;
        this.luggageRepository = luggageRepository;
        this.incidentRepository = incidentRepository;
    }

    public record AdminOverviewDto(
            long registeredPassengers,
            long totalBookings,
            long cancelledBookings,
            BigDecimal demoRevenue,
            long activeLuggageReports,
            long activeIncidentReports,
            long resolvedReports
    ) {
    }

    public record AdminBookingRecordDto(
            Long bookingId,
            String bookingReference,
            String pnrNumber,
            String passengerEmail,
            String trainNumber,
            BigDecimal totalFare,
            BookingStatus status
    ) {
    }

    @Transactional(readOnly = true)
    public AdminOverviewDto getOverview() {
        long users = userRepository.count();
        List<Booking> bookings = bookingRepository.findAll();
        long totalBookings = bookings.size();
        long cancelled = bookings.stream().filter(b -> b.getBookingStatus() == BookingStatus.CANCELLED).count();

        BigDecimal revenue = paymentRepository.findAll().stream()
                .filter(p -> p.getPaymentStatus() == PaymentStatus.SUCCESS)
                .map(p -> p.getAmount())
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        var luggage = luggageRepository.findAll();
        var incidents = incidentRepository.findAll();

        long activeLuggage = luggage.stream()
                .filter(l -> l.getStatus() != ComplaintStatus.RESOLVED && l.getStatus() != ComplaintStatus.CLOSED)
                .count();
        long activeIncidents = incidents.stream()
                .filter(i -> i.getStatus() != ComplaintStatus.RESOLVED && i.getStatus() != ComplaintStatus.CLOSED)
                .count();
        long resolved = (luggage.size() - activeLuggage) + (incidents.size() - activeIncidents);

        return new AdminOverviewDto(users, totalBookings, cancelled, revenue, activeLuggage, activeIncidents, resolved);
    }

    @Transactional(readOnly = true)
    public List<AdminBookingRecordDto> getBookingSupportRecords() {
        return bookingRepository.findAll().stream()
                .map(b -> new AdminBookingRecordDto(
                        b.getId(),
                        b.getBookingReference(),
                        b.getPnrNumber(),
                        b.getUser().getEmail(),
                        b.getTrain().getTrainNumber(),
                        b.getTotalFare(),
                        b.getBookingStatus()
                ))
                .toList();
    }
}
