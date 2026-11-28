package com.dailycodework.dreamshops.service.image;

import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ImageServiceTest {

    private static byte[] padded(byte[] start) {
        byte[] data = new byte[32];
        System.arraycopy(start, 0, data, 0, start.length);
        return data;
    }

    @Test
    void detectsRealImageTypesFromContent() {
        assertEquals(Optional.of("image/jpeg"),
                ImageTypeDetector.detect(padded(new byte[]{(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, (byte) 0xE0})));
        assertEquals(Optional.of("image/png"),
                ImageTypeDetector.detect(padded(new byte[]{(byte) 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A})));
        assertEquals(Optional.of("image/gif"),
                ImageTypeDetector.detect(padded("GIF89a".getBytes(StandardCharsets.ISO_8859_1))));
        assertEquals(Optional.of("image/webp"),
                ImageTypeDetector.detect(padded("RIFF\0\0\0\0WEBP".getBytes(StandardCharsets.ISO_8859_1))));
    }

    @Test
    void rejectsNonImagesEvenIfTheyClaimToBeImages() {
        byte[] html = "<html><script>alert(1)</script></html>".getBytes(StandardCharsets.UTF_8);

        assertTrue(ImageTypeDetector.detect(html).isEmpty());
        assertTrue(ImageTypeDetector.detect(new byte[3]).isEmpty());
        assertTrue(ImageTypeDetector.detect(null).isEmpty());
    }

    @Test
    void sanitizesFileNames() {
        assertEquals("passwd", ImageService.sanitizeFileName("../../etc/passwd"));
        assertEquals("a.png", ImageService.sanitizeFileName("C:\\temp\\a.png"));
        assertEquals("my_photo__1_.png", ImageService.sanitizeFileName("my photo (1).png"));
        assertEquals("image", ImageService.sanitizeFileName(null));
        assertEquals("image", ImageService.sanitizeFileName("   "));
    }
}
