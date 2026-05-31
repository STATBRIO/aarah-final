package com.aarah.backend.checkout.service;

import com.aarah.backend.address.entity.Address;
import com.aarah.backend.address.repository.AddressRepository;
import com.aarah.backend.cart.entity.Cart;
import com.aarah.backend.cart.entity.CartItem;
import com.aarah.backend.cart.repository.CartItemRepository;
import com.aarah.backend.cart.repository.CartRepository;
import com.aarah.backend.checkout.config.CheckoutProperties;
import com.aarah.backend.checkout.dto.CheckoutSessionRequest;
import com.aarah.backend.checkout.dto.CheckoutSessionResponse;
import com.aarah.backend.checkout.entity.CheckoutSession;
import com.aarah.backend.checkout.entity.CheckoutSessionItem;
import com.aarah.backend.checkout.enums.CheckoutSessionStatus;
import com.aarah.backend.checkout.repository.CheckoutSessionItemRepository;
import com.aarah.backend.checkout.repository.CheckoutSessionRepository;
import com.aarah.backend.discount.engine.DiscountApplicationResult;
import com.aarah.backend.discount.engine.DiscountCartLine;
import com.aarah.backend.discount.engine.DiscountEngine;
import com.aarah.backend.discount.entity.Discount;
import com.aarah.backend.discount.repository.DiscountRepository;
import com.aarah.backend.discount.service.DiscountPerUserLimitService;
import com.aarah.backend.exception.BadRequestException;
import com.aarah.backend.exception.ResourceNotFoundException;
import com.aarah.backend.order.repository.OrderRepository;
import com.aarah.backend.order.service.OrderCartFingerprintService;
import com.aarah.backend.product.entity.Product;
import com.aarah.backend.product.entity.ProductSize;
import com.aarah.backend.product.util.ProductPricing;
import com.aarah.backend.shipping.ShippingCostService;
import com.aarah.backend.user.entity.User;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Service
public class CheckoutSessionService {

    private static final Logger log = LoggerFactory.getLogger(CheckoutSessionService.class);

    private final CheckoutSessionRepository checkoutSessionRepository;
    private final CheckoutSessionItemRepository checkoutSessionItemRepository;
    private final CartRepository cartRepository;
    private final CartItemRepository cartItemRepository;
    private final AddressRepository addressRepository;
    private final DiscountEngine discountEngine;
    private final DiscountRepository discountRepository;
    private final ShippingCostService shippingCostService;
    private final OrderCartFingerprintService orderCartFingerprintService;
    private final CheckoutProperties checkoutProperties;
    private final OrderRepository orderRepository;
    private final DiscountPerUserLimitService discountPerUserLimitService;

    public CheckoutSessionService(CheckoutSessionRepository checkoutSessionRepository,
                                  CheckoutSessionItemRepository checkoutSessionItemRepository,
                                  CartRepository cartRepository,
                                  CartItemRepository cartItemRepository,
                                  AddressRepository addressRepository,
                                  DiscountEngine discountEngine,
                                  DiscountRepository discountRepository,
                                  ShippingCostService shippingCostService,
                                  OrderCartFingerprintService orderCartFingerprintService,
                                  CheckoutProperties checkoutProperties,
                                  OrderRepository orderRepository,
                                  DiscountPerUserLimitService discountPerUserLimitService) {
        this.checkoutSessionRepository = checkoutSessionRepository;
        this.checkoutSessionItemRepository = checkoutSessionItemRepository;
        this.cartRepository = cartRepository;
        this.cartItemRepository = cartItemRepository;
        this.addressRepository = addressRepository;
        this.discountEngine = discountEngine;
        this.discountRepository = discountRepository;
        this.shippingCostService = shippingCostService;
        this.orderCartFingerprintService = orderCartFingerprintService;
        this.checkoutProperties = checkoutProperties;
        this.orderRepository = orderRepository;
        this.discountPerUserLimitService = discountPerUserLimitService;
    }

