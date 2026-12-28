package com.portfolio.photo.service;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;

class ImageSignatureTest {

    @Test
    void recognizesJpeg() {
        assertThat(ImageSignature.matches("image/jpeg", new byte[] {(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, (byte) 0xE0}))
                .isTrue();
    }

    @Test
    void recognizesPng() {
        assertThat(ImageSignature.matches("image/png", new byte[] {(byte) 0x89, 'P', 'N', 'G', 0x0D})).isTrue();
    }

    @Test
    void recognizesGif() {
        assertThat(ImageSignature.matches("image/gif", "GIF89a......".getBytes(StandardCharsets.US_ASCII))).isTrue();
    }

    @Test
    void recognizesWebp() {
        assertThat(ImageSignature.matches("image/webp", "RIFF\0\0\0\0WEBP".getBytes(StandardCharsets.ISO_8859_1)))
                .isTrue();
    }

    @Test
    void rejectsMismatchesAndShortOrNullHeaders() {
        assertThat(ImageSignature.matches("image/png", "GIF89a".getBytes(StandardCharsets.US_ASCII))).isFalse();
        assertThat(ImageSignature.matches("image/jpeg", new byte[] {(byte) 0xFF})).isFalse();
        assertThat(ImageSignature.matches("image/png", null)).isFalse();
        assertThat(ImageSignature.matches("text/plain", new byte[] {1, 2, 3, 4})).isFalse();
    }
}
