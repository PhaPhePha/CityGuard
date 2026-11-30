package com.cityguard.backend.service;

public interface OtpMailSender {
    void sendPasswordResetOtp(String email, String displayName, String otp);
}
