package com.aarah.backend.upload.config;

import com.aarah.backend.upload.service.LocalStorageService;
import com.aarah.backend.upload.service.S3StorageService;
import com.aarah.backend.upload.service.StorageService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Component;

/**
 * Logs resolved object-storage configuration at startup (secrets masked).
 */
@Component
public class StorageStartupDiagnostics implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(StorageStartupDiagnostics.class);

    private final StorageProperties properties;
    private final StorageService storageService;
    private final Environment environment;

    public StorageStartupDiagnostics(StorageProperties properties,
                                       StorageService storageService,
                                       Environment environment) {
        this.properties = properties;
        this.storageService = storageService;
        this.environment = environment;
    }

    @Override
    public void run(ApplicationArguments args) {
        String configuredProvider = properties.getProvider();
        String envProvider = environment.getProperty("app.storage.provider");
        String implementation = storageService.getClass().getSimpleName();

        log.info("[STORAGE] Provider: {} (resolved app.storage.provider={})",
                configuredProvider, envProvider != null ? envProvider : configuredProvider);
        log.info("[STORAGE] Implementation: {}", implementation);

        if (storageService instanceof S3StorageService) {
            logS3Configuration();
            return;
        }

        if (storageService instanceof LocalStorageService) {
            logLocalConfiguration(configuredProvider);
            return;
        }

        log.warn("[STORAGE] Unknown StorageService implementation: {}", storageService.getClass().getName());
    }

    private void logS3Configuration() {
        StorageProperties.S3 s3 = properties.getS3();
        log.info("[STORAGE] Bucket: {}", maskEmpty(s3.getBucket()));
        log.info("[STORAGE] Endpoint: {}", maskEmpty(s3.getEndpoint()));
        log.info("[STORAGE] Region: {}", maskEmpty(s3.getRegion()));
        log.info("[STORAGE] Path-style access: {}", s3.isPathStyleAccess());
        log.info("[STORAGE] Key prefix: {}", maskEmpty(s3.getKeyPrefix()));
        log.info("[STORAGE] Assets public base URL: {}", maskEmpty(properties.getAssetsPublicBaseUrl()));
        log.info("[STORAGE] Object ACL on upload: {}", s3.isPublicReadAcl() ? "public-read" : "disabled (bucket default)");
        log.info("[STORAGE] Access key configured: {}", isPresent(s3.getAccessKeyId()));
        log.info("[STORAGE] Secret key configured: {}", isPresent(s3.getSecretAccessKey()));
        log.info("[STORAGE] Static /uploads/** serving: disabled (S3 provider active)");
    }

    private void logLocalConfiguration(String configuredProvider) {
        String uploadsDir = environment.getProperty("app.uploads.directory", "uploads");
        String publicBaseUrl = environment.getProperty("app.public-base-url", "http://localhost:8080");
        log.info("[STORAGE] Local uploads directory: {}", uploadsDir);
        log.info("[STORAGE] Public base URL: {}", publicBaseUrl);
        log.info("[STORAGE] Static /uploads/** serving: enabled");

        if ("s3".equalsIgnoreCase(configuredProvider) || "s3".equalsIgnoreCase(environment.getProperty("APP_STORAGE_PROVIDER"))) {
            log.error("[STORAGE] APP_STORAGE_PROVIDER=s3 was requested but LocalStorageService is active. "
                    + "Check env var spelling, Spring profile overrides, and that all S3 settings are present "
                    + "(missing S3 config prevents S3StorageService bean creation).");
        } else if (!"local".equalsIgnoreCase(configuredProvider)) {
            log.warn("[STORAGE] Unexpected provider value '{}'; local storage is active", configuredProvider);
        }
    }

    private static String maskEmpty(String value) {
        if (value == null || value.isBlank()) {
            return "(not set)";
        }
        return value.trim();
    }

    private static boolean isPresent(String value) {
        return value != null && !value.isBlank();
    }
}
