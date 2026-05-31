package com.aarah.backend.payment.service;

import com.aarah.backend.cart.entity.Cart;
import com.aarah.backend.cart.repository.CartItemRepository;
import com.aarah.backend.cart.repository.CartRepository;
import com.aarah.backend.checkout.config.CheckoutProperties;
import com.aarah.backend.checkout.entity.CheckoutSession;
import com.aarah.backend.checkout.service.CheckoutSessionService;
import com.aarah.backend.exception.BadRequestException;
import com.aarah.backend.exception.ResourceNotFoundException;
import com.aarah.backend.order.entity.Order;
import com.aarah.backend.order.enums.PaymentStatus;
import com.aarah.backend.order.repository.OrderRepository;
import com.aarah.backend.order.service.OrderService;
import com.aarah.backend.payment.dto.PaymentCreateOrderRequest;
import com.aarah.backend.payment.dto.PaymentInitiateRequest;
import com.aarah.backend.payment.dto.PaymentResponse;
import com.aarah.backend.payment.dto.PaymentReturnForensicsRequest;
import com.aarah.backend.payment.dto.PaymentReturnForensicsResponse;
import com.aarah.backend.payment.dto.PaymentVerifyRequest;
import com.aarah.backend.payment.dto.PaymentSetupDiagnosticsResponse;
import com.aarah.backend.payment.payglocal.logging.PayGlocalReconcileForensics;
import com.aarah.backend.payment.payglocal.service.PayGlocalGatewayService;
import com.aarah.backend.payment.payglocal.service.PayGlocalPaymentService;
import com.aarah.backend.payment.payglocal.service.PayGlocalReturnForensicsService;
import com.aarah.backend.user.entity.User;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Payment orchestration: PayGlocal initiate, webhook confirmation, legacy verify.
 */
@Service
public class PaymentService {

    private static final Logger log = LoggerFactory.getLogger(PaymentService.class);

    private final OrderRepository orderRepository;
    private final CartRepository cartRepository;
    private final CartItemRepository cartItemRepository;
    private final OrderService orderService;
    private final PayGlocalPaymentService payGlocalPaymentService;
    private final CheckoutSessionService checkoutSessionService;
    private final PayGlocalGatewayService payGlocalGatewayService;
    private final PayGlocalReturnForensicsService payGlocalReturnForensicsService;
    private final CheckoutProperties checkoutProperties;

    public PaymentService(OrderRepository orderRepository,
                          CartRepository cartRepository,
                          CartItemRepository cartItemRepository,
                          OrderService orderService,
                          PayGlocalPaymentService payGlocalPaymentService,
                          CheckoutSessionService checkoutSessionService,
                          PayGlocalGatewayService payGlocalGatewayService,
                          PayGlocalReturnForensicsService payGlocalReturnForensicsService,
                          CheckoutProperties checkoutProperties) {
        this.orderRepository = orderRepository;
        this.cartRepository = cartRepository;
        this.cartItemRepository = cartItemRepository;
        this.orderService = orderService;
        this.payGlocalPaymentService = payGlocalPaymentService;
        this.checkoutSessionService = checkoutSessionService;
        this.payGlocalGatewayService = payGlocalGatewayService;
        this.payGlocalReturnForensicsService = payGlocalReturnForensicsService;
        this.checkoutProperties = checkoutProperties;
    }

    public PaymentResponse createOrder(PaymentCreateOrderRequest request, User user) {
        return initiatePayment(toLegacy(request), user);
    }

    public PaymentResponse initiatePayment(PaymentInitiateRequest request, User user) {
        if (request.getCheckoutSessionId() != null && !request.getCheckoutSessionId().isBlank()) {
            return initiateForCheckoutSession(request.getCheckoutSessionId().trim(), user);
        }
        if (request.getOrderNumber() != null && request.getOrderNumber().trim().startsWith("CS-")) {
            return initiateForCheckoutSession(request.getOrderNumber().trim(), user);
        }

        if (request.getOrderNumber() == null || request.getOrderNumber().isBlank()) {
            throw new BadRequestException("orderNumber or checkoutSessionId is required");
        }

        Order order = orderRepository.findByOrderNumber(request.getOrderNumber().trim())
                .orElseThrow(() -> new ResourceNotFoundException("Order not found"));

        if (!order.getUser().getId().equals(user.getId())) {
            throw new BadRequestException("Access denied for this order");
        }

        if (order.getPaymentStatus() == PaymentStatus.SUCCESS) {
            throw new BadRequestException("Payment already completed");
        }

        log.info("Payment initiate (legacy order) orderNumber={} userId={}", order.getOrderNumber(), user.getId());
        return payGlocalPaymentService.initiate(order, user);
    }

