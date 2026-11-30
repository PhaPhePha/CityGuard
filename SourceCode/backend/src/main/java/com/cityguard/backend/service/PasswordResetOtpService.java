package com.cityguard.backend.service;

import com.cityguard.backend.enums.ErrorCode;
import com.cityguard.backend.exception.AppException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Service
@RequiredArgsConstructor
public class PasswordResetOtpService {

    private static final Duration OTP_TTL = Duration.ofMinutes(5);
    private static final Duration RESEND_COOLDOWN = Duration.ofSeconds(60);
    private static final int MAX_ATTEMPTS = 5;

    private final OtpMailSender otpMailSender;
    private final SecureRandom secureRandom = new SecureRandom();
    private final Map<String, OtpRecord> store = new ConcurrentHashMap<>();

    public void generateAndSendOtp(String rawEmail, String displayName) {
        String email = normalizeEmail(rawEmail);
        Instant now = Instant.now();
        purgeExpired(now);

        OtpRecord existing = store.get(email);
        if (existing != null && now.isBefore(existing.resendAvailableAt)) {
            long waitSeconds = Math.max(1L, Duration.between(now, existing.resendAvailableAt).toSeconds());
            throw new AppException(
                    ErrorCode.INVALID_INPUT,
                    "Vui lòng đợi " + waitSeconds + " giây trước khi yêu cầu gửi lại mã OTP"
            );
        }

        String otp = String.format(Locale.ROOT, "%06d", secureRandom.nextInt(1_000_000));
        otpMailSender.sendPasswordResetOtp(email, displayName, otp);

        store.put(email, new OtpRecord(
                sha256(otp),
                now.plus(OTP_TTL),
                now.plus(RESEND_COOLDOWN),
                0
        ));
    }

    public void verifyOtpOnly(String rawEmail, String rawOtp) {
        checkOtpInternal(rawEmail, rawOtp, false);
    }

    public void verifyAndConsumeOtp(String rawEmail, String rawOtp) {
        checkOtpInternal(rawEmail, rawOtp, true);
    }

    private void checkOtpInternal(String rawEmail, String rawOtp, boolean consume) {
        String email = normalizeEmail(rawEmail);
        String otp = rawOtp == null ? "" : rawOtp.trim();
        Instant now = Instant.now();

        OtpRecord record = store.get(email);
        if (record == null || !now.isBefore(record.expiresAt)) {
            store.remove(email);
            throw new AppException(ErrorCode.INVALID_INPUT, "Mã OTP không hợp lệ hoặc đã hết hạn");
        }

        byte[] candidateHash = sha256(otp);
        if (!MessageDigest.isEqual(record.otpHash, candidateHash)) {
            int attempts = record.attempts + 1;
            if (attempts >= MAX_ATTEMPTS) {
                store.remove(email);
                throw new AppException(
                        ErrorCode.INVALID_INPUT,
                        "Bạn đã nhập sai OTP quá số lần cho phép, vui lòng yêu cầu mã mới"
                );
            }
            store.put(email, new OtpRecord(record.otpHash, record.expiresAt, record.resendAvailableAt, attempts));
            throw new AppException(ErrorCode.INVALID_INPUT, "Mã OTP không chính xác");
        }

        if (consume) {
            store.remove(email);
        } else {
            // Gia hạn thêm 5 phút để người dùng thoải mái nhập mật khẩu mới ở bước kế tiếp
            store.put(email, new OtpRecord(record.otpHash, now.plus(OTP_TTL), record.resendAvailableAt, 0));
        }
    }

    private void purgeExpired(Instant now) {
        store.entrySet().removeIf(entry -> !now.isBefore(entry.getValue().expiresAt));
    }

    private static String normalizeEmail(String email) {
        return email == null ? "" : email.trim().toLowerCase(Locale.ROOT);
    }

    private static byte[] sha256(String input) {
        try {
            return MessageDigest.getInstance("SHA-256").digest(input.getBytes(StandardCharsets.UTF_8));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 unavailable", e);
        }
    }

    private record OtpRecord(
            byte[] otpHash,
            Instant expiresAt,
            Instant resendAvailableAt,
            int attempts
    ) {}
}
