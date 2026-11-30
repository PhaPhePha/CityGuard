package com.cityguard.backend.service.impl;

import com.cityguard.backend.enums.ErrorCode;
import com.cityguard.backend.exception.AppException;
import com.cityguard.backend.service.OtpMailSender;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;

@Slf4j
@Component
public class WebhookOtpMailSender implements OtpMailSender {

    private final String webhookUrl;
    private final String webhookSecret;
    private final HttpClient httpClient;

    public WebhookOtpMailSender(
            @Value("${OTP_WEBHOOK_URL:}") String webhookUrl,
            @Value("${OTP_WEBHOOK_SECRET:}") String webhookSecret
    ) {
        this.webhookUrl = webhookUrl == null ? "" : webhookUrl.trim();
        this.webhookSecret = webhookSecret == null ? "" : webhookSecret.trim();
        this.httpClient = HttpClient.newBuilder()
                .followRedirects(HttpClient.Redirect.NEVER)
                .connectTimeout(Duration.ofSeconds(10))
                .build();
    }

    @Override
    public void sendPasswordResetOtp(String email, String displayName, String otp) {
        if (webhookUrl.isBlank()) {
            throw new AppException(
                    ErrorCode.INTERNAL_SERVER_ERROR,
                    "Dịch vụ gửi mã OTP chưa được cấu hình (thiếu OTP_WEBHOOK_URL)"
            );
        }

        try {
            String jsonBody = buildJsonPayload(email, displayName, otp, webhookSecret);
            HttpRequest postRequest = HttpRequest.newBuilder()
                    .uri(URI.create(webhookUrl))
                    .timeout(Duration.ofSeconds(15))
                    .header("Content-Type", "application/json; charset=UTF-8")
                    .POST(HttpRequest.BodyPublishers.ofString(jsonBody))
                    .build();

            HttpResponse<String> response = httpClient.send(postRequest, HttpResponse.BodyHandlers.ofString());
            int status = response.statusCode();

            // Google Apps Script Web App trả 302 tới script.googleusercontent.com sau khi chạy xong doPost
            if (status == 301 || status == 302 || status == 303 || status == 307 || status == 308) {
                String location = response.headers().firstValue("Location").orElse("");
                if (!location.isBlank()) {
                    HttpRequest getRedirect = HttpRequest.newBuilder()
                            .uri(URI.create(location))
                            .timeout(Duration.ofSeconds(15))
                            .GET()
                            .build();
                    response = httpClient.send(getRedirect, HttpResponse.BodyHandlers.ofString());
                    status = response.statusCode();
                } else {
                    return;
                }
            }

            String body = response.body() == null ? "" : response.body();
            if (status >= 400 || body.replace(" ", "").contains("\"success\":false")) {
                log.error("OTP webhook trả về lỗi HTTP {}: {}", status, body);
                throw new AppException(
                        ErrorCode.INTERNAL_SERVER_ERROR,
                        "Không gửi được email OTP, vui lòng thử lại sau"
                );
            }
        } catch (AppException e) {
            throw e;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new AppException(ErrorCode.INTERNAL_SERVER_ERROR, "Quá trình gửi OTP bị gián đoạn");
        } catch (IOException | IllegalArgumentException e) {
            log.error("Lỗi kết nối OTP webhook: {}", e.getMessage());
            throw new AppException(
                    ErrorCode.INTERNAL_SERVER_ERROR,
                    "Không kết nối được dịch vụ gửi email OTP, vui lòng thử lại sau"
            );
        }
    }

    private static String buildJsonPayload(String email, String displayName, String otp, String secret) {
        StringBuilder sb = new StringBuilder("{");
        sb.append("\"email\":\"").append(escapeJson(email)).append("\",");
        sb.append("\"displayName\":\"").append(escapeJson(displayName == null ? "" : displayName)).append("\",");
        sb.append("\"otp\":\"").append(escapeJson(otp)).append("\"");
        if (secret != null && !secret.isBlank()) {
            sb.append(",\"secret\":\"").append(escapeJson(secret)).append("\"");
        }
        sb.append("}");
        return sb.toString();
    }

    private static String escapeJson(String value) {
        return value
                .replace("\\", "\\\\")
                .replace("\"", "\\\"")
                .replace("\n", "\\n")
                .replace("\r", "\\r")
                .replace("\t", "\\t");
    }
}
