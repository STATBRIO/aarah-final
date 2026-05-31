package com.aarah.backend.checkout.service;

import com.aarah.backend.checkout.entity.CheckoutSession;
import com.aarah.backend.checkout.entity.CheckoutSessionItem;
import com.aarah.backend.checkout.enums.CheckoutSessionStatus;
import com.aarah.backend.checkout.repository.CheckoutSessionItemRepository;
import com.aarah.backend.checkout.repository.CheckoutSessionRepository;
import com.aarah.backend.discount.repository.DiscountRepository;
import com.aarah.backend.discount.service.DiscountPerUserLimitService;
import com.aarah.backend.order.entity.Order;
import com.aarah.backend.order.entity.OrderItem;
import com.aarah.backend.order.enums.OrderStatus;
import com.aarah.backend.order.enums.PaymentStatus;
import com.aarah.backend.order.repository.OrderItemRepository;
import com.aarah.backend.order.repository.OrderRepository;
import com.aarah.backend.order.service.OrderNumberGeneratorService;
import com.aarah.backend.order.service.OrderService;
import com.aarah.backend.product.entity.Product;
import com.aarah.backend.product.entity.ProductSize;
import com.aarah.backend.product.repository.ProductRepository;
import com.aarah.backend.product.repository.ProductSizeRepository;
import com.aarah.backend.user.entity.User;
import com.aarah.backend.user.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Creates a paid order from a completed checkout session (stock decremented here).
 */
@Service
public class OrderFulfillmentService {

    private static final Logger log = LoggerFactory.getLogger(OrderFulfillmentService.class);

    private final CheckoutSessionRepository checkoutSessionRepository;
    private final CheckoutSessionItemRepository checkoutSessionItemRepository;
    private final OrderRepository orderRepository;
    private final OrderItemRepository orderItemRepository;
    private final ProductSizeRepository productSizeRepository;
    private final ProductRepository productRepository;
    private final UserRepository userRepository;
    private final OrderService orderService;
    private final OrderNumberGeneratorService orderNumberGeneratorService;
    private final DiscountRepository discountRepository;
    private final DiscountPerUserLimitService discountPerUserLimitService;

    public OrderFulfillmentService(CheckoutSessionRepository checkoutSessionRepository,
                                   CheckoutSessionItemRepository checkoutSessionItemRepository,
                                   OrderRepository orderRepository,
                                   OrderItemRepository orderItemRepository,
                                   ProductSizeRepository productSizeRepository,
                                   ProductRepository productRepository,
                                   UserRepository userRepository,
                                   OrderService orderService,
                                   OrderNumberGeneratorService orderNumberGeneratorService,
                                   DiscountRepository discountRepository,
                                   DiscountPerUserLimitService discountPerUserLimitService) {
        this.checkoutSessionRepository = checkoutSessionRepository;
        this.checkoutSessionItemRepository = checkoutSessionItemRepository;
        this.orderRepository = orderRepository;
        this.orderItemRepository = orderItemRepository;
        this.productSizeRepository = productSizeRepository;
        this.productRepository = productRepository;
        this.userRepository = userRepository;
        this.orderService = orderService;
        this.orderNumberGeneratorService = orderNumberGeneratorService;
        this.discountRepository = discountRepository;
        this.discountPerUserLimitService = discountPerUserLimitService;
    }

    /**
     * Idempotent: if session already fulfilled, returns existing order.
     */
    @Transactional
    public Order fulfillCheckoutSession(String sessionId, String gatewayTransactionId) {
        CheckoutSession session = checkoutSessionRepository.findBySessionId(sessionId.trim())
                .orElseThrow(() -> new IllegalArgumentException("Checkout session not found: " + sessionId));

        if (session.getStatus() == CheckoutSessionStatus.COMPLETED && session.getFulfilledOrderId() != null) {
            return orderRepository.findById(session.getFulfilledOrderId())
                    .orElseThrow(() -> new IllegalStateException("Fulfilled order missing for session " + sessionId));
        }

        List<CheckoutSessionItem> sessionItems = checkoutSessionItemRepository.findByCheckoutSessionId(session.getId());
        if (sessionItems.isEmpty()) {
            throw new IllegalStateException("Checkout session has no items: " + sessionId);
        }

        for (CheckoutSessionItem si : sessionItems) {
            ProductSize ps = productSizeRepository.findById(si.getProductSizeId())
                    .orElseThrow(() -> new IllegalStateException("Variant not found: " + si.getProductSizeId()));
            int next = ps.getStock() - si.getQuantity();
            if (next < 0) {
                throw new IllegalStateException("Insufficient stock for variant " + ps.getId());
            }
            ps.setStock(next);
            productSizeRepository.save(ps);
        }

        User user = userRepository.findById(session.getUserId())
                .orElseThrow(() -> new IllegalStateException("User not found for session"));

        if (session.getAppliedDiscountId() != null) {
            discountRepository.findById(session.getAppliedDiscountId()).ifPresent(discount ->
                    discountPerUserLimitService.reserveCustomerUsage(discount, user));
        }

        LocalDateTime now = LocalDateTime.now();
        Order order = new Order();
        order.setUser(user);
        order.setOrderNumber(orderNumberGeneratorService.generateOrderNumber());
        order.setStatus(OrderStatus.PENDING);
        order.setPaymentStatus(PaymentStatus.PENDING);
        order.setCreatedAt(now);
        order.setUpdatedAt(now);
        order.setMerchandiseTotal(session.getMerchandiseTotal());
        order.setShippingAmount(session.getShippingAmount());
        order.setTotalAmount(session.getTotalAmount());
        order.setAppliedDiscountId(session.getAppliedDiscountId());
        order.setCartFingerprint(session.getCartFingerprint());
        order.setIdempotencyKey(session.getIdempotencyKey());
        order.setCheckoutSessionId(session.getSessionId());
        order.setShippingFirstName(session.getShippingFirstName());
        order.setShippingLastName(session.getShippingLastName());
        order.setShippingPhone(session.getShippingPhone());
        order.setShippingAddressLine1(session.getShippingAddressLine1());
        order.setShippingAddressLine2(session.getShippingAddressLine2());
        order.setShippingCity(session.getShippingCity());
        order.setShippingState(session.getShippingState());
        order.setShippingPostalCode(session.getShippingPostalCode());
        order.setShippingCountry(session.getShippingCountry());

        Order savedOrder = orderRepository.save(order);

        for (CheckoutSessionItem si : sessionItems) {
            Product product = productRepository.getReferenceById(si.getProductId());
            OrderItem orderItem = new OrderItem();
            orderItem.setOrder(savedOrder);
            orderItem.setProduct(product);
            orderItem.setProductSize(productSizeRepository.getReferenceById(si.getProductSizeId()));
            orderItem.setProductName(si.getProductName());
            orderItem.setSize(si.getSize());
            orderItem.setColor(si.getColor());
            orderItem.setQuantity(si.getQuantity());
            orderItem.setPrice(si.getUnitPrice());
            orderItem.setSubtotal(si.getLineSubtotal());
            orderItemRepository.save(orderItem);
        }

        orderService.markOrderConfirmedAfterPayment(savedOrder);

        session.setStatus(CheckoutSessionStatus.COMPLETED);
        session.setFulfilledOrderId(savedOrder.getId());
        session.setUpdatedAt(now);
        checkoutSessionRepository.save(session);

        log.info(
                "Fulfilled checkout session sessionId={} orderNumber={} gid={}",
                sessionId,
                savedOrder.getOrderNumber(),
                gatewayTransactionId);
        return savedOrder;
    }

}
