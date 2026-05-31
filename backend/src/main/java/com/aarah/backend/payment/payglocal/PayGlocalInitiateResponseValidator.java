package com.aarah.backend.payment.payglocal;

import com.aarah.backend.payment.payglocal.dto.PayGlocalInitiateData;
import com.aarah.backend.payment.payglocal.dto.PayGlocalInitiateResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.net.URI;
import java.util.Locale;

/**
 * Validates PayGlocal initiate API responses before exposing {@code redirectUrl} to the browser.
 * <p>
 * Hosted PayCollect initiate creates a checkout session — it is not payment success. PayGlocal commonly
 * returns {@code reasonCode=GL-201-001} with {@code status=INPROGRESS} (or PENDING / REDIRECT / empty)
 * and a payflow-ui {@code redirectUrl}. Confirmation remains via callback, Status API, and reconciliation.
 */
public final class PayGlocalInitiateResponseValidator {

    private static final Logger log = LoggerFactory.getLogger(PayGlocalInitiateResponseValidator.class);

    private PayGlocalInitiateResponseValidator() {
    }

    public static ValidationResult validate(PayGlocalInitiateResponse response,
                                            String merchantTxnId,
                                            String browserReturnUrl,
                                            String authMode,
                                            PayGlocalInitiateValidationPolicy policy) {
        if (response == null) {
            return logAndFail("EMPTY_RESPONSE", "PayGlocal returned no response body",
                    authMode, merchantTxnId, null, null, null, null);
        }

        String status = normalize(response.getStatus());
        String reasonCode = normalize(response.getReasonCode());
        String message = response.getMessage();
        String gid = response.getGid();

        PayGlocalInitiateData data = response.getData();
        String redirectUrl = data != null ? data.getRedirectUrl() : null;

        log.info(
                "PayGlocal initiate validate authMode={} merchantTxnId={} gatewayStatus={} reasonCode={} message={} gid={} redirectUrl={} redirectHost={}",
                authMode,
                merchantTxnId,
                status,
                reasonCode,
                truncate(message, 200),
                gid,
                truncate(redirectUrl, 120),
                redirectHost(redirectUrl));

        if (gid == null || gid.isBlank()) {
            return logAndFail(
                    reasonCode != null ? reasonCode : "MISSING_GID",
                    "PayGlocal did not return a transaction id (gid)",
                    authMode, merchantTxnId, status, reasonCode, redirectUrl, "missing_gid");
        }

        if (redirectUrl == null || redirectUrl.isBlank()) {
            return logAndFail(
                    reasonCode != null ? reasonCode : "MISSING_REDIRECT",
                    "PayGlocal did not return a hosted checkout URL",
                    authMode, merchantTxnId, status, reasonCode, redirectUrl, "missing_redirect");
        }

        String redirect = redirectUrl.trim();
        RedirectDiagnostics redirectDiagnostics = analyzeRedirectUrl(redirect, browserReturnUrl);
        log.info(
                "PayGlocal redirectUrl diagnostics authMode={} merchantTxnId={} host={} payflowUi={} chainsToMerchantReturn={} looksLikeHostedCheckout={}",
                authMode,
                merchantTxnId,
                redirectDiagnostics.host(),
                redirectDiagnostics.containsPayflowUi(),
                redirectDiagnostics.chainsToMerchantReturn(),
                redirectDiagnostics.looksLikeHostedCheckout());

        if (redirectDiagnostics.chainsToMerchantReturn()) {
            log.warn(
                    "Hosted checkout session likely invalidated — redirectUrl chains to merchant return authMode={} merchantTxnId={}",
                    authMode,
                    merchantTxnId);
            return logAndFail(
                    reasonCode != null ? reasonCode : "INVALID_REDIRECT",
                    "PayGlocal redirect URL points to merchant return page — hosted session likely failed",
                    authMode, merchantTxnId, status, reasonCode, redirect, "redirect_chains_to_merchant_return");
        }

        if (!redirectDiagnostics.looksLikeHostedCheckout()) {
            return logAndFail(
                    reasonCode != null ? reasonCode : "INVALID_REDIRECT",
                    "PayGlocal redirect URL does not look like a hosted checkout page",
                    authMode, merchantTxnId, status, reasonCode, redirect, "redirect_not_payflow");
        }

        // Check reasonCode allowlist FIRST — this is the authoritative success signal from PayGlocal.
        // Message text is unreliable (PayGlocal may include words like "invalid" in informational messages
        // even on successful session creation), so we must not gate on it before the reasonCode check.
        PayGlocalInitiateValidationPolicy activePolicy = policy != null ? policy : null;

        if (activePolicy != null && activePolicy.isAllowedReasonCode(reasonCode)) {
            log.info(
                    "PayGlocal initiate ACCEPTED authMode={} merchantTxnId={} decision=primary_hosted_success "
                            + "reasonCode={} gatewayStatus={} (informational; INPROGRESS/PENDING normal for session creation) redirectHost={}",
                    authMode,
                    merchantTxnId,
                    reasonCode,
                    status,
                    redirectDiagnostics.host());
            if (activePolicy.isInformationalGatewayStatus(status)) {
                log.debug(
                        "PayGlocal initiate gatewayStatus={} treated as informational lifecycle state, not payment outcome",
                        status);
            } else if (status != null && !status.isBlank()) {
                log.info(
                        "PayGlocal initiate gatewayStatus={} is non-standard but reasonCode+payflow redirect passed — allowing redirect",
                        status);
            }
            return ValidationResult.success(redirect, gid, "primary_hosted_success");
        }

        // reasonCode not in allowlist — now check for explicit terminal failure codes/status
        if (isExplicitFailure(reasonCode, status)) {
            return logAndFail(
                    reasonCode != null ? reasonCode : status,
                    message != null && !message.isBlank()
                            ? message
                            : "PayGlocal rejected the payment session",
                    authMode, merchantTxnId, status, reasonCode, redirect, "explicit_gateway_failure");
        }

        return logAndFail(
                reasonCode != null ? reasonCode : "REASON_CODE_NOT_ALLOWED",
                "PayGlocal initiate reasonCode is not an accepted hosted session code",
                authMode,
                merchantTxnId,
                status,
                reasonCode,
                redirect,
                "reason_code_not_allowed");
    }

