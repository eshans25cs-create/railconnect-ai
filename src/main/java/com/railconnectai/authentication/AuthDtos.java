package com.railconnectai.authentication;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public final class AuthDtos {

    private AuthDtos() {
    }

    public record VerifyOtpRequest(
            @NotBlank @Email String email,
            @NotBlank @Pattern(regexp = "^\\d{6}$", message = "OTP must be a 6-digit code") String otp
    ) {
    }

    public record EmailRequest(
            @NotBlank @Email String email
    ) {
    }

    public record ResetPasswordRequest(
            @NotBlank @Email String email,
            @NotBlank @Pattern(regexp = "^\\d{6}$", message = "OTP must be a 6-digit code") String otp,
            @NotBlank @Size(min = 8, max = 72) String newPassword,
            @NotBlank String confirmPassword
    ) {
    }

    public record AuthMessageResponse(
            String status,
            String message,
            String email
    ) {
    }
}
