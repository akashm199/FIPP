package com.facebook.poster;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;

/** Validated in-memory image payload. JPG/JPEG and PNG are supported. */
public record FileData(String fileName, String contentType, byte[] bytes) {
    private static final long MAX_IMAGE_BYTES = 10L * 1024 * 1024;

    public static FileData fromPath(String rawPath) throws IOException {
        if (rawPath == null || rawPath.isBlank()) {
            throw new IllegalArgumentException("An image file is required.");
        }
        Path path = Path.of(rawPath.trim()).toAbsolutePath().normalize();
        if (!Files.exists(path) || !Files.isRegularFile(path)) {
            throw new IllegalArgumentException("Image file not found: " + path);
        }
        if (!Files.isReadable(path)) {
            throw new IllegalArgumentException("The selected image file cannot be read.");
        }
        long size = Files.size(path);
        if (size == 0) {
            throw new IllegalArgumentException("The selected image file is empty.");
        }
        if (size > MAX_IMAGE_BYTES) {
            throw new IllegalArgumentException("The image exceeds the 10 MB application limit.");
        }

        String filename = path.getFileName().toString();
        String extension = filename.contains(".") ? filename.substring(filename.lastIndexOf('.') + 1).toLowerCase(Locale.ROOT) : "";
        byte[] bytes = Files.readAllBytes(path);
        String contentType;
        if ((extension.equals("jpg") || extension.equals("jpeg")) && isJpeg(bytes)) {
            contentType = "image/jpeg";
        } else if (extension.equals("png") && isPng(bytes)) {
            contentType = "image/png";
        } else if (!extension.equals("jpg") && !extension.equals("jpeg") && !extension.equals("png")) {
            throw new IllegalArgumentException("Unsupported image format. Select a JPG, JPEG, or PNG file.");
        } else {
            throw new IllegalArgumentException("The file contents do not match its JPG/JPEG/PNG extension, or the image is invalid.");
        }
        return new FileData(filename, contentType, bytes);
    }

    private static boolean isJpeg(byte[] bytes) {
        return bytes.length >= 3 && (bytes[0] & 0xFF) == 0xFF && (bytes[1] & 0xFF) == 0xD8 && (bytes[2] & 0xFF) == 0xFF;
    }

    private static boolean isPng(byte[] bytes) {
        byte[] signature = {(byte) 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A};
        if (bytes.length < signature.length) return false;
        for (int i = 0; i < signature.length; i++) {
            if (bytes[i] != signature[i]) return false;
        }
        return true;
    }
}
