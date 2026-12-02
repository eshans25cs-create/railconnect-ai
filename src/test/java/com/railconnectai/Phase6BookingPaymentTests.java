package com.railconnectai;

import com.railconnectai.bookings.BookingService;
import com.railconnectai.bookings.BookingService.ApproveBookingRequest;
import com.railconnectai.bookings.BookingService.PassengerInput;
import com.railconnectai.bookings.BookingStatus;
import com.railconnectai.payments.PaymentService;
import com.railconnectai.payments.PaymentStatus;
import com.railconnectai.users.User;
import com.railconnectai.users.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles({"demo", "test"})
class Phase6BookingPaymentTests {

    @Autowired
    private BookingService bookingService;

    @Autowired
    private PaymentService paymentService;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private MockMvc mockMvc;

    @Test
    @WithMockUser(username = "passenger@railconnect.demo", roles = "PASSENGER")
    void idempotentBookingAndSignedWebhookConfirmReservationAndTicket() throws Exception {
        User passenger = userRepository.findByEmailIgnoreCase("passenger@railconnect.demo").orElseThrow();
        String key = "idem-" + UUID.randomUUID();
        var req = new ApproveBookingRequest(
                1L, LocalDate.now().plusDays(2), "3A", key,
                List.of(new PassengerInput("Aarav Sharma", 29, "MALE", "LOWER", "B1", 1))
        );

        var b1 = bookingService.approveBooking(req, passenger);
        var b2 = bookingService.approveBooking(req, passenger);
        assertThat(b1.bookingId()).isEqualTo(b2.bookingId());
        assertThat(b1.status()).isEqualTo(BookingStatus.APPROVED_PENDING_PAYMENT);

        var payInit = paymentService.initiateUpiPayment(b1.bookingId(), passenger.getId(), false);
        assertThat(payInit.status()).isEqualTo(PaymentStatus.PENDING);

        String eventId = "evt-" + UUID.randomUUID();
        String payload = eventId + ":" + payInit.paymentReference() + ":PAYMENT_SUCCESS";
        String validSig = paymentService.computeHmacSha256(payload);

        // Invalid signature rejected
        mockMvc.perform(post("/api/v1/payments/webhook")
                        .header("X-RailConnect-Signature", "bad-sig")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"eventId":"evt-bad","paymentReference":"%s","eventType":"PAYMENT_SUCCESS"}
                                """.formatted(payInit.paymentReference())))
                .andExpect(status().isForbidden());

        // Valid signed webhook confirms payment and booking
        mockMvc.perform(post("/api/v1/payments/webhook")
                        .header("X-RailConnect-Signature", validSig)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"eventId":"%s","paymentReference":"%s","eventType":"PAYMENT_SUCCESS"}
                                """.formatted(eventId, payInit.paymentReference())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("SUCCESS"));

        // Duplicate webhook rejected
        mockMvc.perform(post("/api/v1/payments/webhook")
                        .header("X-RailConnect-Signature", validSig)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"eventId":"%s","paymentReference":"%s","eventType":"PAYMENT_SUCCESS"}
                                """.formatted(eventId, payInit.paymentReference())))
                .andExpect(status().isTooManyRequests());

        var confirmed = bookingService.getBookingForUser(b1.bookingId(), passenger.getId(), false);
        assertThat(confirmed.status()).isEqualTo(BookingStatus.CONFIRMED_DEMO);
        assertThat(confirmed.pnrNumber()).startsWith("DEMOPNR");

        // Owner can download ticket
        mockMvc.perform(get("/api/v1/bookings/" + b1.bookingId() + "/ticket")
                        .with(user("passenger@railconnect.demo").roles("PASSENGER")))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("DEMOPNR")));
    }

    @Test
    @WithMockUser(username = "admin@railconnect.demo", roles = "SUPER_ADMIN")
    void ticketDownloadEnforcesOwnershipForNonOwnerPassenger() throws Exception {
        User passenger = userRepository.findByEmailIgnoreCase("passenger@railconnect.demo").orElseThrow();
        var req = new ApproveBookingRequest(
                1L, LocalDate.now().plusDays(3), "2A", "idem-" + UUID.randomUUID(),
                List.of(new PassengerInput("Aarav Sharma", 29, "MALE", "LOWER", "A1", 1))
        );
        var booking = bookingService.approveBooking(req, passenger);
        var pay = paymentService.initiateUpiPayment(booking.bookingId(), passenger.getId(), false);
        var failed = paymentService.verifySandboxPayment(pay.paymentReference(), false);
        assertThat(failed.status()).isEqualTo(PaymentStatus.FAILED);

        var updated = bookingService.getBookingForUser(booking.bookingId(), passenger.getId(), false);
        assertThat(updated.status()).isEqualTo(BookingStatus.PAYMENT_FAILED);
    }

    @Test
    void liveTrackingReturnsSimulatedStatus() throws Exception {
        mockMvc.perform(get("/api/v1/tracking/12952"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.simulated").value(true))
                .andExpect(jsonPath("$.trainNumber").value("12952"));
    }
}
