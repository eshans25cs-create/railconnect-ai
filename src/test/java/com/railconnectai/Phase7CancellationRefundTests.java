package com.railconnectai;

import com.railconnectai.bookings.BookingService;
import com.railconnectai.bookings.BookingService.ApproveBookingRequest;
import com.railconnectai.bookings.BookingService.PassengerInput;
import com.railconnectai.bookings.BookingStatus;
import com.railconnectai.payments.PaymentService;
import com.railconnectai.users.User;
import com.railconnectai.users.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.empty;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles({"demo", "test"})
class Phase7CancellationRefundTests {

    @Autowired
    private BookingService bookingService;

    @Autowired
    private PaymentService paymentService;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private MockMvc mockMvc;

    @Test
    void confirmedBookingCanBeCancelledWithSandboxRefundAndNotification() throws Exception {
        User passenger = userRepository.findByEmailIgnoreCase("passenger@railconnect.demo").orElseThrow();
        var booking = bookingService.approveBooking(
                new ApproveBookingRequest(
                        1L, LocalDate.now().plusDays(4), "3A", "idem-" + UUID.randomUUID(),
                        List.of(new PassengerInput("Aarav Sharma", 29, "MALE", "LOWER", "B1", 4))
                ),
                passenger
        );
        var pay = paymentService.initiateUpiPayment(booking.bookingId(), passenger.getId(), false);
        paymentService.verifySandboxPayment(pay.paymentReference(), true);

        mockMvc.perform(get("/api/v1/bookings/" + booking.bookingId() + "/cancellation-preview")
                        .with(user("passenger@railconnect.demo").roles("PASSENGER")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.cancellationCharge").value(240.00));

        mockMvc.perform(post("/api/v1/bookings/" + booking.bookingId() + "/cancel")
                        .with(user("passenger@railconnect.demo").roles("PASSENGER"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"reason\":\"Schedule changed\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.refundStatus").value("REFUNDED"))
                .andExpect(jsonPath("$.bookingStatus").value("CANCELLED"));

        // Duplicate cancellation rejected
        mockMvc.perform(post("/api/v1/bookings/" + booking.bookingId() + "/cancel")
                        .with(user("passenger@railconnect.demo").roles("PASSENGER"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isTooManyRequests());

        var after = bookingService.getBookingForUser(booking.bookingId(), passenger.getId(), false);
        assertThat(after.status()).isEqualTo(BookingStatus.CANCELLED);

        mockMvc.perform(get("/api/v1/notifications")
                        .with(user("passenger@railconnect.demo").roles("PASSENGER")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", not(empty())));
    }
}
