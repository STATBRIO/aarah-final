package com.aarah.backend.payment.payglocal.config;

import com.aarah.backend.payment.payglocal.PayGlocalAuthMode;
import com.aarah.backend.payment.payglocal.PayGlocalInitiatePathValidator;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * PayGlocal gateway configuration (env-backed for Railway UAT/PROD).
 */
@ConfigurationProperties(prefix = "payglocal")
public class PayGlocalProperties {

    private boolean enabled = true;
    private String baseUrl = "https://api.uat.payglocal.in";
    private String merchantId = "";
    private String publicKeyId = "";
    private String privateKeyId = "";
    private String merchantPrivateKeyPath = "";
    private String payglocalPublicKeyPath = "";
    private String merchantPrivateKeyPem = "";
    private String payglocalPublicKeyPem = "";
    /** Backend S2S endpoint (POST /api/payment/payglocal/callback) — not sent in PayGlocal initiate payload. */
    private String merchantCallbackUrl = "";
    /**
     * Customer browser return URL — sent to PayGlocal as {@code merchantCallbackURL} in initiate
     * (PayCollect redirects the payer here after payment).
     */
    private String merchantReturnUrl = "";
    private String initiatePath = "/gl/v1/payments/initiate/paycollect";
    /**
     * Initiate auth: {@code jwe} (RSA JWE + x-gl-token-external) or {@code api-key} (plain JSON + x-gl-auth).
     */
    private String authMode = "jwe";
    private boolean initiateStrictValidation = true;
    private String initiateSuccessReasonCodes = "GL-201-001";
    private String initiateSuccessStatuses = "SUCCESS,CREATED,ACCEPTED";
    /** Status API key ({@code x-gl-auth}); also used for initiate when auth-mode=api-key. */
    private String apiKey = "";
    private String statusPathPrefix = "/gl/v1/payments";
    private int statusConnectTimeoutMs = 10_000;
    private int statusReadTimeoutMs = 15_000;
    private int statusMaxRetries = 2;
    private String reconciliationCron = "0 */12 * * * *";
    private int reconciliationMinAgeMinutes = 5;
    /** When &gt; 0, scheduler uses seconds instead of minutes (local dev profile). */
    private int reconciliationMinAgeSeconds = 0;
    private int reconciliationMaxAttempts = 48;
    /** When true, startup fails if PayGlocal return/callback URLs use localhost. */
    private boolean requirePublicUrls = false;
    /** When true, {@code merchantCallbackURL} may use localhost (default for local dev). */
    private boolean allowLocalhostReturnUrl = true;

