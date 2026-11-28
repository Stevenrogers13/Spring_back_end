package com.dailycodework.dreamshops.service.image;

import java.nio.charset.StandardCharsets;
import java.util.Optional;

/**
 * Identifies the real image type from the file's leading bytes ("magic numbers").
 * The client-supplied Content-Type and file name are never trusted, so an HTML or script
 * file cannot be uploaded as an "image".
 */
public final class ImageTypeDetector {
    private ImageTypeDetector() {
    }

    public static Optional<String> detect(byte[] data) {
        if (data == null || data.length < 12) {
            return Optional.empty();
        }
        if ((data[0] & 0xFF) == 0xFF && (data[1] & 0xFF) == 0xD8 && (data[2] & 0xFF) == 0xFF) {
            return Optional.of("image/jpeg");
        }
        if ((data[0] & 0xFF) == 0x89 && data[1] == 'P' && data[2] == 'N' && data[3] == 'G') {
            return Optional.of("image/png");
        }
        String header = new String(data, 0, 12, StandardCharsets.ISO_8859_1);
        if (header.startsWith("GIF87a") || header.startsWith("GIF89a")) {
            return Optional.of("image/gif");
        }
        if (header.startsWith("RIFF") && header.endsWith("WEBP")) {
            return Optional.of("image/webp");
        }
        return Optional.empty();
    }
}
