package com.railconnectai.payments;

import com.railconnectai.bookings.Booking;
import com.railconnectai.bookings.BookingRepository;
import com.railconnectai.bookings.BookingService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.UUID;

@Service
public class PaymentService {

    private final PaymentRepository paymentRepository;
    private final PaymentWebhookRepository webhookRepository;
    private final BookingRepository bookingRepository;
    private final BookingService bookingService;
    private final String merchantId;
    private final String webhookSecret;

    public PaymentService(PaymentRepository paymentRepository,
                          PaymentWebhookRepository webhookRepository,
                          BookingRepository bookingRepository,
                          BookingService bookingService,
                          @Value("${railconnect.payment.merchant-id:RAILCONNECT_DEMO}") String merchantId,
                          @Value("${railconnect.payment.webhook-secret:demo-webhook-secret}") String webhookSecret) {
        this.paymentRepository = paymentRepository;
        this.webhookRepository = webhookRepository;
        this.bookingRepository = bookingRepository;
        this.bookingService = bookingService;
        this.merchantId = merchantId;
        this.webhookSecret = webhookSecret;
    }

    public record PaymentInitiationResponse(
            Long paymentId,
            String paymentReference,
            Long bookingId,
            BigDecimal amount,
            PaymentStatus status,
            String upiIntentUri,
            boolean sandboxMode
    ) {
    }

    public record PaymentStatusResponse(
            Long paymentId,
            String paymentReference,
            Long bookingId,
            BigDecimal amount,
            PaymentStatus status,
            String gatewayTransactionId,
            boolean sandboxMode
    ) {
    }

    @Transactional
    public PaymentInitiationResponse initiateUpiPayment(Long bookingId, Long userId, boolean isAdmin) {
        Booking booking = bookingRepository.findById(bookingId)
                .orElseThrow(() -> new IllegalArgumentException("Booking not found: " + bookingId));
        if (!isAdmin && !booking.getUser().getId().equals(userId)) {
            throw new AccessDeniedException("Unauthorized payment initiation attempt.");
        }

        var existingOpt = paymentRepository.findTopByBookingIdOrderByCreatedAtDesc(bookingId);
        if (existingOpt.isPresent()) {
            Payment existing = existingOpt.get();
            if (existing.getPaymentStatus() == PaymentStatus.SUCCESS) {
                throw new IllegalStateException("Payment has already succeeded for this booking.");
            }
            if (existing.getPaymentStatus() == PaymentStatus.PENDING) {
                return toInitiationResponse(existing, booking);
            }
        }

        String payRef = "PAY-UPI-" + UUID.randomUUID().toString().substring(0, 10).toUpperCase();
        Payment payment = paymentRepository.save(new Payment(
                payRef, booking, booking.getTotalFare(), PaymentStatus.PENDING, true));
        return toInitiationResponse(payment, booking);
    }

    @Transactional
    public PaymentStatusResponse verifySandboxPayment(String paymentReference, boolean success) {
        Payment payment = paymentRepository.findByPaymentReference(paymentReference)
                .orElseThrow(() -> new IllegalArgumentException("Payment not found: " + paymentReference));

        if (payment.getPaymentStatus() == PaymentStatus.SUCCESS) {
            return toStatusResponse(payment);
        }

        if (success) {
            payment.setPaymentStatus(PaymentStatus.SUCCESS);
            payment.setGatewayTransactionId("UPI-SBX-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase());
            paymentRepository.save(payment);
            bookingService.finalizeReservationAfterPayment(payment.getBooking().getId());
        } else {
            payment.setPaymentStatus(PaymentStatus.FAILED);
            paymentRepository.save(payment);
            bookingService.markPaymentFailed(payment.getBooking().getId(), "UPI sandbox payment declined");
        }
        return toStatusResponse(payment);
    }

    @Transactional
    public PaymentStatusResponse processSignedWebhook(String eventId,
                                                      String paymentReference,
                                                      String eventType,
                                                      String signatureHex) {
        if (webhookRepository.existsByEventId(eventId)) {
            throw new IllegalStateException("Duplicate webhook event ignored: " + eventId);
        }

        String payload = eventId + ":" + paymentReference + ":" + eventType;
        String expectedSig = computeHmacSha256(payload);
        boolean valid = signatureHex != null && MessageDigest.isEqual(
                expectedSig.getBytes(StandardCharsets.UTF_8),
                signatureHex.trim().toLowerCase().getBytes(StandardCharsets.UTF_8)
        );

        webhookRepository.save(new PaymentWebhook(eventId, paymentReference, eventType, valid, payload));

        if (!valid) {
            throw new SecurityException("Invalid payment webhook signature.");
        }

        boolean success = "PAYMENT_SUCCESS".equalsIgnoreCase(eventType);
        return verifySandboxPayment(paymentReference, success);
    }

    @Transactional(readOnly = true)
    public PaymentStatusResponse getPayment(Long paymentId) {
        Payment payment = paymentRepository.findById(paymentId)
                .orElseThrow(() -> new IllegalArgumentException("Payment not found: " + paymentId));
        return toStatusResponse(payment);
    }

    public String computeHmacSha256(String data) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(webhookSecret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            return HexFormat.of().formatHex(mac.doFinal(data.getBytes(StandardCharsets.UTF_8)));
        } catch (Exception ex) {
            throw new IllegalStateException("HMAC computation failed", ex);
        }
    }

    private PaymentInitiationResponse toInitiationResponse(Payment p, Booking b) {
        String upiUri = "upi://pay?pa=railconnect@sandboxupi&pn=" + merchantId
                + "&tr=" + p.getPaymentReference()
                + "&tn=Demo%20Booking%20" + b.getBookingReference()
                + "&am=" + p.getAmount()
                + "&cu=INR";
        return new PaymentInitiationResponse(
                p.getId(), p.getPaymentReference(), b.getId(), p.getAmount(),
                p.getPaymentStatus(), upiUri, p.isSandbox());
    }

    private PaymentStatusResponse toStatusResponse(Payment p) {
        return new PaymentStatusResponse(
                p.getId(), p.getPaymentReference(), p.getBooking().getId(),
                p.getAmount(), p.getPaymentStatus(), p.getGatewayTransactionId(), p.isSandbox());
    }
}
