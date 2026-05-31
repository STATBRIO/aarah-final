package com.aarah.backend.payment.payglocal.dto;

import org.springframework.http.HttpHeaders;

/**
 * Raw PayGlocal initiate HTTP result for persistence and validation.
 */
public class PayGlocalInitiateCallResult {

    private final PayGlocalInitiateResponse response;
    private final String rawBody;
    private final int httpStatus;
    private final HttpHeaders responseHeaders;
    private final String authMode;

    public PayGlocalInitiateCallResult(PayGlocalInitiateResponse response,
                                         String rawBody,
                                         int httpStatus,
                                         HttpHeaders responseHeaders,
                                         String authMode) {
        this.response = response;
        this.rawBody = rawBody;
        this.httpStatus = httpStatus;
        this.responseHeaders = responseHeaders;
        this.authMode = authMode;
    }

    public PayGlocalInitiateResponse getResponse() {
        return response;
    }

    public String getRawBody() {
        return rawBody;
    }

    public int getHttpStatus() {
        return httpStatus;
    }

    public HttpHeaders getResponseHeaders() {
        return responseHeaders;
    }

    public String getAuthMode() {
        return authMode;
    }
}
