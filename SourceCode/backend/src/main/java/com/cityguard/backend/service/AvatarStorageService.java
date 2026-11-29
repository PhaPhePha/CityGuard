package com.cityguard.backend.service;

import com.cityguard.backend.enums.ErrorCode;
import com.cityguard.backend.exception.AppException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.stream.ImageInputStream;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import java.util.UUID;

@Service
public class AvatarStorageService {

    private static final long MAX_BYTES = 5L * 1024 * 1024;
    private static final long MAX_PIXELS = 16_000_000L;
    private static final int MAX_SIDE = 1024;

    @Value("${UPLOAD_DIR:uploads}")
    private String uploadDirectory;

    @Value("${CITYGUARD_PUBLIC_BASE_URL:}")
    private String publicBaseUrl;

    public String store(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new AppException(
                    ErrorCode.INVALID_INPUT,
                    "Vui lòng chọn ảnh đại diện"
            );
        }

        if (file.getSize() >= MAX_BYTES) {
            throw new AppException(
                    ErrorCode.INVALID_INPUT,
                    "Ảnh phải nhỏ hơn 5MB"
            );
        }

        String baseUrl = resolvePublicBaseUrl();

        Path target = null;

        try (ImageInputStream input = ImageIO.createImageInputStream(
                file.getInputStream())) {

            if (input == null) {
                throw invalidImage();
            }

            var readers = ImageIO.getImageReaders(input);

            if (!readers.hasNext()) {
                throw invalidImage();
            }

            ImageReader reader = readers.next();
            BufferedImage original;

            try {
                reader.setInput(input);

                String format = reader.getFormatName()
                        .toLowerCase(Locale.ROOT);

                if (!format.equals("jpeg")
                        && !format.equals("jpg")
                        && !format.equals("png")) {
                    throw invalidImage();
                }

                int width = reader.getWidth(0);
                int height = reader.getHeight(0);

                if (width <= 0 || height <= 0
                        || (long) width * height > MAX_PIXELS) {
                    throw new AppException(
                            ErrorCode.INVALID_INPUT,
                            "Kích thước ảnh không hợp lệ hoặc quá lớn"
                    );
                }

                original = reader.read(0);
            } finally {
                reader.dispose();
            }

            double scale = Math.min(
                    1.0,
                    (double) MAX_SIDE /
                            Math.max(
                                    original.getWidth(),
                                    original.getHeight()
                            )
            );

            int width = Math.max(
                    1, (int) (original.getWidth() * scale)
            );

            int height = Math.max(
                    1, (int) (original.getHeight() * scale)
            );

            BufferedImage resized = new BufferedImage(
                    width,
                    height,
                    BufferedImage.TYPE_INT_ARGB
            );

            Graphics2D graphics = resized.createGraphics();
            try {
                graphics.drawImage(
                        original, 0, 0, width, height, null
                );
            } finally {
                graphics.dispose();
                original.flush();
            }

            String filename = "avatar-" + UUID.randomUUID() + ".png";

            Path directory = Path.of(uploadDirectory)
                    .toAbsolutePath()
                    .normalize();

            Files.createDirectories(directory);
            target = directory.resolve(filename);

            try {
                if (!ImageIO.write(resized, "png", target.toFile())) {
                    throw new IOException("Cannot encode image");
                }
            } finally {
                resized.flush();
            }

            return baseUrl.replaceAll("/+$", "")
                    + "/uploads/" + filename;

        } catch (IOException e) {
            if (target != null) {
                try {
                    Files.deleteIfExists(target);
                } catch (IOException ignored) {
                }
            }

            throw new AppException(
                    ErrorCode.INVALID_INPUT,
                    "Không thể xử lý hoặc lưu ảnh đại diện"
            );
        }
    }

    private String resolvePublicBaseUrl() {
        if (publicBaseUrl != null && !publicBaseUrl.isBlank()) {
            return publicBaseUrl.trim();
        }
        try {
            String contextUrl = ServletUriComponentsBuilder.fromCurrentContextPath()
                    .build()
                    .toUriString();
            if (contextUrl != null && !contextUrl.isBlank()) {
                return contextUrl;
            }
        } catch (IllegalStateException ignored) {
        }
        throw new AppException(
                ErrorCode.INTERNAL_SERVER_ERROR,
                "Máy chủ chưa cấu hình URL lưu ảnh"
        );
    }

    private AppException invalidImage() {
        return new AppException(
                ErrorCode.INVALID_INPUT,
                "Chỉ hỗ trợ ảnh JPG và PNG hợp lệ"
        );
    }
}