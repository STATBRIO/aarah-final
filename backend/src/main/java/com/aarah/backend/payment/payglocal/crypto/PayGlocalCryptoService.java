package com.aarah.backend.payment.payglocal.crypto;

import com.aarah.backend.payment.payglocal.config.PayGlocalProperties;
import com.aarah.backend.payment.payglocal.logging.PayGlocalJoseMetadata;
import com.aarah.backend.payment.payglocal.logging.PayGlocalLogMasker;
import com.aarah.backend.payment.payglocal.logging.PayGlocalStructuredLog;
import com.nimbusds.jose.EncryptionMethod;
import com.nimbusds.jose.JWEAlgorithm;
import com.nimbusds.jose.JWEHeader;
import com.nimbusds.jose.JWEObject;
import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.JWSObject;
import com.nimbusds.jose.JWSSigner;
import com.nimbusds.jose.Payload;
import com.nimbusds.jose.crypto.RSAEncrypter;
import com.nimbusds.jose.crypto.RSASSASigner;
import org.springframework.stereotype.Service;

import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;
import java.security.MessageDigest;
import java.security.PrivateKey;
import java.security.PublicKey;
import java.security.interfaces.RSAPublicKey;
import java.time.Instant;
import java.util.Base64;
import java.util.HashMap;
import java.util.Map;

/**
 * JWE/JWS token generation per PayGlocal Java reference SDK.
 */
@Service
public class PayGlocalCryptoService {

    private static final JWEAlgorithm JWE_ALGORITHM = JWEAlgorithm.RSA_OAEP_256;
    private static final EncryptionMethod JWE_ENCRYPTION_METHOD = EncryptionMethod.A128CBC_HS256;
    private static final JWSAlgorithm JWS_ALGORITHM = JWSAlgorithm.RS256;
    private static final String DIGEST_ALGORITHM = "SHA-256";
    private static final long TOKEN_EXPIRY_MS = 300_000L;

    private final PayGlocalProperties properties;
    private PublicKey payglocalPublicKey;
    private PrivateKey merchantPrivateKey;

    public PayGlocalCryptoService(PayGlocalProperties properties) {
        this.properties = properties;
    }

    private synchronized void ensureKeysLoaded() {
        if (payglocalPublicKey != null && merchantPrivateKey != null) {
            return;
        }
        String merchantKeySource = PemKeyLoader.describeKeySource(
                properties.getMerchantPrivateKeyPath(),
                properties.getMerchantPrivateKeyPem());
        String payglocalKeySource = PemKeyLoader.describeKeySource(
                properties.getPayglocalPublicKeyPath(),
                properties.getPayglocalPublicKeyPem());

        Map<String, Object> startup = PayGlocalStructuredLog.fields();
        startup.put("operation", "crypto-startup");
        startup.put("merchantId", properties.getMerchantId());
        startup.put("publicKeyId", properties.getPublicKeyId());
        startup.put("privateKeyId", properties.getPrivateKeyId());
        startup.put("merchantPrivateKeySource", PayGlocalLogMasker.maskPemReference(merchantKeySource));
        startup.put("payglocalPublicKeySource", PayGlocalLogMasker.maskPemReference(payglocalKeySource));
        if (merchantKeySource.regionMatches(true, 0, "classpath:", 0, "classpath:".length())) {
            startup.put("merchantPrivateClasspathExists", PemKeyLoader.classpathResourceExists(merchantKeySource));
        }
        if (payglocalKeySource.regionMatches(true, 0, "classpath:", 0, "classpath:".length())) {
            startup.put("payglocalPublicClasspathExists", PemKeyLoader.classpathResourceExists(payglocalKeySource));
        }
        PayGlocalStructuredLog.request(startup);

        String payglocalPublicPem = PemKeyLoader.resolvePemContent(
                properties.getPayglocalPublicKeyPath(),
                properties.getPayglocalPublicKeyPem());
        String merchantPrivatePem = PemKeyLoader.resolvePemContent(
                properties.getMerchantPrivateKeyPath(),
                properties.getMerchantPrivateKeyPem());
        PayGlocalCryptoDiagnostics.logKidConsistency(
                properties.getPublicKeyId(),
                properties.getPrivateKeyId(),
                properties.getPayglocalPublicKeyPath(),
                properties.getMerchantPrivateKeyPath());

        this.payglocalPublicKey = PemKeyLoader.loadPublicKey(payglocalPublicPem);
        this.merchantPrivateKey = PemKeyLoader.loadPrivateKey(merchantPrivatePem);

        Map<String, Object> loaded = PayGlocalStructuredLog.fields();
        loaded.put("operation", "crypto-keys-loaded");
        loaded.put("jweKeyRole", "payglocal-public");
        loaded.put("jwsKeyRole", "merchant-private");
        loaded.put("payglocalPublicKeySource", PayGlocalLogMasker.maskPemReference(payglocalKeySource));
        loaded.put("merchantPrivateKeySource", PayGlocalLogMasker.maskPemReference(merchantKeySource));
        PayGlocalStructuredLog.request(loaded);
    }

