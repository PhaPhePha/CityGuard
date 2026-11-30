package com.cityguard.backend.service;

import com.cityguard.backend.exception.AppException;
import org.junit.jupiter.api.Test;

import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PasswordResetOtpServiceTest {

    @Test
    void generateVerifyAndConsumeOtp_succeedsAndPreventsReuse() {
        AtomicReference<String> capturedOtp = new AtomicReference<>();
        OtpMailSender fakeSender = (email, displayName, otp) -> capturedOtp.set(otp);
        PasswordResetOtpService service = new PasswordResetOtpService(fakeSender);

        service.generateAndSendOtp("User@Example.com", "User");

        String otp = capturedOtp.get();
        assertNotNull(otp);
        assertTrue(otp.matches("\\d{6}"));

        // Cooldown blocks immediate resend
        assertThrows(AppException.class, () -> service.generateAndSendOtp("user@example.com", "User"));

        // Wrong OTP rejected
        assertThrows(AppException.class, () -> service.verifyOtpOnly("user@example.com", "000000".equals(otp) ? "999999" : "000000"));

        // Step 2: verifyOtpOnly succeeds without consuming the OTP
        assertDoesNotThrow(() -> service.verifyOtpOnly("user@example.com", otp));

        // Step 3: verifyAndConsumeOtp still succeeds after verifyOtpOnly
        assertDoesNotThrow(() -> service.verifyAndConsumeOtp("user@example.com", otp));

        // Reusing consumed OTP fails
        assertThrows(AppException.class, () -> service.verifyAndConsumeOtp("user@example.com", otp));
    }
}
