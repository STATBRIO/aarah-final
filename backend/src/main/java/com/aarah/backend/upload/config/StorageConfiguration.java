package com.aarah.backend.upload.config;

import com.aarah.backend.upload.service.LocalStorageService;
import com.aarah.backend.upload.service.S3StorageService;
import com.aarah.backend.upload.service.StorageService;
import com.aarah.backend.upload.validation.MediaUploadValidator;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Wires the active {@link StorageService} implementation based on {@code app.storage.provider}.
 */
@Configuration
@EnableConfigurationProperties(StorageProperties.class)
public class StorageConfiguration {

    @Bean
    @ConditionalOnProperty(name = "app.storage.provider", havingValue = "s3")
    public StorageService s3StorageService(MediaUploadValidator validator, StorageProperties properties) {
        return new S3StorageService(validator, properties);
    }

    @Bean
    @ConditionalOnProperty(name = "app.storage.provider", havingValue = "local", matchIfMissing = true)
    public StorageService localStorageService(
            MediaUploadValidator validator,
            StorageProperties storageProperties,
            @Value("${app.uploads.directory:uploads}") String uploadsDirectory,
            @Value("${app.public-base-url:http://localhost:8080}") String publicBaseUrl) {
        return new LocalStorageService(validator, storageProperties, uploadsDirectory, publicBaseUrl);
    }
}
