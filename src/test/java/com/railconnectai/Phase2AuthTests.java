package com.railconnectai;

import com.railconnectai.authentication.*;
import com.railconnectai.users.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles({"demo", "test"})
class Phase2AuthTests {

    @Autowired
    private RegistrationService registrationService;

    @Autowired
    private PasswordResetService passwordResetService;

    @Autowired
    private OtpVerificationRepository otpRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private MockMvc mockMvc;

    @Test
    void registrationGeneratesHashedOtpAndVerifiesAccount() {
        RegistrationRequest req = new RegistrationRequest();
        req.setFullName("Rohan Verma");
        req.setEmail("rohan.verma@example.com");
        req.setMobileNumber("9822233344");
        req.setPassword("RohanPass@2026");
        req.setConfirmPassword("RohanPass@2026");
        req.setTermsAccepted(true);

        var outcome = registrationService.registerPassenger(req);
        assertThat(outcome.user().isEmailVerified()).isFalse();
        String rawOtp = outcome.otpResult().demoOtpPreview();
        assertThat(rawOtp).hasSize(6);

        var savedOtp = otpRepository
                .findTopByTargetIdentifierIgnoreCaseAndPurposeOrderByCreatedAtDesc("rohan.verma@example.com", OtpPurpose.REGISTRATION)
                .orElseThrow();
        assertThat(savedOtp.getOtpHash()).isNotEqualTo(rawOtp);

        // Cooldown prevents immediate resend
        assertThatThrownBy(() -> registrationService.resendRegistrationOtp("rohan.verma@example.com"))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("wait");

        // Verify OTP activates user
        registrationService.verifyRegistrationOtp("rohan.verma@example.com", rawOtp);
        assertThat(userRepository.findByEmailIgnoreCase("rohan.verma@example.com").orElseThrow().isEmailVerified())
                .isTrue();

        // Reuse is rejected
        assertThatThrownBy(() -> registrationService.verifyRegistrationOtp("rohan.verma@example.com", rawOtp))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void incorrectOtpDecrementsAttemptsAndLocksOutAfterMaxAttempts() {
        RegistrationRequest req = new RegistrationRequest();
        req.setFullName("Ananya Iyer");
        req.setEmail("ananya.iyer@example.com");
        req.setMobileNumber("9833344455");
        req.setPassword("AnanyaPass@2026");
        req.setConfirmPassword("AnanyaPass@2026");
        req.setTermsAccepted(true);

        var outcome = registrationService.registerPassenger(req);
        String wrongOtp = outcome.otpResult().demoOtpPreview().equals("000000") ? "111111" : "000000";

        for (int i = 0; i < 5; i++) {
            assertThatThrownBy(() -> registrationService.verifyRegistrationOtp("ananya.iyer@example.com", wrongOtp))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("Invalid OTP");
        }

        // 6th attempt with even the right OTP should fail because it was consumed/locked
        assertThatThrownBy(() -> registrationService.verifyRegistrationOtp(
                "ananya.iyer@example.com", outcome.otpResult().demoOtpPreview()))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("already been used");
    }

    @Test
    void forgotPasswordAndResetPasswordFlowWorks() {
        var dispatch = passwordResetService.initiatePasswordReset("passenger@railconnect.demo");
        assertThat(dispatch.demoOtpPreview()).hasSize(6);

        passwordResetService.resetPassword(
                "passenger@railconnect.demo",
                dispatch.demoOtpPreview(),
                "NewDemoPass@2026",
                "NewDemoPass@2026"
        );

        var user = userRepository.findByEmailIgnoreCase("passenger@railconnect.demo").orElseThrow();
        assertThat(passwordEncoder.matches("NewDemoPass@2026", user.getPasswordHash())).isTrue();

        // Restore original demo password so manual login still matches README
        user.setPasswordHash(passwordEncoder.encode("DemoPass@123"));
        userRepository.save(user);
    }

    @Test
    void authRestEndpointsWorkEndToEnd() throws Exception {
        String registerJson = """
                {
                  "fullName": "Kabir Mehta",
                  "email": "kabir.mehta@example.com",
                  "mobileNumber": "9844455566",
                  "password": "KabirPass@2026",
                  "confirmPassword": "KabirPass@2026",
                  "termsAccepted": true
                }
                """;

        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(registerJson))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("OTP_SENT"))
                .andExpect(jsonPath("$.email").value("kabir.mehta@example.com"));
    }
}
