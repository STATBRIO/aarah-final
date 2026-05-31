package com.aarah.backend.payment.payglocal.dto;

import com.aarah.backend.payment.payglocal.PayGlocalCallbackParser.ParsedCallback;

/**
 * Outcome of PayGlocal callback processing for diagnostics (controller logging).
 */
public class PayGlocalCallbackHandleResult {

    private final ParsedCallback parsed;
    private final boolean duplicateEvent;
    private final boolean transactionFound;
    private final boolean verifyTriggered;
    private final boolean terminalApplied;
    private final String verifyOutcome;

    public PayGlocalCallbackHandleResult(ParsedCallback parsed,
                                         boolean duplicateEvent,
                                         boolean transactionFound,
                                         boolean verifyTriggered,
                                         boolean terminalApplied,
                                         String verifyOutcome) {
        this.parsed = parsed;
        this.duplicateEvent = duplicateEvent;
        this.transactionFound = transactionFound;
        this.verifyTriggered = verifyTriggered;
        this.terminalApplied = terminalApplied;
        this.verifyOutcome = verifyOutcome;
    }

    public ParsedCallback getParsed() {
        return parsed;
    }

    public boolean isDuplicateEvent() {
        return duplicateEvent;
    }

    public boolean isTransactionFound() {
        return transactionFound;
    }

    public boolean isVerifyTriggered() {
        return verifyTriggered;
    }

    public boolean isTerminalApplied() {
        return terminalApplied;
    }

    public String getVerifyOutcome() {
        return verifyOutcome;
    }
}
