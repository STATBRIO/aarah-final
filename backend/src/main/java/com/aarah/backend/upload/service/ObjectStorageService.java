package com.aarah.backend.upload.service;

import com.aarah.backend.exception.BadRequestException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.UUID;
import java.util.regex.Pattern;

/**
 * Stores uploaded files on local disk under {@code app.uploads.directory}; public URL path is {@code /uploads/...}.
 */
@Service
public class ObjectStorageService {

    private static final Pattern SAFE_EXT = Pattern.compile("\\.[a-zA-Z0-9]{1,10}$");

    private final Path uploadRoot;

    public ObjectStorageService(@Value("${app.uploads.directory:uploads}") String uploadsDirectory) {
        this.uploadRoot = Paths.get(uploadsDirectory).toAbsolutePath().normalize();
    }

    /**
     * Persists bytes and returns the web path {@code /uploads/{uuid}{ext}}.
     *
     * @param file multipart file (must be non-null and non-empty; validated at controller)
     * @return relative URL path for static serving
     */
    public String storeAndPublicUrl(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new BadRequestException("File is required");
        }
        try {
            Files.createDirectories(uploadRoot);
        } catch (IOException e) {
            throw new BadRequestException("Could not create upload directory: " + e.getMessage());
        }

        String ext = extensionOf(file.getOriginalFilename());
        String filename = UUID.randomUUID() + ext;
        Path target = uploadRoot.resolve(filename).normalize();
        if (!target.startsWith(uploadRoot)) {
            throw new BadRequestException("Invalid file path");
        }
        try {
            file.transferTo(target);
        } catch (IOException e) {
            throw new BadRequestException("Failed to save file: " + e.getMessage());
        }
        return "/uploads/" + filename;
    }

    private static String extensionOf(String originalFilename) {
        if (originalFilename == null || !originalFilename.contains(".")) {
            return "";
        }
        String ext = originalFilename.substring(originalFilename.lastIndexOf('.'));
        if (!SAFE_EXT.matcher(ext).matches()) {
            return "";
        }
        return ext.toLowerCase();
    }
}
