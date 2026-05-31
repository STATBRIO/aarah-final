package com.aarah.backend.payment.dto;

/**
 * Non-secret PayGlocal setup snapshot for storefront troubleshooting.
 */
public class PaymentSetupDiagnosticsResponse {

    private String merchantReturnUrlHost;
    private boolean localhostReturnUrl;
    private boolean apiKeyConfigured;
    private String authMode;
    private boolean allowLocalhostReturnUrl;
    private boolean payglocalEnabled;
    private String message;

    public String getMerchantReturnUrlHost() {
        return merchantReturnUrlHost;
    }

    public void setMerchantReturnUrlHost(String merchantReturnUrlHost) {
        this.merchantReturnUrlHost = merchantReturnUrlHost;
    }

    public boolean isLocalhostReturnUrl() {
        return localhostReturnUrl;
    }

    public void setLocalhostReturnUrl(boolean localhostReturnUrl) {
        this.localhostReturnUrl = localhostReturnUrl;
    }

    public boolean isApiKeyConfigured() {
        return apiKeyConfigured;
    }

    public void setApiKeyConfigured(boolean apiKeyConfigured) {
        this.apiKeyConfigured = apiKeyConfigured;
    }

    public String getAuthMode() {
        return authMode;
    }

    public void setAuthMode(String authMode) {
        this.authMode = authMode;
    }

    public boolean isAllowLocalhostReturnUrl() {
        return allowLocalhostReturnUrl;
    }

    public void setAllowLocalhostReturnUrl(boolean allowLocalhostReturnUrl) {
        this.allowLocalhostReturnUrl = allowLocalhostReturnUrl;
    }

    public boolean isPayglocalEnabled() {
        return payglocalEnabled;
    }

    public void setPayglocalEnabled(boolean payglocalEnabled) {
        this.payglocalEnabled = payglocalEnabled;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }
}
