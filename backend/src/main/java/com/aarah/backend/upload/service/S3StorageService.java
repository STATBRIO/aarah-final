package com.aarah.backend.upload.service;

import com.aarah.backend.exception.BadRequestException;
import com.aarah.backend.upload.config.StorageProperties;
import com.aarah.backend.upload.model.StorageObjectMetadata;
import com.aarah.backend.upload.model.StorageObjectStream;
import com.aarah.backend.upload.model.StoredObject;
import com.aarah.backend.upload.util.ManagedMediaUrlHelper;
import com.aarah.backend.upload.util.MediaReferenceResolver;
import com.aarah.backend.upload.util.StorageKeyGenerator;
import com.aarah.backend.upload.validation.MediaUploadValidator;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.web.multipart.MultipartFile;
import software.amazon.awssdk.auth.credentials.AwsBasicCredentials;
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;
import software.amazon.awssdk.core.ResponseInputStream;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.S3Configuration;
import software.amazon.awssdk.services.s3.model.DeleteObjectRequest;
import software.amazon.awssdk.services.s3.model.GetObjectRequest;
import software.amazon.awssdk.services.s3.model.GetObjectResponse;
import software.amazon.awssdk.services.s3.model.HeadObjectRequest;
import software.amazon.awssdk.services.s3.model.NoSuchKeyException;
import software.amazon.awssdk.services.s3.model.ObjectCannedACL;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;
import software.amazon.awssdk.services.s3.model.S3Exception;

import java.io.IOException;
import java.io.InputStream;
import java.net.URI;

/**
 * S3-compatible object storage for production media uploads and private reads.
 */
public class S3StorageService implements StorageService {

    private static final Logger log = LoggerFactory.getLogger(S3StorageService.class);
    private static final String CACHE_CONTROL = "public, max-age=31536000, immutable";

    private final MediaUploadValidator validator;
    private final StorageProperties properties;
    private final S3Client s3Client;
    private final String bucket;
    private final String keyPrefix;
    private final String publicBaseUrl;
    private final boolean publicReadAcl;

    public S3StorageService(MediaUploadValidator validator, StorageProperties properties) {
        this.validator = validator;
        this.properties = properties;
        StorageProperties.S3 s3 = properties.getS3();
        validateConfiguration(s3, properties.getAssetsPublicBaseUrl());

        this.bucket = s3.getBucket().trim();
        this.keyPrefix = ManagedMediaUrlHelper.normalizeKeyPrefix(s3.getKeyPrefix());
        this.publicBaseUrl = ManagedMediaUrlHelper.normalizeBaseUrl(properties.getAssetsPublicBaseUrl());
        this.publicReadAcl = s3.isPublicReadAcl();

        this.s3Client = S3Client.builder()
                .endpointOverride(URI.create(s3.getEndpoint().trim()))
                .region(Region.of(s3.getRegion().trim()))
                .credentialsProvider(StaticCredentialsProvider.create(
                        AwsBasicCredentials.create(s3.getAccessKeyId().trim(), s3.getSecretAccessKey().trim())))
                .serviceConfiguration(S3Configuration.builder()
                        .pathStyleAccessEnabled(s3.isPathStyleAccess())
                        .build())
                .build();
    }

    @Override
    public StoredObject store(MultipartFile file, String context) {
        MediaUploadValidator.ValidatedMedia media = validator.validate(file);
        String storageKey = StorageKeyGenerator.buildKey(keyPrefix, context, media.extension());
        String aclLabel = publicReadAcl ? "public-read" : "private (bucket-default)";

        try (InputStream inputStream = file.getInputStream()) {
            PutObjectRequest putRequest = buildPutObjectRequest(storageKey, media, file.getSize());
            s3Client.putObject(putRequest, RequestBody.fromInputStream(inputStream, file.getSize()));
        } catch (IOException e) {
            throw new BadRequestException("Failed to read uploaded file");
        } catch (S3Exception e) {
            log.error("S3 upload failed for key {} acl={}: {}", storageKey, aclLabel,
                    e.awsErrorDetails() != null ? e.awsErrorDetails().errorMessage() : e.getMessage());
            if (publicReadAcl && isAclUnsupported(e)) {
                throw new BadRequestException(
                        "Upload succeeded to storage but public-read ACL was rejected. "
                                + "Set S3_PUBLIC_READ_ACL=false for private bucket mode.");
            }
            throw new BadRequestException("Failed to upload file to object storage");
        }

        StoredObject stored = new StoredObject(storageKey, storageKey, media.contentType(), file.getSize());
        log.info("[STORAGE UPLOAD] provider=s3 implementation=S3StorageService bucket={} key={} contentType={} acl={}",
                bucket, storageKey, media.contentType(), aclLabel);
        return stored;
    }

