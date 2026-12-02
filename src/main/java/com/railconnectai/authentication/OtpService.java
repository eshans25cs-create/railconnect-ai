package com.railconnectai.authentication;

import com.railconnectai.notifications.EmailNotificationService;
import com.railconnectai.users.User;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.List;

@Service
public class OtpService {

    private static final SecureRandom SECURE_RANDOM = new SecureRandom();
    private static final Duration OTP_EXPIRY = Duration.ofMinutes(5);
    private static final Duration RESEND_COOLDOWN = Duration.ofSeconds(60);
    private static final int MAX_ATTEMPTS = 5;

    private final OtpVerificationRepository otpRepository;
    private final PasswordEncoder passwordEncoder;
    private final EmailNotificationService emailNotificationService;
    private final String operatingMode;
    private final String mailHost;

    public OtpService(OtpVerificationRepository otpRepository,
                      PasswordEncoder passwordEncoder,
                      EmailNotificationService emailNotificationService,
                      @Value("${railconnect.mode:DEMO}") String operatingMode,
                      @Value("${spring.mail.host:localhost}") String mailHost) {
        this.otpRepository = otpRepository;
        this.passwordEncoder = passwordEncoder;
        this.emailNotificationService = emailNotificationService;
        this.operatingMode = operatingMode;
        this.mailHost = mailHost;
    }

    public record OtpDispatchResult(String targetEmail, Instant expiresAt, String demoOtpPreview) {
    }

    @Transactional
    public OtpDispatchResult generateAndSendOtp(User user, String email, OtpPurpose purpose) {
        String normalizedEmail = email.trim().toLowerCase();

        otpRepository.findTopByTargetIdentifierIgnoreCaseAndPurposeOrderByCreatedAtDesc(normalizedEmail, purpose)
                .ifPresent(existing -> {
                    Instant cooldownEnd = existing.getCreatedAt().plus(RESEND_COOLDOWN);
                    if (!existing.isConsumed() && Instant.now().isBefore(cooldownEnd)) {
                        long waitSeconds = Duration.between(Instant.now(), cooldownEnd).toSeconds() + 1;
                        throw new IllegalStateException("Please wait " + waitSeconds + " seconds before requesting another OTP.");
                    }
                });

        // Invalidate any previous unconsumed OTPs for this identifier and purpose
        List<OtpVerification> activeOtps = otpRepository
                .findByTargetIdentifierIgnoreCaseAndPurposeAndConsumedFalse(normalizedEmail, purpose);
        for (OtpVerification old : activeOtps) {
            old.setConsumed(true);
        }
        otpRepository.saveAll(activeOtps);

        String rawOtp = String.format("%06d", SECURE_RANDOM.nextInt(1_000_000));
        String otpHash = passwordEncoder.encode(rawOtp);
        Instant expiresAt = Instant.now().plus(OTP_EXPIRY);

        OtpVerification verification = new OtpVerification(
                user, normalizedEmail, purpose, otpHash, expiresAt, MAX_ATTEMPTS);
        otpRepository.save(verification);

        String purposeLabel = purpose == OtpPurpose.REGISTRATION ? "Account Verification" : "Password Reset";
        emailNotificationService.sendOtpEmail(normalizedEmail, rawOtp, purposeLabel);

        String demoPreview = ("DEMO".equalsIgnoreCase(operatingMode) && "localhost".equalsIgnoreCase(mailHost))
                ? rawOtp : null;
        return new OtpDispatchResult(normalizedEmail, expiresAt, demoPreview);
    }

    @Transactional(noRollbackFor = IllegalArgumentException.class)
    public OtpVerification verifyOtp(String email, OtpPurpose purpose, String rawOtp) {
        String normalizedEmail = email.trim().toLowerCase();
        OtpVerification record = otpRepository
                .findTopByTargetIdentifierIgnoreCaseAndPurposeOrderByCreatedAtDesc(normalizedEmail, purpose)
                .orElseThrow(() -> new IllegalArgumentException("No active OTP found. Please request a new OTP."));

        if (record.isConsumed()) {
            throw new IllegalArgumentException("This OTP has already been used. Please request a new OTP.");
        }
        if (Instant.now().isAfter(record.getExpiresAt())) {
            record.setConsumed(true);
            otpRepository.save(record);
            throw new IllegalArgumentException("OTP has expired. Please request a new OTP.");
        }
        if (record.getAttempts() >= record.getMaxAttempts()) {
            record.setConsumed(true);
            otpRepository.save(record);
            throw new IllegalArgumentException("Maximum OTP verification attempts exceeded. Please request a new OTP.");
        }

        record.incrementAttempts();
        if (!passwordEncoder.matches(rawOtp.trim(), record.getOtpHash())) {
            if (record.getAttempts() >= record.getMaxAttempts()) {
                record.setConsumed(true);
            }
            otpRepository.save(record);
            int remaining = Math.max(0, record.getMaxAttempts() - record.getAttempts());
            throw new IllegalArgumentException("Invalid OTP. Remaining attempts: " + remaining);
        }

        record.setConsumed(true);
        record.setVerifiedAt(Instant.now());
        return otpRepository.save(record);
    }
}
