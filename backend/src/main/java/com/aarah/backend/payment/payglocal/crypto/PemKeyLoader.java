package com.aarah.backend.payment.payglocal.crypto;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.security.KeyFactory;
import java.security.PrivateKey;
import java.security.PublicKey;
import java.security.spec.PKCS8EncodedKeySpec;
import java.security.spec.X509EncodedKeySpec;
import java.util.Base64;

/**
 * Loads RSA keys from classpath PEM files (local dev) or inline PEM strings (e.g. Railway env vars).
 */
public final class PemKeyLoader {

    private static final Logger log = LoggerFactory.getLogger(PemKeyLoader.class);

    private static final String CLASSPATH_PREFIX = "classpath:";
    private static final String PRIVATE_BEGIN = "-----BEGIN PRIVATE KEY-----";
    private static final String PRIVATE_END = "-----END PRIVATE KEY-----";
    private static final String RSA_PRIVATE_BEGIN = "-----BEGIN RSA PRIVATE KEY-----";
    private static final String PUBLIC_BEGIN = "-----BEGIN PUBLIC KEY-----";
    private static final String PUBLIC_END = "-----END PUBLIC KEY-----";
    private static final String CERTIFICATE_BEGIN = "-----BEGIN CERTIFICATE-----";

    private PemKeyLoader() {
    }

    /**
     * Describes where PEM content will be loaded from (for startup diagnostics; no secrets).
     */
    public static String describeKeySource(String path, String inlinePem) {
        if (path != null && !path.isBlank()) {
            return path.trim();
        }
        if (inlinePem != null && !inlinePem.isBlank()) {
            return "inline-pem";
        }
        return "not-configured";
    }

    /**
     * Prefer {@code classpath:...} path when set; otherwise use inline PEM (env / properties).
     */
    public static String resolvePemContent(String path, String inlinePem) {
        if (path != null && !path.isBlank()) {
            return loadPemFromClasspath(path.trim());
        }
        if (inlinePem != null && !inlinePem.isBlank()) {
            log.info("PayGlocal PEM: loading from inline-pem, firstLine={}", firstPemLine(inlinePem));
            return inlinePem;
        }
        throw new IllegalArgumentException("PEM is missing: configure a key path or inline PEM content");
    }

    /**
     * Returns true if the classpath resource exists (case-sensitive).
     */
    public static boolean classpathResourceExists(String location) {
        String resourcePath = toClasspathResourcePath(location);
        if (resourcePath == null) {
            return false;
        }
        ClassLoader classLoader = PemKeyLoader.class.getClassLoader();
        try (InputStream in = classLoader.getResourceAsStream(resourcePath)) {
            return in != null;
        } catch (IOException e) {
            return false;
        }
    }

    /**
     * Reads PEM text from a classpath resource, preserving original line breaks.
     */
    public static String loadPemFromClasspath(String location) {
        if (location == null || location.isBlank()) {
            throw new IllegalArgumentException("PEM classpath location is blank");
        }
        String resourcePath = toClasspathResourcePath(location);
        if (resourcePath == null) {
            throw new IllegalArgumentException(
                    "Unsupported PEM location (expected classpath:): " + location);
        }

        boolean exists = classpathResourceExists(location);
        log.info(
                "PayGlocal PEM classpath check: location={}, resourcePath={}, exists={}",
                location,
                resourcePath,
                exists);

        ClassLoader classLoader = PemKeyLoader.class.getClassLoader();
        try (InputStream in = classLoader.getResourceAsStream(resourcePath)) {
            if (in == null) {
                throw new IllegalArgumentException("Classpath PEM not found: " + location);
            }
            String pem = new String(in.readAllBytes(), StandardCharsets.UTF_8);
            log.info(
                    "PayGlocal PEM loaded from classpath: resourcePath={}, firstLine={}, pemKind={}",
                    resourcePath,
                    firstPemLine(pem),
                    detectPemKind(pem));
            return pem;
        } catch (IOException e) {
            throw new IllegalArgumentException("Failed to read PEM from " + location, e);
        }
    }

    public static PublicKey loadPublicKey(String pemContent) {
        if (pemContent == null || pemContent.isBlank()) {
            throw new IllegalArgumentException("PayGlocal public key PEM is missing");
        }
        log.info(
                "PayGlocal parsing PUBLIC key: firstLine={}, pemKind={}",
                firstPemLine(pemContent),
                detectPemKind(pemContent));
        byte[] der = decodePem(pemContent);
        try {
            KeyFactory keyFactory = KeyFactory.getInstance("RSA");
            PublicKey key = keyFactory.generatePublic(new X509EncodedKeySpec(der));
            log.info("PayGlocal key parsed successfully as PUBLIC");
            return key;
        } catch (Exception e) {
            throw new IllegalArgumentException("Invalid PayGlocal public key PEM", e);
        }
    }

    public static PrivateKey loadPrivateKey(String pemContent) {
        if (pemContent == null || pemContent.isBlank()) {
            throw new IllegalArgumentException("Merchant private key PEM is missing");
        }
        log.info(
                "PayGlocal parsing PRIVATE key: firstLine={}, pemKind={}",
                firstPemLine(pemContent),
                detectPemKind(pemContent));
        byte[] der = decodePem(pemContent);
        try {
            KeyFactory keyFactory = KeyFactory.getInstance("RSA");
            PrivateKey key = keyFactory.generatePrivate(new PKCS8EncodedKeySpec(der));
            log.info("PayGlocal key parsed successfully as PRIVATE");
            return key;
        } catch (Exception e) {
            throw new IllegalArgumentException("Invalid merchant private key PEM", e);
        }
    }

    static String firstPemLine(String pem) {
        if (pem == null || pem.isBlank()) {
            return "(empty)";
        }
        for (String line : pem.split("\n")) {
            String trimmed = line.trim();
            if (!trimmed.isEmpty()) {
                return trimmed;
            }
        }
        return "(empty)";
    }

    static String detectPemKind(String pem) {
        String first = firstPemLine(pem);
        if (first.startsWith(PRIVATE_BEGIN) || first.startsWith(RSA_PRIVATE_BEGIN)) {
            return "PRIVATE";
        }
        if (first.startsWith(PUBLIC_BEGIN)) {
            return "PUBLIC";
        }
        if (first.startsWith(CERTIFICATE_BEGIN)) {
            return "CERTIFICATE";
        }
        return "UNKNOWN";
    }

    private static String toClasspathResourcePath(String location) {
        if (location == null || location.isBlank()) {
            return null;
        }
        String trimmed = location.trim();
        if (!trimmed.regionMatches(true, 0, CLASSPATH_PREFIX, 0, CLASSPATH_PREFIX.length())) {
            return null;
        }
        String resourcePath = trimmed.substring(CLASSPATH_PREFIX.length()).trim();
        if (resourcePath.startsWith("/")) {
            resourcePath = resourcePath.substring(1);
        }
        return resourcePath;
    }

    private static byte[] decodePem(String pem) {
        String normalized = pem.trim().replace("\\n", "\n");
        String base64 = normalized
                .replace(PRIVATE_BEGIN, "")
                .replace(PRIVATE_END, "")
                .replace(RSA_PRIVATE_BEGIN, "")
                .replace("-----END RSA PRIVATE KEY-----", "")
                .replace(PUBLIC_BEGIN, "")
                .replace(PUBLIC_END, "")
                .replaceAll("\\s", "");
        if (base64.isEmpty()) {
            throw new IllegalArgumentException("PEM content is empty after stripping headers");
        }
        return Base64.getDecoder().decode(base64);
    }
}