    @Override
    public StorageObjectStream openStream(String storageKey) {
        String key = normalizeObjectKey(storageKey);
        GetObjectRequest request = GetObjectRequest.builder().bucket(bucket).key(key).build();
        try {
            ResponseInputStream<GetObjectResponse> response = s3Client.getObject(request);
            StorageObjectMetadata metadata = toMetadata(key, response.response());
            return new StorageObjectStream(response, metadata, response);
        } catch (NoSuchKeyException e) {
            throw new BadRequestException("Object not found: " + key);
        }
    }

    @Override
    public StorageObjectMetadata getMetadata(String storageKey) {
        String key = normalizeObjectKey(storageKey);
        try {
            var response = s3Client.headObject(HeadObjectRequest.builder().bucket(bucket).key(key).build());
            return toMetadata(key, response);
        } catch (NoSuchKeyException e) {
            throw new BadRequestException("Object not found: " + key);
        }
    }

    @Override
    public boolean exists(String storageKey) {
        String key = normalizeObjectKey(storageKey);
        try {
            s3Client.headObject(HeadObjectRequest.builder().bucket(bucket).key(key).build());
            return true;
        } catch (NoSuchKeyException e) {
            return false;
        } catch (S3Exception e) {
            log.debug("S3 exists check failed for key {}: {}", key, e.getMessage());
            return false;
        }
    }

    @Override
    public void deleteIfManaged(String urlOrKey) {
        String key = resolveDeletableKey(urlOrKey);
        if (key == null || key.isBlank()) {
            return;
        }
        try {
            s3Client.deleteObject(DeleteObjectRequest.builder()
                    .bucket(bucket)
                    .key(normalizeObjectKey(key))
                    .build());
        } catch (S3Exception e) {
            log.warn("Failed to delete S3 object for {}: {}", urlOrKey, e.getMessage());
        }
    }

    @Override
    public boolean isManagedUrl(String urlOrKey) {
        if (urlOrKey == null || urlOrKey.isBlank()) {
            return false;
        }
        if (ManagedMediaUrlHelper.isManagedStorageKey(urlOrKey, properties)) {
            return true;
        }
        return ManagedMediaUrlHelper.isManagedS3Url(urlOrKey, properties);
    }

    @Override
    public String providerName() {
        return "s3";
    }

    private String resolveDeletableKey(String urlOrKey) {
        String resolved = MediaReferenceResolver.resolveStorageKeyForDelete(urlOrKey, properties, publicBaseUrl);
        if (resolved != null) {
            return resolved;
        }
        if (ManagedMediaUrlHelper.isManagedStorageKey(urlOrKey, properties)) {
            return ManagedMediaUrlHelper.normalizeObjectKey(urlOrKey);
        }
        return null;
    }

    private static StorageObjectMetadata toMetadata(String key, software.amazon.awssdk.services.s3.model.HeadObjectResponse response) {
        return new StorageObjectMetadata(
                key,
                response.contentType(),
                response.contentLength() != null ? response.contentLength() : -1L,
                response.eTag());
    }

    private static StorageObjectMetadata toMetadata(String key, GetObjectResponse response) {
        return new StorageObjectMetadata(
                key,
                response.contentType(),
                response.contentLength() != null ? response.contentLength() : -1L,
                response.eTag());
    }

    private String normalizeObjectKey(String storageKey) {
        return ManagedMediaUrlHelper.normalizeObjectKey(storageKey);
    }

    private PutObjectRequest buildPutObjectRequest(String storageKey,
                                                   MediaUploadValidator.ValidatedMedia media,
                                                   long contentLength) {
        PutObjectRequest.Builder builder = PutObjectRequest.builder()
                .bucket(bucket)
                .key(storageKey)
                .contentType(media.contentType())
                .cacheControl(CACHE_CONTROL)
                .contentLength(contentLength);
        if (publicReadAcl) {
            builder.acl(ObjectCannedACL.PUBLIC_READ);
        }
        return builder.build();
    }

    private static boolean isAclUnsupported(S3Exception exception) {
        if (exception.awsErrorDetails() == null) {
            return false;
        }
        String code = exception.awsErrorDetails().errorCode();
        return "AccessControlListNotSupported".equals(code)
                || "InvalidRequest".equals(code)
                || "NotImplemented".equals(code);
    }

    private static void validateConfiguration(StorageProperties.S3 s3, String assetsPublicBaseUrl) {
        if (isBlank(s3.getEndpoint())) {
            throw new IllegalStateException("S3_ENDPOINT is required when app.storage.provider=s3");
        }
        if (isBlank(s3.getRegion())) {
            throw new IllegalStateException("S3_REGION is required when app.storage.provider=s3");
        }
        if (isBlank(s3.getBucket())) {
            throw new IllegalStateException("S3_BUCKET is required when app.storage.provider=s3");
        }
        if (isBlank(s3.getAccessKeyId()) || isBlank(s3.getSecretAccessKey())) {
            throw new IllegalStateException("S3_ACCESS_KEY_ID and S3_SECRET_ACCESS_KEY are required when app.storage.provider=s3");
        }
    }

    private static boolean isBlank(String value) {
        return value == null || value.isBlank();
    }
}
