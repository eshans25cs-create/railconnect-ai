package com.railconnectai.authentication;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {

    private final RegistrationService registrationService;
    private final PasswordResetService passwordResetService;

    public AuthController(RegistrationService registrationService,
                          PasswordResetService passwordResetService) {
        this.registrationService = registrationService;
        this.passwordResetService = passwordResetService;
    }

    @PostMapping("/register")
    public ResponseEntity<AuthDtos.AuthMessageResponse> register(@Valid @RequestBody RegistrationRequest request) {
        var outcome = registrationService.registerPassenger(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(new AuthDtos.AuthMessageResponse(
                "OTP_SENT",
                "Registration initiated. Please verify the 6-digit OTP sent to your email.",
                outcome.user().getEmail()
        ));
    }

    @PostMapping("/verify-otp")
    public ResponseEntity<AuthDtos.AuthMessageResponse> verifyOtp(@Valid @RequestBody AuthDtos.VerifyOtpRequest request) {
        registrationService.verifyRegistrationOtp(request.email(), request.otp());
        return ResponseEntity.ok(new AuthDtos.AuthMessageResponse(
                "VERIFIED",
                "Email verified successfully. You may now sign in.",
                request.email().trim().toLowerCase()
        ));
    }

    @PostMapping("/resend-otp")
    public ResponseEntity<AuthDtos.AuthMessageResponse> resendOtp(@Valid @RequestBody AuthDtos.EmailRequest request) {
        var result = registrationService.resendRegistrationOtp(request.email());
        return ResponseEntity.ok(new AuthDtos.AuthMessageResponse(
                "OTP_RESENT",
                "A new verification OTP has been dispatched.",
                result.targetEmail()
        ));
    }

    @PostMapping("/forgot-password")
    public ResponseEntity<AuthDtos.AuthMessageResponse> forgotPassword(@Valid @RequestBody AuthDtos.EmailRequest request) {
        var result = passwordResetService.initiatePasswordReset(request.email());
        return ResponseEntity.ok(new AuthDtos.AuthMessageResponse(
                "RESET_OTP_SENT",
                "Password reset OTP dispatched to your registered email.",
                result.targetEmail()
        ));
    }

    @PostMapping("/reset-password")
    public ResponseEntity<AuthDtos.AuthMessageResponse> resetPassword(@Valid @RequestBody AuthDtos.ResetPasswordRequest request) {
        passwordResetService.resetPassword(request.email(), request.otp(), request.newPassword(), request.confirmPassword());
        return ResponseEntity.ok(new AuthDtos.AuthMessageResponse(
                "PASSWORD_RESET",
                "Password updated successfully. Please sign in with your new password.",
                request.email().trim().toLowerCase()
        ));
    }

    @PostMapping("/logout")
    public ResponseEntity<AuthDtos.AuthMessageResponse> logout(HttpServletRequest request) {
        var session = request.getSession(false);
        if (session != null) {
            session.invalidate();
        }
        SecurityContextHolder.clearContext();
        return ResponseEntity.ok(new AuthDtos.AuthMessageResponse(
                "LOGGED_OUT",
                "Session terminated successfully.",
                null
        ));
    }
}