    private PaymentResponse initiateForCheckoutSession(String sessionId, User user) {
        CheckoutSession session = checkoutSessionService.requireActiveSession(sessionId, user);
        log.info("Payment initiate (checkout session) sessionId={} userId={}", sessionId, user.getId());
        return payGlocalPaymentService.initiateCheckoutSession(session, user);
    }

    /**
     * Read-only status for return-page polling. Confirmation is backend-driven (callback + Status API).
     */
    public PaymentResponse getPaymentStatus(String reference, User user) {
        if (reference == null || reference.isBlank()) {
            throw new BadRequestException("reference is required");
        }
        String txnId = reference.trim();
        log.info("Payment status poll reference={} userId={} (must match payment_transactions.merchant_txn_id)", txnId, user.getId());

        if (txnId.startsWith("CS-")) {
            CheckoutSession session = checkoutSessionService.requireOwnedSession(txnId, user);
            PaymentResponse response = new PaymentResponse();
            response.setCheckoutSessionId(session.getSessionId());
            if (session.getFulfilledOrderId() != null) {
                Order order = orderRepository.findById(session.getFulfilledOrderId())
                        .orElseThrow(() -> new ResourceNotFoundException("Order not found"));
                response.setOrderNumber(order.getOrderNumber());
                response.setPaymentStatus(order.getPaymentStatus().name());
            } else {
                response.setPaymentStatus(
                        session.getStatus() == com.aarah.backend.checkout.enums.CheckoutSessionStatus.COMPLETED
                                ? PaymentStatus.SUCCESS.name()
                                : PaymentStatus.PENDING.name());
            }
            return response;
        }

        Order order = orderRepository.findByOrderNumber(txnId)
                .orElseThrow(() -> new ResourceNotFoundException("Order not found"));
        if (!order.getUser().getId().equals(user.getId())) {
            throw new BadRequestException("Access denied for this order");
        }
        PaymentResponse response = new PaymentResponse();
        response.setOrderNumber(order.getOrderNumber());
        response.setPaymentStatus(order.getPaymentStatus().name());
        log.debug(
                "Payment status poll result reference={} orderNumber={} paymentStatus={}",
                txnId,
                order.getOrderNumber(),
                response.getPaymentStatus());
        return response;
    }

    /** Legacy POST verify — read-only; does not confirm payment without gateway verification. */
    public PaymentResponse verifyPayment(PaymentVerifyRequest request, User user) {
        return getPaymentStatus(request.getOrderNumber(), user);
    }

    /**
     * Triggers a single Status API reconciliation for the authenticated user's pending payment.
     */
    public PaymentResponse reconcilePayment(String reference, User user) {
        if (reference == null || reference.isBlank()) {
            throw new BadRequestException("reference is required");
        }
        String txnId = reference.trim();
        if (txnId.startsWith("CS-")) {
            checkoutSessionService.requireOwnedSession(txnId, user);
        } else {
            Order order = orderRepository.findByOrderNumber(txnId)
                    .orElseThrow(() -> new ResourceNotFoundException("Order not found"));
            if (!order.getUser().getId().equals(user.getId())) {
                throw new BadRequestException("Access denied for this order");
            }
        }
        log.info(
                "Payment reconcile requested reference={} userId={} source=api "
                        + "(lookup key=merchant_txn_id / orderNumber / checkout sessionId)",
                txnId,
                user.getId());
        boolean healed = payGlocalGatewayService.reconcileByMerchantReference(txnId);
        log.info("Payment reconcile finished reference={} merchantTxnId={} terminalApplied={}", txnId, txnId, healed);
        PaymentResponse response = getPaymentStatus(txnId, user);
        PayGlocalReconcileForensics.logFrontendReconcileResponse(
                txnId, response.getPaymentStatus(), healed);
        return response;
    }

    public PaymentSetupDiagnosticsResponse getSetupDiagnostics() {
        return payGlocalPaymentService.setupSnapshot();
    }

    public PaymentReturnForensicsResponse recordReturnForensics(PaymentReturnForensicsRequest request, User user) {
        log.info("Payment return forensics reference={} userId={}", request.getReference(), user.getId());
        return payGlocalReturnForensicsService.recordAndVerify(request, user);
    }

    private static PaymentInitiateRequest toLegacy(PaymentCreateOrderRequest request) {
        PaymentInitiateRequest r = new PaymentInitiateRequest();
        r.setOrderNumber(request.getOrderNumber());
        r.setCheckoutSessionId(request.getCheckoutSessionId());
        return r;
    }
}
