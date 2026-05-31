package com.aarah.backend.payment.payglocal;

import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PayGlocalReturnTokenParserTest {

    @Test
    void parsePayload_decodesMiddleSegment() {
        String json = """
                {"gid":"gl_test","merchantTxnId":"ARH-1011","status":"SENT_FOR_CAPTURE","x-gl-gid":"gl_test"}\
                """;
        String payloadSegment = Base64.getUrlEncoder().withoutPadding()
                .encodeToString(json.getBytes(StandardCharsets.UTF_8));
        String compact = "header." + payloadSegment + ".signature";

        Optional<PayGlocalReturnTokenParser.ReturnTokenPayload> parsed =
                PayGlocalReturnTokenParser.parsePayload(compact);

        assertTrue(parsed.isPresent());
        assertEquals("ARH-1011", parsed.get().merchantTxnId());
        assertEquals("gl_test", parsed.get().effectiveGid());
        assertEquals("SENT_FOR_CAPTURE", parsed.get().status());
        assertTrue(parsed.get().hasSuccessSignal());
    }

    @Test
    void findTokenInQueryParams_isCaseInsensitive() {
        Optional<String> token = PayGlocalReturnTokenParser.findTokenInQueryParams(
                Map.of("X-GL-TOKEN", "a.b.c"));
        assertTrue(token.isPresent());
    }

    @Test
    void parsePayload_rejectsMalformedToken() {
        assertTrue(PayGlocalReturnTokenParser.parsePayload("not-a-jwt").isEmpty());
        assertTrue(PayGlocalReturnTokenParser.parsePayload("a.b").isEmpty());
    }
}
