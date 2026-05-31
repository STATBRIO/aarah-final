package com.aarah.backend.payment.payglocal;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class PayGlocalPaymentStatusTest {

    @Test
    void sentForCapture_mapsToSuccess() {
        assertEquals(PayGlocalPaymentStatus.SUCCESS, PayGlocalPaymentStatus.classify("Sent For Capture"));
        assertEquals(PayGlocalPaymentStatus.SUCCESS, PayGlocalPaymentStatus.classify("SENT_FOR_CAPTURE"));
    }

    @Test
    void authorizedAndCaptured_mapToSuccess() {
        assertEquals(PayGlocalPaymentStatus.SUCCESS, PayGlocalPaymentStatus.classify("AUTHORIZED"));
        assertEquals(PayGlocalPaymentStatus.SUCCESS, PayGlocalPaymentStatus.classify("CAPTURED"));
        assertEquals(PayGlocalPaymentStatus.SUCCESS, PayGlocalPaymentStatus.classify("PENDING SETTLEMENT"));
    }

    @Test
    void gl201001_withUnknownStatus_mapsToSuccess() {
        assertEquals(
                PayGlocalPaymentStatus.SUCCESS,
                PayGlocalPaymentStatus.classify("Some New Status", "GL-201-001"));
    }

    @Test
    void unauthorized_mapsToFailure() {
        assertEquals(PayGlocalPaymentStatus.FAILURE, PayGlocalPaymentStatus.classify("UNAUTHORIZED"));
    }
}
