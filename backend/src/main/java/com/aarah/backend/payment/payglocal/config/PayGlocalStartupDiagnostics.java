package com.aarah.backend.payment.payglocal.config;

import com.aarah.backend.payment.payglocal.PayGlocalAuthMode;
import com.aarah.backend.payment.payglocal.PayGlocalInitiatePathValidator;
import com.aarah.backend.payment.payglocal.PayGlocalInitiateValidationPolicy;
import com.aarah.backend.payment.payglocal.PayGlocalPublicUrlResolver;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

/**
 * Validates and logs PayGlocal configuration at startup. Fails fast on malformed initiate path.
 */
@Component
public class PayGlocalStartupDiagnostics implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(PayGlocalStartupDiagnostics.class);

    private final PayGlocalProperties properties;
    private final PayGlocalInitiateValidationPolicy validationPolicy;
    private final PayGlocalPublicUrlResolver urlResolver;

    public PayGlocalStartupDiagnostics(PayGlocalProperties properties,
                                         PayGlocalInitiateValidationPolicy validationPolicy,
                                         PayGlocalPublicUrlResolver urlResolver) {
        this.properties = properties;
        this.validationPolicy = validationPolicy;
        this.urlResolver = urlResolver;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (!properties.isEnabled()) {
            log.info("PayGlocal is disabled (payglocal.enabled=false)");
            return;
        }

        String rawPath = properties.getInitiatePath();
        PayGlocalInitiatePathValidator.validateOrThrow(rawPath);
        String normalizedPath = PayGlocalInitiatePathValidator.normalize(rawPath);
        if (!normalizedPath.equals(rawPath != null ? rawPath.trim() : "")) {
            log.warn("PayGlocal initiate-path normalized from '{}' to '{}'", rawPath, normalizedPath);
        }

        PayGlocalAuthMode authMode = properties.resolvedAuthMode();

        log.info("PayGlocal runtime initiate contract: authMode={} initiatePath={} initiateUrl={}",
                authMode.getConfigValue(), normalizedPath, properties.initiateUrl());

        if (authMode == PayGlocalAuthMode.JWE) {
            log.info("PayGlocal initiate: JWE text/plain body + x-gl-token-external (RSA merchant + PayGlocal public PEM)");
        } else {
            boolean apiKeyPresent = properties.getApiKey() != null && !properties.getApiKey().isBlank();
            log.info("PayGlocal initiate: application/json body + x-gl-auth (PayCollect API-key contract)");
            if (!apiKeyPresent) {
                throw new IllegalStateException(
                        "payglocal.auth-mode=api-key requires payglocal.api-key (PAYGLOCAL_API_KEY)");
            }
        }

        log.info(
                "PayGlocal initiate validation: strictValidation={} successReasonCodes={}",
                validationPolicy.isStrictValidation(),
                validationPolicy.getSuccessReasonCodes());

        urlResolver.logStartupUrlConfiguration();

        boolean statusApiKey = properties.getApiKey() != null && !properties.getApiKey().isBlank();
        log.info("PayGlocal Status API x-gl-auth configured={} (optional for initiate; used for reconcile/return page)",
                statusApiKey);
        if (!statusApiKey) {
            log.warn(
                    "PAYGLOCAL_API_KEY not set — initiate still works with JWE keys; "
                            + "return-page auto-confirm and scheduler reconcile need the Status API key");
        }
    }
}
