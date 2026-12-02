package com.railconnectai.authentication;

import com.railconnectai.users.User;
import com.railconnectai.users.UserRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.regex.Pattern;

@Service
public class PasswordResetService {

    private static final Pattern STRONG_PASSWORD = Pattern.compile(
            "^(?=.*[a-z])(?=.*[A-Z])(?=.*\\d)(?=.*[@$!%*?&#^()_+=-]).{8,72}$");

    private final UserRepository userRepository;
    private final OtpService otpService;
    private final PasswordEncoder passwordEncoder;
    private final UserSessionRepository userSessionRepository;

    public PasswordResetService(UserRepository userRepository,
                                OtpService otpService,
                                PasswordEncoder passwordEncoder,
                                UserSessionRepository userSessionRepository) {
        this.userRepository = userRepository;
        this.otpService = otpService;
        this.passwordEncoder = passwordEncoder;
        this.userSessionRepository = userSessionRepository;
    }

    @Transactional
    public OtpService.OtpDispatchResult initiatePasswordReset(String email) {
        String normalizedEmail = email.trim().toLowerCase();
        User user = userRepository.findByEmailIgnoreCase(normalizedEmail)
                .orElseThrow(() -> new IllegalArgumentException("No registered account found for this email."));

        return otpService.generateAndSendOtp(user, normalizedEmail, OtpPurpose.PASSWORD_RESET);
    }

    @Transactional
    public void resetPassword(String email, String otpCode, String newPassword, String confirmPassword) {
        if (!newPassword.equals(confirmPassword)) {
            throw new IllegalArgumentException("New password and confirmation do not match.");
        }
        if (!STRONG_PASSWORD.matcher(newPassword).matches()) {
            throw new IllegalArgumentException(
                    "Password must be 8-72 characters with uppercase, lowercase, digit, and special character.");
        }

        String normalizedEmail = email.trim().toLowerCase();
        User user = userRepository.findByEmailIgnoreCase(normalizedEmail)
                .orElseThrow(() -> new IllegalArgumentException("No registered account found for this email."));

        otpService.verifyOtp(normalizedEmail, OtpPurpose.PASSWORD_RESET, otpCode);

        user.setPasswordHash(passwordEncoder.encode(newPassword));
        userRepository.save(user);
        userSessionRepository.deactivateAllByUserId(user.getId());
    }
}
