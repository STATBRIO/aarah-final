package com.aarah.backend.payment.payglocal;

import com.aarah.backend.payment.payglocal.config.PayGlocalProperties;
import org.springframework.stereotype.Component;

import java.util.Arrays;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * PayGlocal initiate response validation policy.
 * <p>
 * Hosted PayCollect: primary success = allowlisted {@code reasonCode} (e.g. GL-201-001) + valid payflow
 * {@code redirectUrl}. Top-level {@code status} (INPROGRESS, PENDING, etc.) is lifecycle state only —
 * initiate success is not payment capture success.
 */
@Component
public class PayGlocalInitiateValidationPolicy {

    private final Set<String> successReasonCodes;
    private final Set<String> informationalStatusTokens;
    private final boolean strictValidation;

    public PayGlocalInitiateValidationPolicy(PayGlocalProperties properties) {
        this.strictValidation = properties.isInitiateStrictValidation();
        this.successReasonCodes = parseCsv(properties.getInitiateSuccessReasonCodes(), "GL-201-001");
        this.informationalStatusTokens = parseCsv(
                properties.getInitiateSuccessStatuses(),
                "SUCCESS,CREATED,ACCEPTED,INPROGRESS,PENDING,REDIRECT,PROCESSING,INITIATED");
    }

    public boolean isStrictValidation() {
        return strictValidation;
    }

    public Set<String> getSuccessReasonCodes() {
        return successReasonCodes;
    }

    public Set<String> getInformationalStatusTokens() {
        return informationalStatusTokens;
    }

    /**
     * Primary hosted-checkout initiate success: PayGlocal accepted session creation.
     */
    public boolean isAllowedReasonCode(String reasonCode) {
        if (reasonCode == null || reasonCode.isBlank()) {
            return false;
        }
        return successReasonCodes.contains(reasonCode.trim().toUpperCase(Locale.ROOT));
    }

    /**
     * Secondary / informational — logged only; not required for redirect when reasonCode + payflow URL pass.
     */
    public boolean isInformationalGatewayStatus(String status) {
        if (status == null || status.isBlank()) {
            return true;
        }
        String upper = status.trim().toUpperCase(Locale.ROOT);
        if ("OK".equals(upper)) {
            return true;
        }
        for (String token : informationalStatusTokens) {
            if (upper.contains(token)) {
                return true;
            }
        }
        return false;
    }

    private static Set<String> parseCsv(String raw, String defaultValue) {
        String source = (raw == null || raw.isBlank()) ? defaultValue : raw;
        return Arrays.stream(source.split(","))
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .map(s -> s.toUpperCase(Locale.ROOT))
                .collect(Collectors.toUnmodifiableSet());
    }
}