    @Transactional
    public CheckoutSessionResponse createSession(CheckoutSessionRequest request, User user) {
        Cart cart = cartRepository.findByUser(user)
                .orElseThrow(() -> new BadRequestException("Cart not found"));
        List<CartItem> cartItems = cartItemRepository.findByCart(cart);
        if (cartItems.isEmpty()) {
            throw new BadRequestException("Cart is empty");
        }

        String fingerprint = orderCartFingerprintService.fingerprint(
                cartItems, request.getAddressId(), request.getDiscountCode());
        LocalDateTime since = LocalDateTime.now()
                .minusMinutes(Math.max(1, checkoutProperties.getIdempotencyWindowMinutes()));

        Optional<CheckoutSession> reusable = findReusableSession(user.getId(), fingerprint, request.getIdempotencyKey(), since);
        if (reusable.isPresent()) {
            CheckoutSession existing = reusable.get();
            assertCouponStillAllowed(existing, user);
            log.info("Reusing checkout session sessionId={} userId={}", existing.getSessionId(), user.getId());
            return toResponse(existing, true);
        }

        Address address = addressRepository.findById(request.getAddressId())
                .orElseThrow(() -> new ResourceNotFoundException("Address not found"));
        if (!address.getUser().getId().equals(user.getId())) {
            throw new BadRequestException("Invalid address selection");
        }

        Pricing pricing = computePricing(cartItems, address, request.getDiscountCode(), user.getId());

        if (pricing.lockedDiscount != null) {
            discountPerUserLimitService.reserveCustomerUsage(pricing.lockedDiscount, user);
        }

        for (CartItem cartItem : cartItems) {
            ProductSize ps = cartItem.getProductSize();
            if (ps.getStock() - cartItem.getQuantity() < 0) {
                throw new BadRequestException("Insufficient stock for variant " + ps.getId());
            }
        }

        LocalDateTime now = LocalDateTime.now();
        CheckoutSession session = new CheckoutSession();
        session.setSessionId("CS-" + UUID.randomUUID().toString().replace("-", ""));
        session.setUserId(user.getId());
        session.setStatus(CheckoutSessionStatus.OPEN);
        session.setAddressId(address.getId());
        session.setCartFingerprint(fingerprint);
        if (request.getIdempotencyKey() != null && !request.getIdempotencyKey().isBlank()) {
            session.setIdempotencyKey(request.getIdempotencyKey().trim());
        }
        session.setAppliedDiscountId(pricing.appliedDiscountId);
        session.setMerchandiseTotal(pricing.merchandiseAfterDiscount);
        session.setShippingAmount(pricing.shippingCharged);
        session.setTotalAmount(pricing.grandTotal);
        copyAddressSnapshot(session, address);
        session.setExpiresAt(now.plusMinutes(Math.max(15, checkoutProperties.getSessionTtlMinutes())));
        session.setCreatedAt(now);
        session.setUpdatedAt(now);

        CheckoutSession saved = checkoutSessionRepository.save(session);
        for (PricedLine line : pricing.lines) {
            CheckoutSessionItem item = new CheckoutSessionItem();
            item.setCheckoutSessionId(saved.getId());
            item.setProductId(line.productId);
            item.setProductSizeId(line.productSizeId);
            item.setProductName(line.productName);
            item.setSize(line.size);
            item.setColor(line.color);
            item.setQuantity(line.quantity);
            item.setUnitPrice(line.unitPrice);
            item.setLineSubtotal(line.lineSubtotal);
            checkoutSessionItemRepository.save(item);
        }

        log.info(
                "Checkout session created sessionId={} userId={} total={} fingerprint={}",
                saved.getSessionId(),
                user.getId(),
                saved.getTotalAmount(),
                fingerprint);
        return toResponse(saved, false);
    }

    @Transactional(readOnly = true)
    public CheckoutSession requireOwnedSession(String sessionId, User user) {
        CheckoutSession session = checkoutSessionRepository.findBySessionId(sessionId.trim())
                .orElseThrow(() -> new ResourceNotFoundException("Checkout session not found"));
        if (!session.getUserId().equals(user.getId())) {
            throw new BadRequestException("Access denied for this checkout session");
        }
        return session;
    }

    @Transactional(readOnly = true)
    public CheckoutSession requireActiveSession(String sessionId, User user) {
        CheckoutSession session = requireOwnedSession(sessionId, user);
        if (session.getStatus() == CheckoutSessionStatus.COMPLETED) {
            throw new BadRequestException("Checkout session already completed");
        }
        if (session.getStatus() == CheckoutSessionStatus.CANCELLED
                || session.getStatus() == CheckoutSessionStatus.EXPIRED) {
            throw new BadRequestException("Checkout session is no longer active");
        }
        if (session.getExpiresAt().isBefore(LocalDateTime.now())) {
            throw new BadRequestException("Checkout session has expired");
        }
        return session;
    }

    @Transactional
    public void markPaymentPending(CheckoutSession session) {
        session.setStatus(CheckoutSessionStatus.PAYMENT_PENDING);
        session.setUpdatedAt(LocalDateTime.now());
        checkoutSessionRepository.save(session);
    }

    private Optional<CheckoutSession> findReusableSession(
            Long userId, String fingerprint, String idempotencyKey, LocalDateTime since) {
        if (idempotencyKey != null && !idempotencyKey.isBlank()) {
            Optional<CheckoutSession> byKey = checkoutSessionRepository
                    .findFirstByUserIdAndIdempotencyKeyAndCreatedAtAfterOrderByCreatedAtDesc(
                            userId, idempotencyKey.trim(), since);
            if (byKey.isPresent() && isReusableStatus(byKey.get().getStatus())) {
                return byKey;
            }
        }
        return checkoutSessionRepository.findFirstByUserIdAndCartFingerprintAndStatusInAndCreatedAtAfterOrderByCreatedAtDesc(
                userId,
                fingerprint,
                List.of(CheckoutSessionStatus.OPEN, CheckoutSessionStatus.PAYMENT_PENDING),
                since);
    }

