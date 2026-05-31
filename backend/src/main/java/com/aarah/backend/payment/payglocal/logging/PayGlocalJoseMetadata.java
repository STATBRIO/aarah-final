package com.aarah.backend.payment.payglocal.logging;

import com.nimbusds.jose.JWEObject;
import com.nimbusds.jose.JWSObject;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Safe JWT/JWE metadata for structured logs (no ciphertext or private key material).
 */
public final class PayGlocalJoseMetadata {

    private PayGlocalJoseMetadata() {
    }

    public static Map<String, Object> fromJweHeader(Map<String, Object> headerJson) {
        Map<String, Object> meta = new LinkedHashMap<>();
        if (headerJson == null) {
            return meta;
        }
        meta.put("jweAlg", headerJson.get("alg"));
        meta.put("jweEnc", headerJson.get("enc"));
        meta.put("jweKid", headerJson.get("kid"));
        meta.put("jweTyp", headerJson.get("typ"));
        meta.put("jweIat", headerJson.get("iat"));
        meta.put("jweExp", headerJson.get("exp"));
        meta.put("jweIssuedBy", headerJson.get("issued-by"));
        return meta;
    }

    public static Map<String, Object> fromJwsHeader(Map<String, Object> headerJson) {
        Map<String, Object> meta = new LinkedHashMap<>();
        if (headerJson == null) {
            return meta;
        }
        meta.put("jwsAlg", headerJson.get("alg"));
        meta.put("jwsKid", headerJson.get("kid"));
        meta.put("jwsTyp", headerJson.get("typ"));
        meta.put("jwsMerchantId", headerJson.get("x-gl-merchantId"));
        meta.put("jwsEnc", headerJson.get("x-gl-enc"));
        meta.put("jwsIsDigested", headerJson.get("is-digested"));
        meta.put("jwsIssuedBy", headerJson.get("issued-by"));
        return meta;
    }

    public static Map<String, Object> fromJweCompact(String jweCompact) {
        Map<String, Object> meta = new LinkedHashMap<>();
        meta.put("jweCompact", PayGlocalLogMasker.maskJoseCompact(jweCompact));
        if (jweCompact == null || jweCompact.isBlank()) {
            return meta;
        }
        try {
            JWEObject jwe = JWEObject.parse(jweCompact);
            meta.put("jweAlg", jwe.getHeader().getAlgorithm());
            meta.put("jweEnc", jwe.getHeader().getEncryptionMethod());
            meta.put("jweKid", jwe.getHeader().getKeyID());
            meta.put("jweTyp", jwe.getHeader().getType());
        } catch (Exception ex) {
            meta.put("jweParseError", ex.getMessage());
        }
        return meta;
    }

    public static Map<String, Object> fromJwsCompact(String jwsCompact) {
        Map<String, Object> meta = new LinkedHashMap<>();
        meta.put("jwsCompact", PayGlocalLogMasker.maskJoseCompact(jwsCompact));
        if (jwsCompact == null || jwsCompact.isBlank()) {
            return meta;
        }
        try {
            JWSObject jws = JWSObject.parse(jwsCompact);
            meta.put("jwsAlg", jws.getHeader().getAlgorithm());
            meta.put("jwsKid", jws.getHeader().getKeyID());
            meta.put("jwsTyp", jws.getHeader().getType());
            var claims = jws.getPayload().toJSONObject();
            meta.put("jwsHasDigest", claims.containsKey("digest"));
            meta.put("jwsDigestAlgorithm", claims.get("digestAlgorithm"));
        } catch (Exception ex) {
            meta.put("jwsParseError", ex.getMessage());
        }
        return meta;
    }
}
