package com.railconnectai.authentication;

import com.railconnectai.users.Role;
import com.railconnectai.users.RoleRepository;
import com.railconnectai.users.User;
import com.railconnectai.users.UserRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class RegistrationService {

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;
    private final OtpService otpService;

    public RegistrationService(UserRepository userRepository,
                               RoleRepository roleRepository,
                               PasswordEncoder passwordEncoder,
                               OtpService otpService) {
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.passwordEncoder = passwordEncoder;
        this.otpService = otpService;
    }

    public record RegistrationOutcome(User user, OtpService.OtpDispatchResult otpResult) {
    }

    @Transactional
    public RegistrationOutcome registerPassenger(RegistrationRequest request) {
        String normalizedEmail = request.getEmail().trim().toLowerCase();
        String normalizedMobile = normalizeMobile(request.getMobileNumber());

        if (!request.getPassword().equals(request.getConfirmPassword())) {
            throw new IllegalArgumentException("Passwords do not match.");
        }
        if (userRepository.existsByEmailIgnoreCase(normalizedEmail)) {
            throw new IllegalArgumentException("An account with this email already exists.");
        }
        if (userRepository.existsByMobileNumber(normalizedMobile)) {
            throw new IllegalArgumentException("An account with this mobile number already exists.");
        }

        Role passengerRole = roleRepository.findByName("ROLE_PASSENGER")
                .orElseThrow(() -> new IllegalStateException("Default ROLE_PASSENGER not found in database."));

        User user = new User(
                request.getFullName().trim(),
                normalizedEmail,
                normalizedMobile,
                passwordEncoder.encode(request.getPassword()),
                request.isTermsAccepted()
        );
        user.addRole(passengerRole);
        user.setEmailVerified(false);

        User saved = userRepository.save(user);
        OtpService.OtpDispatchResult otpResult = otpService.generateAndSendOtp(saved, normalizedEmail, OtpPurpose.REGISTRATION);
        return new RegistrationOutcome(saved, otpResult);
    }

    @Transactional(noRollbackFor = IllegalArgumentException.class)
    public void verifyRegistrationOtp(String email, String otpCode) {
        String normalizedEmail = email.trim().toLowerCase();
        User user = userRepository.findByEmailIgnoreCase(normalizedEmail)
                .orElseThrow(() -> new IllegalArgumentException("No account found for this email."));

        if (user.isEmailVerified()) {
            throw new IllegalStateException("This account is already verified.");
        }
        otpService.verifyOtp(normalizedEmail, OtpPurpose.REGISTRATION, otpCode);
        user.setEmailVerified(true);
        userRepository.save(user);
    }

    @Transactional
    public OtpService.OtpDispatchResult resendRegistrationOtp(String email) {
        String normalizedEmail = email.trim().toLowerCase();
        User user = userRepository.findByEmailIgnoreCase(normalizedEmail)
                .orElseThrow(() -> new IllegalArgumentException("No account found for this email."));

        if (user.isEmailVerified()) {
            throw new IllegalStateException("This account is already verified.");
        }
        return otpService.generateAndSendOtp(user, normalizedEmail, OtpPurpose.REGISTRATION);
    }

    private String normalizeMobile(String mobile) {
        String digits = mobile.trim();
        if (digits.startsWith("+91")) {
            return digits;
        }
        return "+91" + digits;
    }
}
