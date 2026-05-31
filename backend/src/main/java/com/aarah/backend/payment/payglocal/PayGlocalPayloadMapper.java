package com.aarah.backend.payment.payglocal;

import com.aarah.backend.checkout.entity.CheckoutSession;
import com.aarah.backend.order.entity.Order;
import com.aarah.backend.payment.payglocal.dto.PayGlocalBillingData;
import com.aarah.backend.payment.payglocal.dto.PayGlocalInitiatePayload;
import com.aarah.backend.payment.payglocal.dto.PayGlocalPaymentData;
import com.aarah.backend.user.entity.User;
import org.springframework.stereotype.Component;

import java.math.RoundingMode;

@Component
public class PayGlocalPayloadMapper {

    private static final String CURRENCY_INR = "INR";
    private static final String CALLING_CODE = "+91";

    private final PayGlocalPublicUrlResolver urlResolver;

    public PayGlocalPayloadMapper(PayGlocalPublicUrlResolver urlResolver) {
        this.urlResolver = urlResolver;
    }

    public PayGlocalInitiatePayload toInitiatePayload(CheckoutSession session, User user) {
        PayGlocalInitiatePayload payload = new PayGlocalInitiatePayload();
        payload.setMerchantTxnId(session.getSessionId());

        PayGlocalPaymentData paymentData = new PayGlocalPaymentData();
        paymentData.setTotalAmount(session.getTotalAmount()
                .setScale(2, RoundingMode.HALF_UP)
                .toPlainString());
        paymentData.setTxnCurrency(CURRENCY_INR);

        PayGlocalBillingData billing = new PayGlocalBillingData();
        billing.setEmailId(user.getEmail());
        billing.setCallingCode(CALLING_CODE);
        billing.setPhoneNumber(normalizePhone(session.getShippingPhone()));
        paymentData.setBillingData(billing);

        payload.setPaymentData(paymentData);
        String browserReturn = urlResolver.resolveMerchantBrowserReturnUrl();
        payload.setMerchantCallbackURL(browserReturn);
        urlResolver.logInitiatePayloadUrls(session.getSessionId(), browserReturn);
        return payload;
    }

    public PayGlocalInitiatePayload toInitiatePayload(Order order, User user) {
        PayGlocalInitiatePayload payload = new PayGlocalInitiatePayload();
        payload.setMerchantTxnId(order.getOrderNumber());

        PayGlocalPaymentData paymentData = new PayGlocalPaymentData();
        paymentData.setTotalAmount(order.getTotalAmount()
                .setScale(2, RoundingMode.HALF_UP)
                .toPlainString());
        paymentData.setTxnCurrency(CURRENCY_INR);

        PayGlocalBillingData billing = new PayGlocalBillingData();
        billing.setEmailId(user.getEmail());
        billing.setCallingCode(CALLING_CODE);
        billing.setPhoneNumber(normalizePhone(order.getShippingPhone()));
        paymentData.setBillingData(billing);

        payload.setPaymentData(paymentData);
        String browserReturn = urlResolver.resolveMerchantBrowserReturnUrl();
        payload.setMerchantCallbackURL(browserReturn);
        urlResolver.logInitiatePayloadUrls(order.getOrderNumber(), browserReturn);
        return payload;
    }

    private static String normalizePhone(String phone) {
        if (phone == null) {
            return "";
        }
        String digits = phone.replaceAll("\\D", "");
        if (digits.length() > 10) {
            return digits.substring(digits.length() - 10);
        }
        return digits;
    }
}
