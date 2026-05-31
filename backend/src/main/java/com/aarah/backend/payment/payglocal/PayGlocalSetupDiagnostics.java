package com.aarah.backend.payment.payglocal;

import com.aarah.backend.payment.dto.PaymentSetupDiagnosticsResponse;
import com.aarah.backend.payment.payglocal.config.PayGlocalProperties;
import org.springframework.stereotype.Component;

import java.net.URI;
import java.util.ArrayList;
import java.util.List;

@Component
public class PayGlocalSetupDiagnostics {

    private final PayGlocalProperties properties;
    private final PayGlocalPublicUrlResolver urlResolver;

    public PayGlocalSetupDiagnostics(PayGlocalProperties properties, PayGlocalPublicUrlResolver urlResolver) {
        this.properties = properties;
        this.urlResolver = urlResolver;
    }

    public PaymentSetupDiagnosticsResponse snapshot() {
        PaymentSetupDiagnosticsResponse r = new PaymentSetupDiagnosticsResponse();
        r.setPayglocalEnabled(properties.isEnabled());
        r.setAuthMode(properties.resolvedAuthMode().getConfigValue());
        r.setAllowLocalhostReturnUrl(properties.isAllowLocalhostReturnUrl());
        r.setApiKeyConfigured(properties.getApiKey() != null && !properties.getApiKey().isBlank());

        String returnUrl = urlResolver.resolveMerchantBrowserReturnUrl();
        r.setLocalhostReturnUrl(urlResolver.isLocalhostUrl(returnUrl));
        r.setMerchantReturnUrlHost(hostOf(returnUrl));
        r.setMessage(buildMessage(r));
        return r;
    }

    public void applyToPaymentResponse(com.aarah.backend.payment.dto.PaymentResponse response) {
        PaymentSetupDiagnosticsResponse snap = snapshot();
        response.setSetupReturnUrlHost(snap.getMerchantReturnUrlHost());
        response.setSetupApiKeyConfigured(snap.isApiKeyConfigured());
        response.setSetupAuthMode(snap.getAuthMode());
        response.setSetupMessage(snap.getMessage());
    }

    private static String buildMessage(PaymentSetupDiagnosticsResponse r) {
        List<String> notes = new ArrayList<>();
        if (!r.isApiKeyConfigured()) {
            notes.add(
                    "PAYGLOCAL_API_KEY optional for payment start (JWE keys used); "
                            + "set it to auto-confirm on /payment/return");
        }
        if (notes.isEmpty()) {
            return "PayGlocal initiate uses JWE/RSA keys; Status API key configured for confirmation";
        }
        return String.join("; ", notes);
    }

    private static String hostOf(String url) {
        try {
            URI uri = URI.create(url.trim());
            return uri.getHost() != null ? uri.getHost() : "unknown";
        } catch (Exception e) {
            return "invalid-url";
        }
    }
}
