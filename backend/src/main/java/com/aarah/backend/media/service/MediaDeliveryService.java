package com.aarah.backend.media.service;

import com.aarah.backend.debug.DebugSessionLog;
import com.aarah.backend.exception.ResourceNotFoundException;
import com.aarah.backend.media.config.MediaProperties;
import com.aarah.backend.product.entity.ProductImage;
import com.aarah.backend.product.repository.ProductImageRepository;
import com.aarah.backend.upload.config.StorageProperties;
import com.aarah.backend.upload.model.StorageObjectMetadata;
import com.aarah.backend.upload.model.StorageObjectStream;
import com.aarah.backend.upload.service.StorageService;
import com.aarah.backend.upload.util.MediaReferenceResolver;
import com.aarah.backend.upload.util.MediaReferenceResolver.ReferenceType;
import com.aarah.backend.upload.util.MediaReferenceResolver.ResolvedReference;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Locale;
import java.util.Optional;

/**
 * Streams product images from private storage with legacy URL/key compatibility.
 */
@Service
public class MediaDeliveryService {

    private static final Logger log = LoggerFactory.getLogger(MediaDeliveryService.class);

    private final ProductImageRepository productImageRepository;
    private final StorageService storageService;
    private final StorageProperties storageProperties;
    private final MediaProperties mediaProperties;
    private final Path uploadRoot;
    private final String publicBaseUrl;

    public MediaDeliveryService(ProductImageRepository productImageRepository,
                                StorageService storageService,
                                StorageProperties storageProperties,
                                MediaProperties mediaProperties,
                                @Value("${app.uploads.directory:uploads}") String uploadsDirectory,
                                @Value("${app.public-base-url:http://localhost:8080}") String publicBaseUrl) {
        this.productImageRepository = productImageRepository;
        this.storageService = storageService;
        this.storageProperties = storageProperties;
        this.mediaProperties = mediaProperties;
        this.uploadRoot = Paths.get(uploadsDirectory).toAbsolutePath().normalize();
        this.publicBaseUrl = publicBaseUrl;
    }

    public ResponseEntity<?> deliverProductImage(Long imageId, String ifNoneMatch) {
        ProductImage image = productImageRepository.findById(imageId)
                .orElseThrow(() -> new ResourceNotFoundException("Product image not found"));

        ResolvedReference reference = MediaReferenceResolver.resolve(
                image.getImageUrl(),
                storageProperties,
                publicBaseUrl);

        log.info("[MEDIA] imageId={} sourceType={} resolvedKey={} provider={} rawReference={}",
                imageId,
                reference.type(),
                reference.storageKey(),
                storageService.providerName(),
                maskReference(reference.value()));

        // #region agent log
        DebugSessionLog.log("B", "MediaDeliveryService:deliverProductImage", "resolved product image reference",
                DebugSessionLog.data("imageId", imageId, "sourceType", reference.type().name(),
                        "storageKey", reference.storageKey(), "provider", storageService.providerName()));
        // #endregion

        return deliverResolvedReference(reference, ifNoneMatch, "product:" + imageId);
    }

    public ResponseEntity<?> deliverStorageReference(String storageReference, String ifNoneMatch) {
        ResolvedReference reference = MediaReferenceResolver.resolve(
                storageReference,
                storageProperties,
                publicBaseUrl);

        log.info("[MEDIA] preview sourceType={} resolvedKey={} provider={} rawReference={}",
                reference.type(),
                reference.storageKey(),
                storageService.providerName(),
                maskReference(reference.value()));

        return deliverResolvedReference(reference, ifNoneMatch, "preview");
    }

