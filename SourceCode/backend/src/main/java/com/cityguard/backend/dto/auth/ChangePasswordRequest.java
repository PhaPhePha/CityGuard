package com.cityguard.backend.dto.auth;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * DTO yêu cầu đổi mật khẩu.
 * - Nếu user có passwordHash: bắt buộc khớp oldPassword.
 * - Nếu user social (passwordHash == null): bỏ qua oldPassword, đặt mật khẩu mới ngay.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ChangePasswordRequest {
    private String oldPassword;

    @NotBlank(message = "Mật khẩu mới không được để trống")
    @Size(min = 6, max = 100, message = "Mật khẩu mới phải có độ dài từ 6 đến 100 ký tự")
    private String newPassword;
}

