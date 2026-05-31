package com.aarah.backend.payment.payglocal;

import com.aarah.backend.payment.payglocal.config.PayGlocalProperties;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.net.URI;
import java.util.Locale;

/**
 * Resolves absolute PayGlocal browser/callback URLs and detects localhost usage in gateway payloads.
 */
@Component
public class PayGlocalPublicUrlResolver {

    private static final Logger log = LoggerFactory.getLogger(PayGlocalPublicUrlResolver.class);

    private final PayGlocalProperties properties;

    public PayGlocalPublicUrlResolver(PayGlocalProperties properties) {
        this.properties = properties;
    }

    /**
     * URL sent to PayGlocal as {@code merchantCallbackURL} (customer browser return after hosted checkout).
     */
    public String resolveMerchantBrowserReturnUrl() {
        return resolveAbsoluteUrl(
                properties.getMerchantReturnUrl(),
                "payglocal.merchant-return-url");
    }

    /**
     * Backend S2S callback (not sent in initiate payload; optional PayGlocal server notification).
     */
    public String resolveMerchantBackendCallbackUrl() {
        return resolveAbsoluteUrl(
                properties.getMerchantCallbackUrl(),
                "payglocal.merchant-callback-url");
    }

    public boolean isLocalhostUrl(String url) {
        if (url == null || url.isBlank()) {
            return false;
        }
        try {
            URI uri = URI.create(url.trim());
            String host = uri.getHost();
            if (host == null) {
                return false;
            }
            String lower = host.toLowerCase(Locale.ROOT);
            return "localhost".equals(lower)
                    || "127.0.0.1".equals(lower)
                    || lower.endsWith(".localhost")
                    || "0.0.0.0".equals(lower);
        } catch (Exception ex) {
            return url.toLowerCase(Locale.ROOT).contains("localhost");
        }
    }

    public void logStartupUrlConfiguration() {
        String browserReturn = resolveMerchantBrowserReturnUrl();
        String backendCallback = resolveMerchantBackendCallbackUrl();

        // Explicit stable log line for runtime return URL verification
        log.info("[PAYGLOCAL RETURN URL] runtimeMerchantReturnUrl={}", browserReturn);
        log.info("PayGlocal URL config merchantCallbackURL(browserReturn)={}", browserReturn);
        log.info("PayGlocal URL config backendCallbackUrl(S2S, not in initiate)={}", backendCallback);

        boolean returnLocal = isLocalhostUrl(browserReturn);
        boolean callbackLocal = isLocalhostUrl(backendCallback);
        if (returnLocal || callbackLocal) {
            log.info(
                    "PayGlocal URLs use localhost (local dev). browserReturnLocalhost={} backendCallbackLocalhost={}",
                    returnLocal,
                    callbackLocal);
        } else {
            log.info("PayGlocal public URL check passed (no localhost in configured return/callback URLs)");
        }

        if (properties.isRequirePublicUrls() && (returnLocal || callbackLocal)) {
            throw new IllegalStateException(
                    "payglocal.require-public-urls=true but merchant return/callback URL is localhost. "
                            + "Set PAYGLOCAL_MERCHANT_RETURN_URL to your public frontend HTTPS URL.");
        }
    }

    public void logInitiatePayloadUrls(String merchantTxnId, String merchantCallbackURL) {
        boolean localhost = isLocalhostUrl(merchantCallbackURL);
        log.info(
                "PayGlocal initiate payload URLs merchantTxnId={} merchantCallbackURL={} localhostInPayload={}",
                merchantTxnId,
                merchantCallbackURL,
                localhost);
        if (localhost) {
            log.debug(
                    "PayGlocal initiate merchantCallbackURL is localhost merchantTxnId={}",
                    merchantTxnId);
        }
    }

    public static String resolveAbsoluteUrl(String raw, String fieldName) {
        if (raw == null || raw.isBlank()) {
            throw new IllegalStateException(fieldName + " is not configured");
        }
        String trimmed = raw.trim();
        if (!trimmed.startsWith("http://") && !trimmed.startsWith("https://")) {
            throw new IllegalStateException(fieldName + " must be an absolute URL starting with http:// or https://");
        }
        try {
            URI uri = URI.create(trimmed);
            if (uri.getHost() == null || uri.getHost().isBlank()) {
                throw new IllegalStateException(fieldName + " must include a host");
            }
            String path = uri.getPath() == null ? "" : uri.getPath();
            if (path.endsWith("/") && path.length() > 1) {
                path = path.substring(0, path.length() - 1);
            }
            String rebuilt = uri.getScheme() + "://" + uri.getHost()
                    + (uri.getPort() > 0 ? ":" + uri.getPort() : "")
                    + path
                    + (uri.getQuery() != null ? "?" + uri.getQuery() : "");
            return rebuilt;
        } catch (IllegalStateException e) {
            throw e;
        } catch (Exception ex) {
            throw new IllegalStateException("Invalid " + fieldName + ": " + trimmed, ex);
        }
    }
}