    private ResponseEntity<?> deliverResolvedReference(ResolvedReference reference,
                                                       String ifNoneMatch,
                                                       String logContext) {
        if (reference.type() == ReferenceType.EXTERNAL_URL) {
            return ResponseEntity.status(HttpStatus.FOUND)
                    .location(URI.create(reference.value()))
                    .build();
        }

        String storageKey = reference.storageKey();
        if (storageKey == null || storageKey.isBlank()) {
            throw new ResourceNotFoundException("Media not found");
        }

        if (!objectExists(reference)) {
            log.warn("[MEDIA] {} missing object key={} provider={}",
                    logContext, storageKey, storageService.providerName());
            throw new ResourceNotFoundException("Media not found");
        }

        StorageObjectMetadata metadata = openMetadata(reference);
        String etag = normalizeEtag(metadata.eTag());
        if (etag != null && etag.equals(normalizeEtag(ifNoneMatch))) {
            return ResponseEntity.status(HttpStatus.NOT_MODIFIED)
                    .eTag(etag)
                    .header(HttpHeaders.CACHE_CONTROL, resolveCacheControl(reference))
                    .build();
        }

        Resource bodyResource;
        if (reference.type() == ReferenceType.LEGACY_LOCAL) {
            bodyResource = new FileSystemResource(resolveLocalPath(reference.storageKey()));
        } else {
            StorageObjectStream objectStream = openStream(reference);
            bodyResource = new ManagedStorageResource(objectStream, metadata.contentLength());
        }

        MediaType mediaType = resolveMediaType(metadata.contentType());
        log.info("[MEDIA] context={} contentType={} cacheControl={} etag={}",
                logContext, mediaType, resolveCacheControl(reference), etag);

        ResponseEntity.BodyBuilder builder = ResponseEntity.ok()
                .contentType(mediaType)
                .header(HttpHeaders.CACHE_CONTROL, resolveCacheControl(reference));
        if (metadata.contentLength() >= 0) {
            builder.contentLength(metadata.contentLength());
        }
        if (etag != null) {
            builder.eTag(etag);
        }
        // #region agent log
        DebugSessionLog.log("B", "MediaDeliveryService:deliverResolvedReference", "returning resource response",
                DebugSessionLog.data("logContext", logContext, "runId", "post-fix", "contentType", mediaType.toString(),
                        "resourceType", bodyResource.getClass().getSimpleName(),
                        "storageKey", storageKey, "contentLength", metadata.contentLength()));
        // #endregion
        return builder.body(bodyResource);
    }

    private boolean objectExists(ResolvedReference reference) {
        if (reference.type() == ReferenceType.LEGACY_LOCAL) {
            return Files.exists(resolveLocalPath(reference.storageKey()));
        }
        return storageService.exists(reference.storageKey());
    }

    private StorageObjectMetadata openMetadata(ResolvedReference reference) {
        if (reference.type() == ReferenceType.LEGACY_LOCAL) {
            return localMetadata(reference.storageKey());
        }
        return storageService.getMetadata(reference.storageKey());
    }

    private StorageObjectStream openStream(ResolvedReference reference) {
        if (reference.type() == ReferenceType.LEGACY_LOCAL) {
            return openLocalStream(reference.storageKey());
        }
        return storageService.openStream(reference.storageKey());
    }

    private StorageObjectStream openLocalStream(String storageKey) {
        Path target = resolveLocalPath(storageKey);
        if (!Files.exists(target)) {
            throw new ResourceNotFoundException("Product image not found");
        }
        try {
            InputStream inputStream = Files.newInputStream(target);
            StorageObjectMetadata metadata = localMetadata(storageKey);
            return new StorageObjectStream(inputStream, metadata, inputStream);
        } catch (IOException e) {
            throw new ResourceNotFoundException("Product image not found");
        }
    }

    private StorageObjectMetadata localMetadata(String storageKey) {
        Path target = resolveLocalPath(storageKey);
        try {
            String contentType = Optional.ofNullable(Files.probeContentType(target))
                    .orElse(guessContentType(target));
            long size = Files.size(target);
            String etag = "\"" + Files.getLastModifiedTime(target).toInstant().toEpochMilli() + "-"
                    + size + "\"";
            return new StorageObjectMetadata(storageKey, contentType, size, etag);
        } catch (IOException e) {
            throw new ResourceNotFoundException("Product image not found");
        }
    }

    private Path resolveLocalPath(String storageKey) {
        String relative = storageKey.startsWith("/uploads/")
                ? storageKey.substring("/uploads/".length())
                : storageKey;
        Path target = uploadRoot.resolve(relative).normalize();
        if (!target.startsWith(uploadRoot)) {
            throw new ResourceNotFoundException("Product image not found");
        }
        return target;
    }

    private String resolveCacheControl(ResolvedReference reference) {
        if (reference.type() == ReferenceType.STORAGE_KEY) {
            return mediaProperties.getImmutableCacheControl();
        }
        return mediaProperties.getCacheControl();
    }

    private static MediaType resolveMediaType(String contentType) {
        if (contentType == null || contentType.isBlank()) {
            return MediaType.APPLICATION_OCTET_STREAM;
        }
        try {
            return MediaType.parseMediaType(contentType);
        } catch (Exception ignored) {
            return MediaType.APPLICATION_OCTET_STREAM;
        }
    }

    private static String normalizeEtag(String etag) {
        if (etag == null || etag.isBlank()) {
            return null;
        }
        String trimmed = etag.trim();
        if (!trimmed.startsWith("\"")) {
            trimmed = "\"" + trimmed + "\"";
        }
        return trimmed;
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

    private static String maskReference(String reference) {
        if (reference == null) {
            return null;
        }
        if (reference.length() <= 120) {
            return reference;
        }
        return reference.substring(0, 80) + "..." + reference.substring(reference.length() - 20);
    }
}
