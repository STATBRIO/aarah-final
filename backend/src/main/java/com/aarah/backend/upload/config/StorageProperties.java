package com.aarah.backend.upload.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Object storage configuration for local disk and S3-compatible providers.
 */
@ConfigurationProperties(prefix = "app.storage")
public class StorageProperties {

    /**
     * Active provider: {@code local} or {@code s3}.
     */
    private String provider = "local";

    /**
     * Public HTTPS base URL for assets (CDN or bucket URL). Required for {@code s3} provider.
     */
    private String assetsPublicBaseUrl = "";

    private final S3 s3 = new S3();

    public String getProvider() {
        return provider;
    }

    public void setProvider(String provider) {
        this.provider = provider;
    }

    public String getAssetsPublicBaseUrl() {
        return assetsPublicBaseUrl;
    }

    public void setAssetsPublicBaseUrl(String assetsPublicBaseUrl) {
        this.assetsPublicBaseUrl = assetsPublicBaseUrl;
    }

    public S3 getS3() {
        return s3;
    }

    public static class S3 {

        private String endpoint = "";
        private String region = "us-east-1";
        private String bucket = "";
        private String accessKeyId = "";
        private String secretAccessKey = "";
        private boolean pathStyleAccess = true;
        private String keyPrefix = "aarah";
        /**
         * When true, sets {@code public-read} canned ACL on uploaded ecommerce media objects.
         */
        private boolean publicReadAcl = true;

        public String getEndpoint() {
            return endpoint;
        }

        public void setEndpoint(String endpoint) {
            this.endpoint = endpoint;
        }

        public String getRegion() {
            return region;
        }

        public void setRegion(String region) {
            this.region = region;
        }

        public String getBucket() {
            return bucket;
        }

        public void setBucket(String bucket) {
            this.bucket = bucket;
        }

        public String getAccessKeyId() {
            return accessKeyId;
        }

        public void setAccessKeyId(String accessKeyId) {
            this.accessKeyId = accessKeyId;
        }

        public String getSecretAccessKey() {
            return secretAccessKey;
        }

        public void setSecretAccessKey(String secretAccessKey) {
            this.secretAccessKey = secretAccessKey;
        }

        public boolean isPathStyleAccess() {
            return pathStyleAccess;
        }

        public void setPathStyleAccess(boolean pathStyleAccess) {
            this.pathStyleAccess = pathStyleAccess;
        }

        public String getKeyPrefix() {
            return keyPrefix;
        }

        public void setKeyPrefix(String keyPrefix) {
            this.keyPrefix = keyPrefix;
        }

        public boolean isPublicReadAcl() {
            return publicReadAcl;
        }

        public void setPublicReadAcl(boolean publicReadAcl) {
            this.publicReadAcl = publicReadAcl;
        }
    }
}
