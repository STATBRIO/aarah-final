package com.aarah.backend.upload.validation;

import com.aarah.backend.exception.BadRequestException;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Validates admin media uploads (images and videos) before storage.
 */
@Component
public class MediaUploadValidator {

    private static final long MAX_IMAGE_BYTES = 10L * 1024 * 1024;
    private static final long MAX_VIDEO_BYTES = 15L * 1024 * 1024;

    private static final Set<String> ALLOWED_EXTENSIONS = Set.of(
            "jpg", "jpeg", "png", "webp", "gif", "mp4", "webm"
    );

    private static final Map<String, String> EXTENSION_TO_CONTENT_TYPE = Map.ofEntries(
            Map.entry("jpg", "image/jpeg"),
            Map.entry("jpeg", "image/jpeg"),
            Map.entry("png", "image/png"),
            Map.entry("webp", "image/webp"),
            Map.entry("gif", "image/gif"),
            Map.entry("mp4", "video/mp4"),
            Map.entry("webm", "video/webm")
    );

    /**
     * Validates upload and returns normalized metadata for storage.
     */
    public ValidatedMedia validate(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new BadRequestException("File is required");
        }

        String originalFilename = sanitizeFilename(file.getOriginalFilename());
        String extension = extensionOf(originalFilename);
        if (extension == null || !ALLOWED_EXTENSIONS.contains(extension)) {
            throw new BadRequestException("Unsupported file type. Allowed: jpg, jpeg, png, webp, gif, mp4, webm");
        }

        boolean video = extension.equals("mp4") || extension.equals("webm");
        long maxBytes = video ? MAX_VIDEO_BYTES : MAX_IMAGE_BYTES;
        if (file.getSize() > maxBytes) {
            throw new BadRequestException(video
                    ? "Video must be under 15MB"
                    : "Image must be under 10MB");
        }

        String declaredContentType = normalizeContentType(file.getContentType());
        String expectedContentType = EXTENSION_TO_CONTENT_TYPE.get(extension);
        if (declaredContentType != null
                && !declaredContentType.equals(expectedContentType)
                && !(extension.equals("jpg") && "image/jpg".equals(declaredContentType))) {
            throw new BadRequestException("File content type does not match extension");
        }

        try (InputStream in = file.getInputStream()) {
            if (!matchesMagicBytes(in, extension)) {
                throw new BadRequestException("File content does not match declared type");
            }
        } catch (IOException e) {
            throw new BadRequestException("Could not read uploaded file");
        }

        return new ValidatedMedia(expectedContentType, extension, video);
    }

    private static String sanitizeFilename(String originalFilename) {
        if (originalFilename == null || originalFilename.isBlank()) {
            return "upload.bin";
        }
        String name = originalFilename.replace('\\', '/');
        int slash = name.lastIndexOf('/');
        if (slash >= 0) {
            name = name.substring(slash + 1);
        }
        if (name.contains("..")) {
            throw new BadRequestException("Invalid file name");
        }
        return name.trim();
    }

    private static String extensionOf(String filename) {
        int dot = filename.lastIndexOf('.');
        if (dot < 0 || dot == filename.length() - 1) {
            return null;
        }
        return filename.substring(dot + 1).toLowerCase(Locale.ROOT);
    }

    private static String normalizeContentType(String contentType) {
        if (contentType == null || contentType.isBlank()) {
            return null;
        }
        return contentType.split(";")[0].trim().toLowerCase(Locale.ROOT);
    }

    private static boolean matchesMagicBytes(InputStream in, String extension) throws IOException {
        byte[] header = in.readNBytes(12);
        return switch (extension) {
            case "jpg", "jpeg" -> header.length >= 3
                    && (header[0] & 0xFF) == 0xFF
                    && (header[1] & 0xFF) == 0xD8
                    && (header[2] & 0xFF) == 0xFF;
            case "png" -> header.length >= 8
                    && header[0] == (byte) 0x89
                    && header[1] == 0x50
                    && header[2] == 0x4E
                    && header[3] == 0x47;
            case "gif" -> header.length >= 6
                    && header[0] == 'G'
                    && header[1] == 'I'
                    && header[2] == 'F';
            case "webp" -> header.length >= 12
                    && header[0] == 'R'
                    && header[1] == 'I'
                    && header[2] == 'F'
                    && header[3] == 'F'
                    && header[8] == 'W'
                    && header[9] == 'E'
                    && header[10] == 'B'
                    && header[11] == 'P';
            case "mp4" -> header.length >= 8
                    && header[4] == 'f'
                    && header[5] == 't'
                    && header[6] == 'y'
                    && header[7] == 'p';
            case "webm" -> header.length >= 4
                    && header[0] == 0x1A
                    && header[1] == 0x45
                    && header[2] == (byte) 0xDF
                    && header[3] == (byte) 0xA3;
            default -> false;
        };
    }

    public record ValidatedMedia(String contentType, String extension, boolean video) {
    }
}
