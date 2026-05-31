package com.aarah.backend.payment.payglocal.crypto;

import com.aarah.backend.payment.payglocal.logging.PayGlocalJoseMetadata;
import com.aarah.backend.payment.payglocal.logging.PayGlocalStructuredLog;

import java.security.MessageDigest;
import java.util.Base64;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * JOSE/kid diagnostics routed through structured PayGlocal logging (no secrets).
 */
final class PayGlocalCryptoDiagnostics {

    private static final Pattern CLASSPATH_KEY_FILE =
            Pattern.compile("keys/[kK][iI]d-([^_]+)(?:_[^/]+)?\\.pem");

    private PayGlocalCryptoDiagnostics() {
    }

    static void logKidConsistency(
            String configuredPublicKeyId,
            String configuredPrivateKeyId,
            String payglocalPublicKeyPath,
            String merchantPrivateKeyPath) {
        String publicKidFromFile = kidFromClasspathPath(payglocalPublicKeyPath);
        String privateKidFromFile = kidFromClasspathPath(merchantPrivateKeyPath);

        Map<String, Object> publicKid = PayGlocalStructuredLog.fields();
        publicKid.put("operation", "kid-consistency-public");
        publicKid.put("configuredPublicKeyId", configuredPublicKeyId);
        publicKid.put("filenameKid", publicKidFromFile);
        publicKid.put("match", idsMatch(configuredPublicKeyId, publicKidFromFile));
        PayGlocalStructuredLog.request(publicKid);

        Map<String, Object> privateKid = PayGlocalStructuredLog.fields();
        privateKid.put("operation", "kid-consistency-private");
        privateKid.put("configuredPrivateKeyId", configuredPrivateKeyId);
        privateKid.put("filenameKid", privateKidFromFile);
        privateKid.put("match", idsMatch(configuredPrivateKeyId, privateKidFromFile));
        PayGlocalStructuredLog.request(privateKid);

        if (!idsMatch(configuredPublicKeyId, publicKidFromFile)) {
            PayGlocalStructuredLog.error(
                    "PayGlocal kid MISMATCH (public)",
                    Map.of("configuredPublicKeyId", configuredPublicKeyId, "filenameKid", publicKidFromFile));
            logCharacterDiff(configuredPublicKeyId, publicKidFromFile);
        }
        if (!idsMatch(configuredPrivateKeyId, privateKidFromFile)) {
            PayGlocalStructuredLog.error(
                    "PayGlocal kid MISMATCH (private)",
                    Map.of("configuredPrivateKeyId", configuredPrivateKeyId, "filenameKid", privateKidFromFile));
            logCharacterDiff(configuredPrivateKeyId, privateKidFromFile);
        }
    }

    static void logJweHeaderBeforeEncrypt(Map<String, Object> jweHeaderMeta) {
        Map<String, Object> fields = PayGlocalStructuredLog.fields();
        fields.put("operation", "jwe-header-pre-encrypt");
        fields.putAll(jweHeaderMeta);
        PayGlocalStructuredLog.request(fields);
    }

    static void logJwsHeaderBeforeSign(Map<String, Object> jwsHeaderMeta) {
        Map<String, Object> fields = PayGlocalStructuredLog.fields();
        fields.put("operation", "jws-header-pre-sign");
        fields.putAll(jwsHeaderMeta);
        PayGlocalStructuredLog.request(fields);
    }

    static void logSigningContract(String jweCompact, String digestAlgorithm) {
        boolean looksLikeJwe = jweCompact != null && jweCompact.split("\\.", -1).length == 5;
        Map<String, Object> fields = PayGlocalStructuredLog.fields();
        fields.put("operation", "jws-signing-contract");
        fields.put("inputIsJweCompact", looksLikeJwe);
        fields.put("jwsPayloadIsDigestClaims", true);
        fields.put("digestAlgorithm", digestAlgorithm);
        if (jweCompact != null && looksLikeJwe) {
            try {
                MessageDigest md = MessageDigest.getInstance(digestAlgorithm);
                byte[] digest = md.digest(jweCompact.getBytes());
                fields.put("sha256Length", digest.length);
                fields.put("base64DigestLength", Base64.getEncoder().encodeToString(digest).length());
            } catch (Exception e) {
                fields.put("digestPreviewError", e.getMessage());
            }
        }
        PayGlocalStructuredLog.request(fields);
    }

    static void logParsedJoseTokens(String jweCompact, String jwsCompact) {
        Map<String, Object> fields = PayGlocalStructuredLog.fields();
        fields.put("operation", "jose-parsed-metadata");
        if (jweCompact != null) {
            fields.putAll(PayGlocalJoseMetadata.fromJweCompact(jweCompact));
        }
        if (jwsCompact != null) {
            fields.putAll(PayGlocalJoseMetadata.fromJwsCompact(jwsCompact));
        }
        PayGlocalStructuredLog.request(fields);
    }

    private static String kidFromClasspathPath(String path) {
        if (path == null || path.isBlank()) {
            return null;
        }
        Matcher m = CLASSPATH_KEY_FILE.matcher(path.replace('\\', '/'));
        if (!m.find()) {
            return null;
        }
        return "kid-" + m.group(1);
    }

    private static boolean idsMatch(String configured, String fromFilename) {
        if (configured == null || fromFilename == null) {
            return configured == null && fromFilename == null;
        }
        return normalizeKid(configured).equals(normalizeKid(fromFilename));
    }

    private static String normalizeKid(String kid) {
        if (kid == null) {
            return "";
        }
        String k = kid.trim();
        if (k.regionMatches(true, 0, "kId-", 0, 4)) {
            return "kid-" + k.substring(4);
        }
        if (k.regionMatches(true, 0, "kid-", 0, 4)) {
            return "kid-" + k.substring(4);
        }
        return k.toLowerCase(Locale.ROOT);
    }

    private static void logCharacterDiff(String a, String b) {
        if (a == null || b == null) {
            return;
        }
        String na = normalizeKid(a);
        String nb = normalizeKid(b);
        int len = Math.max(na.length(), nb.length());
        StringBuilder diff = new StringBuilder();
        for (int i = 0; i < len; i++) {
            char ca = i < na.length() ? na.charAt(i) : '-';
            char cb = i < nb.length() ? nb.charAt(i) : '-';
            if (ca != cb) {
                diff.append(String.format("pos%d:'%c'(U+%04X)vs'%c'(U+%04X); ",
                        i, ca, (int) ca, cb, (int) cb));
            }
        }
        if (!diff.isEmpty()) {
            PayGlocalStructuredLog.error(
                    "PayGlocal kid character diff",
                    Map.of("diff", diff.toString()));
        }
    }
}