    public boolean isEnabled() {
        return enabled;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    public String getBaseUrl() {
        return baseUrl;
    }

    public void setBaseUrl(String baseUrl) {
        this.baseUrl = baseUrl;
    }

    public String getMerchantId() {
        return merchantId;
    }

    public void setMerchantId(String merchantId) {
        this.merchantId = merchantId;
    }

    public String getPublicKeyId() {
        return publicKeyId;
    }

    public void setPublicKeyId(String publicKeyId) {
        this.publicKeyId = publicKeyId;
    }

    public String getPrivateKeyId() {
        return privateKeyId;
    }

    public void setPrivateKeyId(String privateKeyId) {
        this.privateKeyId = privateKeyId;
    }

    public String getMerchantPrivateKeyPath() {
        return merchantPrivateKeyPath;
    }

    public void setMerchantPrivateKeyPath(String merchantPrivateKeyPath) {
        this.merchantPrivateKeyPath = merchantPrivateKeyPath;
    }

    public String getPayglocalPublicKeyPath() {
        return payglocalPublicKeyPath;
    }

    public void setPayglocalPublicKeyPath(String payglocalPublicKeyPath) {
        this.payglocalPublicKeyPath = payglocalPublicKeyPath;
    }

    public String getMerchantPrivateKeyPem() {
        return merchantPrivateKeyPem;
    }

    public void setMerchantPrivateKeyPem(String merchantPrivateKeyPem) {
        this.merchantPrivateKeyPem = merchantPrivateKeyPem;
    }

    public String getPayglocalPublicKeyPem() {
        return payglocalPublicKeyPem;
    }

    public void setPayglocalPublicKeyPem(String payglocalPublicKeyPem) {
        this.payglocalPublicKeyPem = payglocalPublicKeyPem;
    }

    public String getMerchantCallbackUrl() {
        return merchantCallbackUrl;
    }

    public void setMerchantCallbackUrl(String merchantCallbackUrl) {
        this.merchantCallbackUrl = merchantCallbackUrl;
    }

    public String getInitiatePath() {
        return initiatePath;
    }

    public void setInitiatePath(String initiatePath) {
        this.initiatePath = initiatePath;
    }

    public boolean isInitiateStrictValidation() {
        return initiateStrictValidation;
    }

    public void setInitiateStrictValidation(boolean initiateStrictValidation) {
        this.initiateStrictValidation = initiateStrictValidation;
    }

    public String getInitiateSuccessReasonCodes() {
        return initiateSuccessReasonCodes;
    }

    public void setInitiateSuccessReasonCodes(String initiateSuccessReasonCodes) {
        this.initiateSuccessReasonCodes = initiateSuccessReasonCodes;
    }

    public String getInitiateSuccessStatuses() {
        return initiateSuccessStatuses;
    }

    public void setInitiateSuccessStatuses(String initiateSuccessStatuses) {
        this.initiateSuccessStatuses = initiateSuccessStatuses;
    }

    public String getAuthMode() {
        return authMode;
    }

    public void setAuthMode(String authMode) {
        this.authMode = authMode;
    }

    public PayGlocalAuthMode resolvedAuthMode() {
        return PayGlocalAuthMode.fromConfig(authMode);
    }

    public String initiateUrl() {
        String base = baseUrl == null ? "" : baseUrl.replaceAll("/+$", "");
        String path = PayGlocalInitiatePathValidator.normalize(initiatePath);
        return base + path;
    }

    public String statusPath(String statusId) {
        String prefix = statusPathPrefix == null ? "/gl/v1/payments" : statusPathPrefix;
        if (!prefix.startsWith("/")) {
            prefix = "/" + prefix;
        }
        prefix = prefix.replaceAll("/+$", "");
        return prefix + "/" + statusId + "/status";
    }

    public String getMerchantReturnUrl() {
        return merchantReturnUrl;
    }

    public void setMerchantReturnUrl(String merchantReturnUrl) {
        this.merchantReturnUrl = merchantReturnUrl;
    }

    /**
     * Value for PayGlocal initiate field {@code merchantCallbackURL} (customer browser return).
     */
    public String getMerchantBrowserReturnUrl() {
        return merchantReturnUrl;
    }

    public String getApiKey() {
        return apiKey;
    }

    public void setApiKey(String apiKey) {
        this.apiKey = apiKey;
    }

    public String getStatusPathPrefix() {
        return statusPathPrefix;
    }

    public void setStatusPathPrefix(String statusPathPrefix) {
        this.statusPathPrefix = statusPathPrefix;
    }

    public int getStatusConnectTimeoutMs() {
        return statusConnectTimeoutMs;
    }

    public void setStatusConnectTimeoutMs(int statusConnectTimeoutMs) {
        this.statusConnectTimeoutMs = statusConnectTimeoutMs;
    }

    public int getStatusReadTimeoutMs() {
        return statusReadTimeoutMs;
    }

    public void setStatusReadTimeoutMs(int statusReadTimeoutMs) {
        this.statusReadTimeoutMs = statusReadTimeoutMs;
    }

    public int getStatusMaxRetries() {
        return statusMaxRetries;
    }

    public void setStatusMaxRetries(int statusMaxRetries) {
        this.statusMaxRetries = statusMaxRetries;
    }

    public String getReconciliationCron() {
        return reconciliationCron;
    }

    public void setReconciliationCron(String reconciliationCron) {
        this.reconciliationCron = reconciliationCron;
    }

    public int getReconciliationMinAgeMinutes() {
        return reconciliationMinAgeMinutes;
    }

    public void setReconciliationMinAgeMinutes(int reconciliationMinAgeMinutes) {
        this.reconciliationMinAgeMinutes = reconciliationMinAgeMinutes;
    }

    public int getReconciliationMinAgeSeconds() {
        return reconciliationMinAgeSeconds;
    }

    public void setReconciliationMinAgeSeconds(int reconciliationMinAgeSeconds) {
        this.reconciliationMinAgeSeconds = reconciliationMinAgeSeconds;
    }

    public int getReconciliationMaxAttempts() {
        return reconciliationMaxAttempts;
    }

    public void setReconciliationMaxAttempts(int reconciliationMaxAttempts) {
        this.reconciliationMaxAttempts = reconciliationMaxAttempts;
    }

    public boolean isRequirePublicUrls() {
        return requirePublicUrls;
    }

    public void setRequirePublicUrls(boolean requirePublicUrls) {
        this.requirePublicUrls = requirePublicUrls;
    }

    public boolean isAllowLocalhostReturnUrl() {
        return allowLocalhostReturnUrl;
    }

    public void setAllowLocalhostReturnUrl(boolean allowLocalhostReturnUrl) {
        this.allowLocalhostReturnUrl = allowLocalhostReturnUrl;
    }
}