    private static boolean isReusableStatus(CheckoutSessionStatus status) {
        return status == CheckoutSessionStatus.OPEN || status == CheckoutSessionStatus.PAYMENT_PENDING;
    }

    private CheckoutSessionResponse toResponse(CheckoutSession session, boolean reused) {
        CheckoutSessionResponse response = new CheckoutSessionResponse();
        response.setSessionId(session.getSessionId());
        response.setStatus(session.getStatus());
        response.setMerchandiseTotal(session.getMerchandiseTotal());
        response.setShippingAmount(session.getShippingAmount());
        response.setTotalAmount(session.getTotalAmount());
        response.setExpiresAt(session.getExpiresAt());
        response.setReused(reused);
        if (session.getFulfilledOrderId() != null) {
            orderRepository.findById(session.getFulfilledOrderId())
                    .ifPresent(o -> response.setOrderNumber(o.getOrderNumber()));
        }
        return response;
    }

    private static void copyAddressSnapshot(CheckoutSession session, Address address) {
        session.setShippingFirstName(address.getFirstName());
        session.setShippingLastName(address.getLastName());
        session.setShippingPhone(address.getPhone());
        session.setShippingAddressLine1(address.getAddressLine1());
        session.setShippingAddressLine2(address.getAddressLine2());
        session.setShippingCity(address.getCity());
        session.setShippingState(address.getState());
        session.setShippingPostalCode(address.getPostalCode());
        session.setShippingCountry(address.getCountry());
    }

    private Pricing computePricing(List<CartItem> cartItems, Address address, String discountCode, Long userId) {
        BigDecimal merchandiseTotal = BigDecimal.ZERO;
        List<DiscountCartLine> discountLines = new ArrayList<>();
        List<PricedLine> lines = new ArrayList<>();
        for (CartItem cartItem : cartItems) {
            ProductSize ps = cartItem.getProductSize();
            Product product = ps.getProduct();
            Long categoryId = product.getCategory() != null ? product.getCategory().getId() : null;
            BigDecimal price = ProductPricing.unitPrice(ps);
            BigDecimal lineSubtotal = price.multiply(BigDecimal.valueOf(cartItem.getQuantity()));
            merchandiseTotal = merchandiseTotal.add(lineSubtotal);
            discountLines.add(new DiscountCartLine(product.getId(), categoryId, cartItem.getQuantity(), lineSubtotal));
            PricedLine line = new PricedLine();
            line.productId = product.getId();
            line.productSizeId = ps.getId();
            line.productName = product.getName();
            line.size = ps.getSize().name();
            line.color = ps.getColor();
            line.quantity = cartItem.getQuantity();
            line.unitPrice = price;
            line.lineSubtotal = lineSubtotal;
            lines.add(line);
        }

        Long appliedDiscountId = null;
        BigDecimal merchandiseAfterDiscount = merchandiseTotal;
        DiscountApplicationResult discountResult = null;
        Discount lockedDiscount = null;
        if (discountCode != null && !discountCode.isBlank()) {
            lockedDiscount = discountRepository.findActiveByCodeForUpdate(discountCode.trim())
                    .orElseThrow(() -> new BadRequestException("Invalid or expired coupon"));
            discountResult = discountEngine.evaluateLoaded(lockedDiscount, discountLines, merchandiseTotal, userId);
            if (!discountResult.isValid()) {
                throw new BadRequestException(discountResult.getMessage());
            }
            merchandiseAfterDiscount = discountResult.getCartSubtotalAfter();
            appliedDiscountId = lockedDiscount.getId();
        }

        boolean freeShipping = discountResult != null && discountResult.isFreeShipping();
        BigDecimal shippingCharged = freeShipping
                ? BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP)
                : shippingCostService.calculate(address);
        BigDecimal grandTotal = merchandiseAfterDiscount.add(shippingCharged).setScale(2, RoundingMode.HALF_UP);

        Pricing pricing = new Pricing();
        pricing.lines = lines;
        pricing.lockedDiscount = lockedDiscount;
        pricing.appliedDiscountId = appliedDiscountId;
        pricing.merchandiseAfterDiscount = merchandiseAfterDiscount;
        pricing.shippingCharged = shippingCharged;
        pricing.grandTotal = grandTotal;
        return pricing;
    }

    private void assertCouponStillAllowed(CheckoutSession session, User user) {
        if (session.getAppliedDiscountId() == null) {
            return;
        }
        discountRepository.findById(session.getAppliedDiscountId()).ifPresent(discount -> {
            if (discountPerUserLimitService.hasCustomerReachedLimit(discount, user.getId())) {
                throw new BadRequestException("You have already used this coupon");
            }
        });
    }

    private static final class Pricing {
        List<PricedLine> lines;
        Discount lockedDiscount;
        Long appliedDiscountId;
        BigDecimal merchandiseAfterDiscount;
        BigDecimal shippingCharged;
        BigDecimal grandTotal;
    }

    private static final class PricedLine {
        Long productId;
        Long productSizeId;
        String productName;
        String size;
        String color;
        int quantity;
        BigDecimal unitPrice;
        BigDecimal lineSubtotal;
    }
}
