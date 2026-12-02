package com.railconnectai.bookings;

import com.railconnectai.bookings.BookingService.ApproveBookingRequest;
import com.railconnectai.bookings.BookingService.BookingPreviewRequest;
import com.railconnectai.bookings.BookingService.BookingPreviewResponse;
import com.railconnectai.bookings.BookingService.BookingSummaryDto;
import com.railconnectai.cancellations.CancellationService;
import com.railconnectai.cancellations.CancellationService.CancellationPreviewDto;
import com.railconnectai.cancellations.CancellationService.CancellationResultDto;
import com.railconnectai.security.SecurityService;
import com.railconnectai.users.User;
import jakarta.validation.Valid;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.bind.annotation.*;

import java.nio.charset.StandardCharsets;
import java.util.List;

@RestController
@RequestMapping("/api/v1/bookings")
public class BookingController {

    private final BookingService bookingService;
    private final CancellationService cancellationService;
    private final SecurityService securityService;

    public BookingController(BookingService bookingService,
                             CancellationService cancellationService,
                             SecurityService securityService) {
        this.bookingService = bookingService;
        this.cancellationService = cancellationService;
        this.securityService = securityService;
    }

    public record CancelBookingRequest(String reason) {
    }

    @PostMapping("/preview")
    public BookingPreviewResponse preview(@Valid @RequestBody BookingPreviewRequest request) {
        return bookingService.previewBooking(request);
    }

    @PostMapping("/approve")
    public ResponseEntity<BookingSummaryDto> approve(@Valid @RequestBody ApproveBookingRequest request) {
        User user = requireCurrentUser();
        return ResponseEntity.status(HttpStatus.CREATED).body(bookingService.approveBooking(request, user));
    }

    @GetMapping
    public List<BookingSummaryDto> listMyBookings() {
        User user = requireCurrentUser();
        return bookingService.getUserBookings(user.getId());
    }

    @GetMapping("/{bookingId}")
    public BookingSummaryDto getBooking(@PathVariable Long bookingId) {
        User user = requireCurrentUser();
        return bookingService.getBookingForUser(bookingId, user.getId(), isAdmin(user));
    }

    @GetMapping("/{bookingId}/ticket")
    public ResponseEntity<byte[]> downloadTicket(@PathVariable Long bookingId) {
        User user = requireCurrentUser();
        var ticket = bookingService.getTicketForUser(bookingId, user.getId(), isAdmin(user));
        byte[] bytes = ticket.getTicketContent().getBytes(StandardCharsets.UTF_8);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + ticket.getTicketNumber() + ".txt\"")
                .contentType(MediaType.TEXT_PLAIN)
                .body(bytes);
    }

    @GetMapping("/{bookingId}/cancellation-preview")
    public CancellationPreviewDto previewCancellation(@PathVariable Long bookingId) {
        User user = requireCurrentUser();
        return cancellationService.previewCancellation(bookingId, user.getId(), isAdmin(user));
    }

    @PostMapping("/{bookingId}/cancel")
    public CancellationResultDto cancelBooking(@PathVariable Long bookingId,
                                               @RequestBody(required = false) CancelBookingRequest request) {
        User user = requireCurrentUser();
        String reason = request != null && request.reason() != null ? request.reason() : "Passenger requested cancellation";
        return cancellationService.cancelBooking(bookingId, reason, user.getId(), isAdmin(user));
    }

    private User requireCurrentUser() {
        return securityService.getAuthenticatedUser()
                .orElseThrow(() -> new AccessDeniedException("Authentication is required."));
    }

    private boolean isAdmin(User user) {
        return user.getRoles().stream()
                .anyMatch(r -> "ROLE_SUPER_ADMIN".equals(r.getName()) || "ROLE_BOOKING_SUPPORT".equals(r.getName()));
    }
}