    /**
     * Terminal gateway signals — must not redirect browser to payflow.
     * Only checks reasonCode and status; message text is not reliable enough to gate on.
     */
    private static boolean isExplicitFailure(String reasonCode, String status) {
        if (reasonCode != null) {
            if (reasonCode.startsWith("GL-400")) {
                return true;
            }
            if ("GL-201-020".equals(reasonCode)) {
                return true;
            }
            if (reasonCode.startsWith("GL-501")) {
                return true;
            }
            if (reasonCode.contains("INVALID_REQUEST") || "INVALID_REQUEST".equals(reasonCode)) {
                return true;
            }
        }
        if (status != null) {
            String s = status;
            if (s.contains("INVALID_REQUEST") || "FAILED".equals(s) || s.contains("FAIL")) {
                return true;
            }
            if (s.contains("ERROR") || s.contains("DECLINE")) {
                return true;
            }
        }
        return false;
    }

    private static ValidationResult logAndFail(String failureCode,
                                               String failureMessage,
                                               String authMode,
                                               String merchantTxnId,
                                               String status,
                                               String reasonCode,
                                               String redirectUrl,
                                               String decision) {
        log.error(
                "PayGlocal initiate REJECTED authMode={} merchantTxnId={} decision={} failureCode={} "
                        + "gatewayStatus={} reasonCode={} redirectUrl={} message={}",
                authMode,
                merchantTxnId,
                decision,
                failureCode,
                status,
                reasonCode,
                truncate(redirectUrl, 120),
                failureMessage);
        return ValidationResult.failure(failureCode, failureMessage);
    }

    public static RedirectDiagnostics analyzeRedirectUrl(String redirectUrl, String browserReturnUrl) {
        String host = redirectHost(redirectUrl);
        String lower = redirectUrl.toLowerCase(Locale.ROOT);
        boolean payflow = lower.contains("payflow-ui") || lower.contains("/gl/payflow-ui");
        boolean payglocal = lower.contains("payglocal");
        boolean chainsToReturn = false;
        if (browserReturnUrl != null && !browserReturnUrl.isBlank()) {
            chainsToReturn = redirectUrl.equalsIgnoreCase(browserReturnUrl.trim())
                    || (lower.contains("/payment/return") && !payglocal);
        }
        boolean looksHosted = payglocal && payflow && !chainsToReturn;
        return new RedirectDiagnostics(host, payflow, payglocal, chainsToReturn, looksHosted);
    }

    private static String redirectHost(String redirectUrl) {
        try {
            URI uri = URI.create(redirectUrl);
            return uri.getHost() != null ? uri.getHost() : redirectUrl;
        } catch (Exception ex) {
            return "unparseable";
        }
    }

    private static String normalize(String value) {
        return value == null ? null : value.trim().toUpperCase(Locale.ROOT);
    }

    private static String truncate(String s, int max) {
        if (s == null) {
            return null;
        }
        return s.length() <= max ? s : s.substring(0, max);
    }

    public record RedirectDiagnostics(
            String host,
            boolean containsPayflowUi,
            boolean containsPayglocal,
            boolean chainsToMerchantReturn,
            boolean looksLikeHostedCheckout) {
    }

    public record ValidationResult(
            boolean success,
            String redirectUrl,
            String gid,
            String failureCode,
            String failureMessage,
            String decision) {

        public static ValidationResult success(String redirectUrl, String gid, String decision) {
            return new ValidationResult(true, redirectUrl, gid, null, null, decision);
        }

        public static ValidationResult failure(String failureCode, String failureMessage) {
            return new ValidationResult(false, null, null, failureCode, failureMessage, null);
        }
    }
}