    /**
     * Encrypts stringified JSON initiate payload (JWE).
     */
    public String encryptPayload(String jsonPayload) {
        ensureKeysLoaded();
        if (payglocalPublicKey == null) {
            throw new IllegalStateException("PayGlocal public key is not configured");
        }
        RSAPublicKey rsaPublicKey = (RSAPublicKey) payglocalPublicKey;
        JWEHeader header = new JWEHeader.Builder(JWE_ALGORITHM, JWE_ENCRYPTION_METHOD)
                .keyID(properties.getPublicKeyId())
                .customParam("iat", String.valueOf(Instant.now().toEpochMilli()))
                .customParam("exp", TOKEN_EXPIRY_MS)
                .customParam("issued-by", properties.getMerchantId())
                .build();
        Map<String, Object> jweHeaderMeta = PayGlocalJoseMetadata.fromJweHeader(header.toJSONObject());
        PayGlocalCryptoDiagnostics.logJweHeaderBeforeEncrypt(jweHeaderMeta);

        JWEObject jweObject = new JWEObject(header, new Payload(jsonPayload));
        try {
            KeyGenerator keyGenerator = KeyGenerator.getInstance("AES");
            keyGenerator.init(JWE_ENCRYPTION_METHOD.cekBitLength());
            SecretKey cek = keyGenerator.generateKey();
            jweObject.encrypt(new RSAEncrypter(rsaPublicKey, cek));
        } catch (Exception e) {
            PayGlocalStructuredLog.error("Failed to create PayGlocal JWE token", e, jweHeaderMeta);
            throw new IllegalStateException("Failed to create PayGlocal JWE token", e);
        }
        String jweCompact = jweObject.serialize();
        PayGlocalCryptoDiagnostics.logParsedJoseTokens(jweCompact, null);
        return jweCompact;
    }

    /**
     * Signs external token for {@code x-gl-token-external} (digest of JWE body).
     */
    public String signExternalToken(String payloadToSign) {
        ensureKeysLoaded();
        if (merchantPrivateKey == null) {
            throw new IllegalStateException("Merchant private key is not configured");
        }
        try {
            PayGlocalCryptoDiagnostics.logSigningContract(payloadToSign, DIGEST_ALGORITHM);

            MessageDigest digest = MessageDigest.getInstance(DIGEST_ALGORITHM);
            byte[] digestBytes = digest.digest(payloadToSign.getBytes());
            String base64Digest = Base64.getEncoder().encodeToString(digestBytes);

            JWSHeader header = new JWSHeader.Builder(JWS_ALGORITHM)
                    .keyID(properties.getPrivateKeyId())
                    .customParam("x-gl-merchantId", properties.getMerchantId())
                    .customParam("x-gl-enc", "true")
                    .customParam("issued-by", properties.getMerchantId())
                    .customParam("is-digested", "true")
                    .build();
            PayGlocalCryptoDiagnostics.logJwsHeaderBeforeSign(PayGlocalJoseMetadata.fromJwsHeader(header.toJSONObject()));

            Map<String, Object> claims = new HashMap<>();
            claims.put("digest", base64Digest);
            claims.put("digestAlgorithm", DIGEST_ALGORITHM);
            claims.put("iat", String.valueOf(Instant.now().toEpochMilli()));
            claims.put("exp", TOKEN_EXPIRY_MS);

            JWSSigner signer = new RSASSASigner(merchantPrivateKey);
            JWSObject jwsObject = new JWSObject(header, new Payload(claims));
            jwsObject.sign(signer);
            String jwsCompact = jwsObject.serialize();
            PayGlocalCryptoDiagnostics.logParsedJoseTokens(payloadToSign, jwsCompact);
            return jwsCompact;
        } catch (Exception e) {
            PayGlocalStructuredLog.error("Failed to create PayGlocal JWS token", e, Map.of("digestAlgorithm", DIGEST_ALGORITHM));
            throw new IllegalStateException("Failed to create PayGlocal JWS token", e);
        }
    }

}
