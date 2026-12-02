package com.railconnectai.payments;

import com.railconnectai.payments.PaymentService.PaymentInitiationResponse;
import com.railconnectai.payments.PaymentService.PaymentStatusResponse;
import com.railconnectai.security.SecurityService;
import com.railconnectai.users.User;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/payments")
public class PaymentController {

    private final PaymentService paymentService;
    private final SecurityService securityService;

    public PaymentController(PaymentService paymentService, SecurityService securityService) {
        this.paymentService = paymentService;
        this.securityService = securityService;
    }

    public record InitiatePaymentRequest(@NotNull Long bookingId) {
    }

    public record VerifyPaymentRequest(@NotBlank String paymentReference, boolean success) {
    }

    public record WebhookRequest(
            @NotBlank String eventId,
            @NotBlank String paymentReference,
            @NotBlank String eventType
    ) {
    }

    @PostMapping("/initiate")
    public PaymentInitiationResponse initiate(@Valid @RequestBody InitiatePaymentRequest request) {
        User user = securityService.getAuthenticatedUser()
                .orElseThrow(() -> new AccessDeniedException("Authentication required."));
        boolean isAdmin = user.getRoles().stream()
                .anyMatch(r -> "ROLE_SUPER_ADMIN".equals(r.getName()));
        return paymentService.initiateUpiPayment(request.bookingId(), user.getId(), isAdmin);
    }

    @PostMapping("/verify")
    public PaymentStatusResponse verify(@Valid @RequestBody VerifyPaymentRequest request) {
        securityService.getAuthenticatedUser()
                .orElseThrow(() -> new AccessDeniedException("Authentication required."));
        return paymentService.verifySandboxPayment(request.paymentReference(), request.success());
    }

    @PostMapping("/webhook")
    public PaymentStatusResponse webhook(
            @Valid @RequestBody WebhookRequest request,
            @RequestHeader(value = "X-RailConnect-Signature", required = false) String signature) {
        return paymentService.processSignedWebhook(
                request.eventId(), request.paymentReference(), request.eventType(), signature);
    }

    @GetMapping("/{paymentId}")
    public PaymentStatusResponse getPayment(@PathVariable Long paymentId) {
        securityService.getAuthenticatedUser()
                .orElseThrow(() -> new AccessDeniedException("Authentication required."));
        return paymentService.getPayment(paymentId);
    }
}
