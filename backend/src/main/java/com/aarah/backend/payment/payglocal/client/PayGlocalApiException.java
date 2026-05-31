package com.aarah.backend.payment.payglocal.client;

public class PayGlocalApiException extends RuntimeException {

    public PayGlocalApiException(String message) {
        super(message);
    }

    public PayGlocalApiException(String message, Throwable cause) {
        super(message, cause);
    }
}
