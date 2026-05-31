package com.aarah.backend.upload.service;

import com.aarah.backend.exception.BadRequestException;
import com.aarah.backend.upload.config.StorageProperties;
import com.aarah.backend.upload.model.StorageObjectMetadata;
import com.aarah.backend.upload.model.StorageObjectStream;
import com.aarah.backend.upload.model.StoredObject;
import com.aarah.backend.upload.util.ManagedMediaUrlHelper;
import com.aarah.backend.upload.util.MediaReferenceResolver;
import com.aarah.backend.upload.validation.MediaUploadValidator;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;

/**
 * Local disk storage for development. Files are served via media proxy or {@code GET /uploads/**}.
 */
public class LocalStorageService implements StorageService {

    private static final Logger log = LoggerFactory.getLogger(LocalStorageService.class);

    private final MediaUploadValidator validator;
    private final StorageProperties storageProperties;
    private final Path uploadRoot;
    private final String publicBaseUrl;

    public LocalStorageService(MediaUploadValidator validator,
                               StorageProperties storageProperties,
                               @Value("${app.uploads.directory:uploads}") String uploadsDirectory,
                               @Value("${app.public-base-url:http://localhost:8080}") String publicBaseUrl) {
        this.validator = validator;
        this.storageProperties = storageProperties;
        this.uploadRoot = Paths.get(uploadsDirectory).toAbsolutePath().normalize();
        this.publicBaseUrl = ManagedMediaUrlHelper.normalizeBaseUrl(publicBaseUrl);
    }

    @Override
    public StoredObject store(MultipartFile file, String context) {
        MediaUploadValidator.ValidatedMedia media = validator.validate(file);

        String filename = UUID.randomUUID() + "." + media.extension();
        Path target = uploadRoot.resolve(filename).normalize();
        if (!target.startsWith(uploadRoot)) {
            throw new BadRequestException("Invalid file path");
        }

        try {
            Files.createDirectories(uploadRoot);
            file.transferTo(target);
        } catch (IOException e) {
            throw new BadRequestException("Failed to save file: " + e.getMessage());
        }

        String storageKey = "/uploads/" + filename;
        StoredObject stored = new StoredObject(storageKey, storageKey, media.contentType(), file.getSize());
        log.info("[STORAGE UPLOAD] provider=local implementation=LocalStorageService key={}",
                storageKey);
        return stored;
    }

    @Override
    public StorageObjectStream openStream(String storageKey) {
        Path target = resolvePath(storageKey);
        if (!Files.exists(target)) {
            throw new BadRequestException("Object not found: " + storageKey);
        }
        try {
            InputStream inputStream = Files.newInputStream(target);
            StorageObjectMetadata metadata = buildLocalMetadata(storageKey, target);
            return new StorageObjectStream(inputStream, metadata, inputStream);
        } catch (IOException e) {
            throw new BadRequestException("Failed to read object: " + storageKey);
        }
    }

    @Override
    public StorageObjectMetadata getMetadata(String storageKey) {
        Path target = resolvePath(storageKey);
        if (!Files.exists(target)) {
            throw new BadRequestException("Object not found: " + storageKey);
        }
        return buildLocalMetadata(storageKey, target);
    }

    @Override
    public boolean exists(String storageKey) {
        try {
            return Files.exists(resolvePath(storageKey));
        } catch (BadRequestException e) {
            return false;
        }
    }

    @Override
    public void deleteIfManaged(String urlOrKey) {
        String key = MediaReferenceResolver.resolveStorageKeyForDelete(
                urlOrKey, storageProperties, publicBaseUrl);
        if (key == null && isManagedUrl(urlOrKey)) {
            key = urlOrKey.trim();
        }
        if (key == null) {
            return;
        }
        String filename = ManagedMediaUrlHelper.extractLocalFilename(key, publicBaseUrl);
        if (filename == null && key.startsWith("/uploads/")) {
            filename = key.substring("/uploads/".length());
        }
        if (filename == null) {
            return;
        }
        Path target = uploadRoot.resolve(filename).normalize();
        if (!target.startsWith(uploadRoot)) {
            log.warn("Skipped local delete for unsafe path: {}", urlOrKey);
            return;
        }
        try {
            Files.deleteIfExists(target);
        } catch (IOException e) {
            log.warn("Failed to delete local upload {}: {}", urlOrKey, e.getMessage());
        }
    }

    @Override
    public boolean isManagedUrl(String urlOrKey) {
        return ManagedMediaUrlHelper.isManagedLocalUrl(urlOrKey, publicBaseUrl);
    }

    @Override
    public String providerName() {
        return "local";
    }

    private Path resolvePath(String storageKey) {
        if (storageKey == null || storageKey.isBlank()) {
            throw new BadRequestException("Invalid storage key");
        }
        String trimmed = storageKey.trim();
        String relative = trimmed.startsWith("/uploads/")
                ? trimmed.substring("/uploads/".length())
                : trimmed;
        Path target = uploadRoot.resolve(relative).normalize();
        if (!target.startsWith(uploadRoot)) {
            throw new BadRequestException("Invalid storage key");
        }
        return target;
    }

    private StorageObjectMetadata buildLocalMetadata(String storageKey, Path target) {
        try {
            String contentType = Optional.ofNullable(Files.probeContentType(target))
                    .orElse(guessContentType(target));
            long size = Files.size(target);
            String etag = "\"" + Files.getLastModifiedTime(target).toInstant().toEpochMilli() + "-"
                    + size + "\"";
            return new StorageObjectMetadata(storageKey, contentType, size, etag);
        } catch (IOException e) {
            throw new BadRequestException("Failed to read metadata: " + storageKey);
        }
    }

    private static String guessContentType(Path path) {
        String name = path.getFileName().toString().toLowerCase(Locale.ROOT);
        if (name.endsWith(".webp")) {
            return "image/webp";
        }
        if (name.endsWith(".png")) {
            return "image/png";
        }
        if (name.endsWith(".jpg") || name.endsWith(".jpeg")) {
            return "image/jpeg";
        }
        if (name.endsWith(".gif")) {
            return "image/gif";
        }
        return "application/octet-stream";
    }
}
