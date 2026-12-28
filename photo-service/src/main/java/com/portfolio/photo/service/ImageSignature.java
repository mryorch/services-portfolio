package com.portfolio.photo.service;

import java.nio.charset.StandardCharsets;
import java.util.Arrays;

/** Comprueba los "magic bytes" para no fiarse solo del Content-Type que declara el cliente. */
final class ImageSignature {

    static final int HEADER_LENGTH = 12;

    private ImageSignature() { }

    static boolean matches(String contentType, byte[] header) {
        if (header == null || contentType == null) {
            return false;
        }
        return switch (contentType) {
            case "image/jpeg" -> startsWith(header, (byte) 0xFF, (byte) 0xD8, (byte) 0xFF);
            case "image/png" -> startsWith(header, (byte) 0x89, (byte) 'P', (byte) 'N', (byte) 'G');
            case "image/gif" -> startsWith(header, (byte) 'G', (byte) 'I', (byte) 'F', (byte) '8');
            case "image/webp" -> header.length >= 12
                    && "RIFF".equals(new String(Arrays.copyOfRange(header, 0, 4), StandardCharsets.US_ASCII))
                    && "WEBP".equals(new String(Arrays.copyOfRange(header, 8, 12), StandardCharsets.US_ASCII));
            default -> false;
        };
    }

    private static boolean startsWith(byte[] header, byte... prefix) {
        if (header.length < prefix.length) {
            return false;
        }
        for (int i = 0; i < prefix.length; i++) {
            if (header[i] != prefix[i]) {
                return false;
            }
        }
        return true;
    }
}
