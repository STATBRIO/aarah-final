package com.aarah.backend.order.service.impl;

import com.aarah.backend.admin.entity.AdminNotification;
import com.aarah.backend.admin.repository.AdminNotificationRepository;
import com.aarah.backend.address.entity.Address;
import com.aarah.backend.address.repository.AddressRepository;
import com.aarah.backend.cart.entity.Cart;
import com.aarah.backend.cart.entity.CartItem;
import com.aarah.backend.cart.repository.CartItemRepository;
import com.aarah.backend.cart.repository.CartRepository;
import com.aarah.backend.discount.engine.DiscountApplicationResult;
import com.aarah.backend.discount.engine.DiscountCartLine;
import com.aarah.backend.discount.engine.DiscountEngine;
import com.aarah.backend.discount.entity.Discount;
import com.aarah.backend.discount.repository.DiscountRepository;
import com.aarah.backend.checkout.config.CheckoutProperties;
import com.aarah.backend.discount.service.DiscountPerUserLimitService;
import com.aarah.backend.discount.service.DiscountRedemptionService;
import com.aarah.backend.order.service.OrderCartFingerprintService;
import com.aarah.backend.order.service.OrderIdempotencyService;
import com.aarah.backend.order.service.OrderNumberGeneratorService;
import com.aarah.backend.shipping.ShippingCostService;
import com.aarah.backend.exception.BadRequestException;
import com.aarah.backend.exception.ResourceNotFoundException;
import com.aarah.backend.exception.UnauthorizedException;
import com.aarah.backend.order.dto.OrderRequest;
import com.aarah.backend.order.dto.OrderResponse;
import com.aarah.backend.order.dto.OrderStatusPatchRequest;
import com.aarah.backend.order.dto.OrderTrackingPatchRequest;
import com.aarah.backend.order.dto.OrderTrackingResponse;
import com.aarah.backend.order.dto.TimelineItem;
import com.aarah.backend.order.entity.Order;
import com.aarah.backend.order.entity.OrderItem;
import com.aarah.backend.order.enums.OrderStatus;
import com.aarah.backend.order.enums.PaymentStatus;
import com.aarah.backend.order.mapper.OrderMapper;
import com.aarah.backend.order.repository.OrderItemRepository;
import com.aarah.backend.order.repository.OrderRepository;
import com.aarah.backend.media.service.ProductMediaUrlService;
import com.aarah.backend.order.service.OrderService;
import com.aarah.backend.product.entity.Product;
import com.aarah.backend.product.entity.ProductSize;
import com.aarah.backend.product.repository.ProductSizeRepository;
import com.aarah.backend.product.util.ProductPricing;
import com.aarah.backend.user.entity.User;
import com.aarah.backend.user.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * Order lifecycle: stock movement, status machine, and mapping to DTOs.
 */
@Service
public class OrderServiceImpl implements OrderService {

    private static final Logger log = LoggerFactory.getLogger(OrderServiceImpl.class);

    private final OrderRepository orderRepository;
    private final OrderItemRepository orderItemRepository;
    private final CartRepository cartRepository;
    private final CartItemRepository cartItemRepository;
    private final AddressRepository addressRepository;
    private final UserRepository userRepository;
    private final ProductSizeRepository productSizeRepository;
    private final DiscountEngine discountEngine;
    private final DiscountRepository discountRepository;
    private final ShippingCostService shippingCostService;
    private final DiscountRedemptionService discountRedemptionService;
    private final DiscountPerUserLimitService discountPerUserLimitService;
    private final AdminNotificationRepository adminNotificationRepository;
    private final com.aarah.backend.product.repository.ProductImageRepository productImageRepository;
    private final ProductMediaUrlService productMediaUrlService;
    private final CheckoutProperties checkoutProperties;
    private final OrderCartFingerprintService orderCartFingerprintService;
    private final OrderIdempotencyService orderIdempotencyService;
    private final OrderNumberGeneratorService orderNumberGeneratorService;

    /**
     * Constructs the service with required repositories.
     */
    public OrderServiceImpl(OrderRepository orderRepository,
                            OrderItemRepository orderItemRepository,
                            CartRepository cartRepository,
                            CartItemRepository cartItemRepository,
                            AddressRepository addressRepository,
                            UserRepository userRepository,
                            ProductSizeRepository productSizeRepository,
                            DiscountEngine discountEngine,
                            DiscountRepository discountRepository,
                            ShippingCostService shippingCostService,
                            DiscountRedemptionService discountRedemptionService,
                            DiscountPerUserLimitService discountPerUserLimitService,
                            AdminNotificationRepository adminNotificationRepository,
                            com.aarah.backend.product.repository.ProductImageRepository productImageRepository,
                            ProductMediaUrlService productMediaUrlService,
                            CheckoutProperties checkoutProperties,
                            OrderCartFingerprintService orderCartFingerprintService,
                            OrderIdempotencyService orderIdempotencyService,
                            OrderNumberGeneratorService orderNumberGeneratorService) {
        this.orderRepository = orderRepository;
        this.orderItemRepository = orderItemRepository;
        this.cartRepository = cartRepository;
        this.cartItemRepository = cartItemRepository;
        this.addressRepository = addressRepository;
        this.userRepository = userRepository;
        this.productSizeRepository = productSizeRepository;
        this.discountEngine = discountEngine;
        this.discountRepository = discountRepository;
        this.shippingCostService = shippingCostService;
        this.discountRedemptionService = discountRedemptionService;
        this.discountPerUserLimitService = discountPerUserLimitService;
        this.adminNotificationRepository = adminNotificationRepository;
        this.productImageRepository = productImageRepository;
        this.productMediaUrlService = productMediaUrlService;
        this.checkoutProperties = checkoutProperties;
        this.orderCartFingerprintService = orderCartFingerprintService;
        this.orderIdempotencyService = orderIdempotencyService;
        this.orderNumberGeneratorService = orderNumberGeneratorService;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    @Transactional
    public OrderResponse createOrder(OrderRequest request, User user) {

        if (checkoutProperties.isUseCheckoutSessions()) {
            throw new BadRequestException(
                    "Checkout sessions are enabled. Use POST /api/checkout/sessions instead of POST /api/orders.");
        }

        Cart cart = cartRepository.findByUser(user)
                .orElseThrow(() -> new BadRequestException("Cart not found"));

        List<CartItem> cartItems = cartItemRepository.findByCart(cart);

        if (cartItems.isEmpty()) {
            throw new BadRequestException("Cart is empty");
        }

        String cartFingerprint = orderCartFingerprintService.fingerprint(
                cartItems, request.getAddressId(), request.getDiscountCode());
        Optional<Order> reusable = orderIdempotencyService.findReusablePendingOrder(
                user, cartFingerprint, request.getIdempotencyKey());
        if (reusable.isPresent()) {
            Order existing = reusable.get();
            log.info(
                    "Returning existing pending order (duplicate prevented) userId={} orderNumber={}",
                    user.getId(),
                    existing.getOrderNumber());
            List<OrderItem> existingItems = orderItemRepository.findByOrder(existing);
            return populateImages(OrderMapper.toResponse(existing, existingItems));
        }

        Address address = addressRepository.findById(request.getAddressId())
                .orElseThrow(() -> new ResourceNotFoundException("Address not found"));

        if (!address.getUser().getId().equals(user.getId())) {
            throw new BadRequestException("Invalid address selection");
        }

        BigDecimal merchandiseTotal = BigDecimal.ZERO;
        List<DiscountCartLine> discountLines = new ArrayList<>();
        for (CartItem cartItem : cartItems) {
            ProductSize ps = cartItem.getProductSize();
            Product product = ps.getProduct();
            Long categoryId = product.getCategory() != null ? product.getCategory().getId() : null;
            BigDecimal price = ProductPricing.unitPrice(ps);
            BigDecimal lineSubtotal = price.multiply(BigDecimal.valueOf(cartItem.getQuantity()));
            merchandiseTotal = merchandiseTotal.add(lineSubtotal);
            discountLines.add(new DiscountCartLine(product.getId(), categoryId, cartItem.getQuantity(), lineSubtotal));
        }

        Discount lockedDiscount = null;
        BigDecimal merchandiseAfterDiscount = merchandiseTotal;
        DiscountApplicationResult discountResult = null;
        String discountCode = request.getDiscountCode();
        if (discountCode != null && !discountCode.isBlank()) {
            lockedDiscount = discountRepository.findActiveByCodeForUpdate(discountCode.trim())
                    .orElseThrow(() -> new BadRequestException("Invalid or expired coupon"));
            discountResult =
                    discountEngine.evaluateLoaded(lockedDiscount, discountLines, merchandiseTotal, user.getId());
            if (!discountResult.isValid()) {
                throw new BadRequestException(discountResult.getMessage());
            }
            merchandiseAfterDiscount = discountResult.getCartSubtotalAfter();
            discountPerUserLimitService.reserveCustomerUsage(lockedDiscount, user);
        }

        boolean freeShipping = discountResult != null && discountResult.isFreeShipping();
        BigDecimal shippingCharged = freeShipping
                ? BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP)
                : shippingCostService.calculate(address);
        if (merchandiseAfterDiscount.compareTo(BigDecimal.ZERO) < 0) {
            throw new BadRequestException("Merchandise total cannot be negative");
        }
        BigDecimal grandTotal = merchandiseAfterDiscount.add(shippingCharged).setScale(2, RoundingMode.HALF_UP);
        if (grandTotal.compareTo(BigDecimal.ZERO) < 0) {
            throw new BadRequestException("Order total cannot be negative");
        }

        for (CartItem cartItem : cartItems) {
            ProductSize ps = cartItem.getProductSize();
            int next = ps.getStock() - cartItem.getQuantity();
            if (next < 0) {
                throw new BadRequestException("Insufficient stock for variant " + ps.getId());
            }
        }

        for (CartItem cartItem : cartItems) {
            ProductSize ps = cartItem.getProductSize();
            ps.setStock(ps.getStock() - cartItem.getQuantity());
            productSizeRepository.save(ps);
        }

        Order order = new Order();
        order.setUser(user);
        order.setOrderNumber(orderNumberGeneratorService.generateOrderNumber());
        order.setStatus(OrderStatus.PENDING);
        order.setPaymentStatus(PaymentStatus.PENDING);
        order.setCreatedAt(LocalDateTime.now());
        order.setUpdatedAt(LocalDateTime.now());
        order.setMerchandiseTotal(merchandiseAfterDiscount);
        order.setShippingAmount(shippingCharged);
        order.setTotalAmount(grandTotal);
        if (lockedDiscount != null) {
            order.setAppliedDiscountId(lockedDiscount.getId());
        }

        order.setShippingFirstName(address.getFirstName());
        order.setShippingLastName(address.getLastName());
        order.setShippingPhone(address.getPhone());
        order.setShippingAddressLine1(address.getAddressLine1());
        order.setShippingAddressLine2(address.getAddressLine2());
        order.setShippingCity(address.getCity());
        order.setShippingState(address.getState());
        order.setShippingPostalCode(address.getPostalCode());
        order.setShippingCountry(address.getCountry());
        order.setCartFingerprint(cartFingerprint);
        if (request.getIdempotencyKey() != null && !request.getIdempotencyKey().isBlank()) {
            order.setIdempotencyKey(request.getIdempotencyKey().trim());
        }

        log.info(
                "Creating order userId={} orderNumber={} fingerprint={}",
                user.getId(),
                order.getOrderNumber(),
                cartFingerprint);

        Order savedOrder = orderRepository.save(order);

        for (CartItem cartItem : cartItems) {
            ProductSize ps = cartItem.getProductSize();
            Product product = ps.getProduct();
            BigDecimal price = ProductPricing.unitPrice(ps);

            OrderItem orderItem = new OrderItem();
            orderItem.setOrder(savedOrder);
            orderItem.setProduct(product);
            orderItem.setProductName(product.getName());
            orderItem.setSize(ps.getSize().name());
            orderItem.setColor(ps.getColor());
            orderItem.setProductSize(ps);
            orderItem.setQuantity(cartItem.getQuantity());
            orderItem.setPrice(price);
            orderItem.setSubtotal(price.multiply(BigDecimal.valueOf(cartItem.getQuantity())));
            orderItemRepository.save(orderItem);
        }

        savedOrder.setMerchandiseTotal(merchandiseAfterDiscount);
        savedOrder.setShippingAmount(shippingCharged);
        savedOrder.setTotalAmount(grandTotal);
        if (lockedDiscount != null) {
            savedOrder.setAppliedDiscountId(lockedDiscount.getId());
        }
        orderRepository.save(savedOrder);
        if (!checkoutProperties.isDeferAdminNotificationUntilPaid()) {
            createOrderNotification(savedOrder);
        }

        List<OrderItem> orderItems = orderItemRepository.findByOrder(savedOrder);
        return populateImages(OrderMapper.toResponse(savedOrder, orderItems));
    }

    private void createOrderNotification(Order order) {
        Long orderId = order.getId();
        if (orderId == null) {
            return;
        }
        try {
            AdminNotification notification = new AdminNotification();
            notification.setTitle("New Order");
            notification.setMessage("Order #" + orderId + " has been placed");
            notification.setType("ORDER");
            notification.setReferenceId(String.valueOf(orderId));
            notification.setRead(false);
            adminNotificationRepository.save(notification);
        } catch (Exception ex) {
            log.warn("Failed to create admin notification for order {}", orderId, ex);
        }
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public List<OrderResponse> getUserOrders(User user) {
        List<Order> orders = orderRepository.findByUser(user);
        List<OrderResponse> responses = new ArrayList<>();
        for (Order order : orders) {
            List<OrderItem> items = orderItemRepository.findByOrder(order);
            responses.add(populateImages(OrderMapper.toResponse(order, items)));
        }
        return responses;
    }

    @Override
    public List<OrderResponse> getOrdersByUser(User user) {
        return getUserOrders(user);
    }

    @Override
    public OrderResponse getOrderById(Long orderId, User user) {
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Order not found"));
        if (!order.getUser().getId().equals(user.getId())) {
            throw new BadRequestException("You are not authorized to view this order");
        }
        List<OrderItem> items = orderItemRepository.findByOrder(order);
        return populateImages(OrderMapper.toResponse(order, items));
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public Page<OrderResponse> getUserOrders(Long customerId, User principal, Pageable pageable) {
        return getUserOrders(customerId, principal, pageable, false);
    }

    @Override
    public Page<OrderResponse> getUserOrders(Long customerId, User principal, Pageable pageable,
                                             boolean includeIncomplete) {
        Long effectiveCustomerId = customerId == null ? principal.getId() : customerId;
        if (!principal.getId().equals(effectiveCustomerId)) {
            throw new BadRequestException("customerId does not match authenticated user");
        }
        User u = userRepository.findById(effectiveCustomerId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        Page<Order> ordersPage = includeIncomplete
                ? orderRepository.findByUser(u, pageable)
                : orderRepository.findVisibleOrdersForUser(u, pageable);
        return ordersPage.map(order -> {
            List<OrderItem> items = orderItemRepository.findByOrder(order);
            return populateImages(OrderMapper.toResponse(order, items));
        });
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public OrderResponse getOrderByOrderNumber(String orderNumber, User user) {
        Order order = orderRepository.findByOrderNumberAndUser(orderNumber, user)
                .orElseThrow(() -> new ResourceNotFoundException("Order not found"));
        List<OrderItem> items = orderItemRepository.findByOrder(order);
        return populateImages(OrderMapper.toResponse(order, items));
    }

    /**
     * {@inheritDoc}
     */
    @Override
    @Transactional
    public OrderResponse cancelOrderById(Long orderId, Long userId) {
        Order order = orderRepository.findByIdAndUser_Id(orderId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Order not found"));
        return cancelOrderInternal(order);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public List<OrderResponse> getAllOrders() {
        List<Order> orders = orderRepository.findAll();
        List<OrderResponse> responses = new ArrayList<>();
        for (Order order : orders) {
            List<OrderItem> items = orderItemRepository.findByOrder(order);
            responses.add(populateImages(OrderMapper.toResponse(order, items)));
        }
        return responses;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public Page<OrderResponse> getUserOrders(User user, Pageable pageable) {
        Page<Order> ordersPage = orderRepository.findByUser(user, pageable);
        return ordersPage.map(order -> {
            List<OrderItem> items = orderItemRepository.findByOrder(order);
            return populateImages(OrderMapper.toResponse(order, items));
        });
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public Page<OrderResponse> getAllOrders(Pageable pageable) {
        Page<Order> ordersPage = orderRepository.findAll(pageable);
        return ordersPage.map(order -> {
            List<OrderItem> items = orderItemRepository.findByOrder(order);
            return populateImages(OrderMapper.toResponse(order, items));
        });
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public Page<OrderResponse> getAllOrders(OrderStatus status, Pageable pageable) {
        Page<Order> ordersPage = status != null
                ? orderRepository.findByStatus(status, pageable)
                : orderRepository.findAll(pageable);
        return ordersPage.map(order -> {
            List<OrderItem> items = orderItemRepository.findByOrder(order);
            return populateImages(OrderMapper.toResponse(order, items));
        });
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public Page<OrderResponse> getAllOrdersForAdmin(OrderStatus status, String search, Pageable pageable) {
        return getAllOrdersForAdmin(status, search, null, pageable);
    }

    @Override
    public Page<OrderResponse> getAllOrdersForAdmin(OrderStatus status, String search, LocalDateTime fromDate, Pageable pageable) {
        Page<Order> ordersPage = (search == null || search.isBlank())
                ? orderRepository.searchForAdminNoSearch(status, fromDate, pageable)
                : orderRepository.searchForAdmin(status, search, fromDate, pageable);
        return ordersPage.map(order -> {
            List<OrderItem> items = orderItemRepository.findByOrder(order);
            return populateImages(OrderMapper.toResponse(order, items));
        });
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public OrderResponse getOrderForAdmin(String orderNumber) {
        Order order = orderRepository.findByOrderNumber(orderNumber)
                .orElseThrow(() -> new ResourceNotFoundException("Order not found"));
        List<OrderItem> items = orderItemRepository.findByOrder(order);
        return populateImages(OrderMapper.toResponse(order, items));
    }

    /**
     * {@inheritDoc}
     */
    @Override
    @Transactional
    public OrderResponse updateOrderStatus(String orderNumber, OrderStatus status) {
        Order order = orderRepository.findByOrderNumber(orderNumber)
                .orElseThrow(() -> new ResourceNotFoundException("Order not found"));

        OrderStatus current = order.getStatus();
        validateStatusTransition(current, status);

        if (status == OrderStatus.CONFIRMED && current == OrderStatus.PENDING) {
            markOrderConfirmedAfterPayment(order);
            List<OrderItem> items = orderItemRepository.findByOrder(order);
            return populateImages(OrderMapper.toResponse(order, items));
        }

        if (status == OrderStatus.CANCELLED
                && shouldRestoreStockOnCancel(current)) {
            restoreStock(order);
        }
        if (status == OrderStatus.RETURNED && current == OrderStatus.DELIVERED) {
            restoreStock(order);
        }

        order.setStatus(status);
        order.setUpdatedAt(LocalDateTime.now());
        orderRepository.save(order);

        if (status == OrderStatus.CANCELLED || status == OrderStatus.RETURNED) {
            discountRedemptionService.reverseRedemptionIfApplicable(order);
        }

        List<OrderItem> items = orderItemRepository.findByOrder(order);
        return populateImages(OrderMapper.toResponse(order, items));
    }

    /**
     * {@inheritDoc}
     */
    @Override
    @Transactional
    public OrderResponse updateOrderStatusById(Long orderId, OrderStatusPatchRequest request) {
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Order not found"));
        OrderStatus newStatus = parseIncomingStatus(request.getStatus());
        OrderStatus currentStatus = order.getStatus();
        boolean hasTrackingUpdate = hasText(request.getTrackingId()) || hasText(request.getCourierName());

        if (currentStatus != OrderStatus.SHIPPED && hasTrackingUpdate && newStatus != OrderStatus.SHIPPED) {
            throw new BadRequestException("Tracking can only be set when order is SHIPPED");
        }

        if (currentStatus != OrderStatus.SHIPPED && newStatus == OrderStatus.SHIPPED) {
            String trackingId = request.getTrackingId();
            String courierName = request.getCourierName();
            if (trackingId == null || trackingId.isBlank()
                    || courierName == null || courierName.isBlank()) {
                throw new BadRequestException("Tracking ID and courier name are required when status is SHIPPED");
            }
            order.setTrackingId(trackingId.trim());
            order.setCourierName(courierName.trim());
            order.setUpdatedAt(LocalDateTime.now());
            orderRepository.save(order);
        }

        if (currentStatus == OrderStatus.SHIPPED) {
            boolean trackingUpdated = false;
            if (hasText(request.getTrackingId())) {
                order.setTrackingId(request.getTrackingId().trim());
                trackingUpdated = true;
            }
            if (hasText(request.getCourierName())) {
                order.setCourierName(request.getCourierName().trim());
                trackingUpdated = true;
            }
            if (trackingUpdated) {
                order.setUpdatedAt(LocalDateTime.now());
                orderRepository.save(order);
            }
            if (newStatus == OrderStatus.SHIPPED) {
                List<OrderItem> items = orderItemRepository.findByOrder(order);
                return populateImages(OrderMapper.toResponse(order, items));
            }
        }

        return updateOrderStatus(order.getOrderNumber(), newStatus);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public OrderTrackingResponse getTracking(Long orderId) {
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Order not found"));
        return buildTrackingResponse(order);
    }

    @Override
    public OrderTrackingResponse getTrackingForUser(Long orderId, User user) {
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Order not found"));
        if (!order.getUser().getId().equals(user.getId())) {
            throw new UnauthorizedException("You are not authorized to view tracking for this order");
        }
        return buildTrackingResponse(order);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    @Transactional
    public OrderTrackingResponse updateTracking(Long orderId, OrderTrackingPatchRequest request) {
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Order not found"));
        order.setCourierName(request.getCourierName());
        order.setTrackingId(request.getTrackingId());
        order.setUpdatedAt(LocalDateTime.now());
        orderRepository.save(order);
        return buildTrackingResponse(order);
    }

    /**
     * Courier fields plus current status and a synthetic timeline (no per-status history in DB).
     */
    private OrderTrackingResponse buildTrackingResponse(Order order) {
        return new OrderTrackingResponse(
                order.getId(),
                order.getCourierName(),
                order.getTrackingId(),
                order.getStatus(),
                buildTimeline(order));
    }

    private List<TimelineItem> buildTimeline(Order order) {
        LocalDateTime created = order.getCreatedAt();
        LocalDateTime updated = order.getUpdatedAt();
        if (created == null) {
            created = updated != null ? updated : LocalDateTime.now();
        }
        LocalDateTime laterTs = updated != null ? updated : created;

        OrderStatus current = order.getStatus();
        List<TimelineItem> items = new ArrayList<>();

        if (current == OrderStatus.CANCELLED) {
            items.add(new TimelineItem(OrderStatus.PENDING, created));
            items.add(new TimelineItem(OrderStatus.CANCELLED, laterTs));
            return items;
        }

        if (current == OrderStatus.RETURNED) {
            items.add(new TimelineItem(OrderStatus.PENDING, created));
            items.add(new TimelineItem(OrderStatus.CONFIRMED, laterTs));
            items.add(new TimelineItem(OrderStatus.PROCESSING, laterTs));
            items.add(new TimelineItem(OrderStatus.FULFILLMENT, laterTs));
            items.add(new TimelineItem(OrderStatus.PACKED, laterTs));
            items.add(new TimelineItem(OrderStatus.SHIPPED, laterTs));
            items.add(new TimelineItem(OrderStatus.OUT_FOR_DELIVERY, laterTs));
            items.add(new TimelineItem(OrderStatus.DELIVERED, laterTs));
            items.add(new TimelineItem(OrderStatus.RETURNED, laterTs));
            return items;
        }

        items.add(new TimelineItem(OrderStatus.PENDING, created));

        int rank = switch (current) {
            case PENDING -> 0;
            case CONFIRMED -> 1;
            case PROCESSING -> 2;
            case FULFILLMENT -> 3;
            case PACKED -> 4;
            case SHIPPED -> 5;
            case OUT_FOR_DELIVERY -> 6;
            case DELIVERED -> 7;
            case CANCELLED, RETURNED ->
                    throw new IllegalStateException("timeline branch should have returned earlier");
        };

        if (rank >= 1) {
            items.add(new TimelineItem(OrderStatus.CONFIRMED, laterTs));
        }
        if (rank >= 2) {
            items.add(new TimelineItem(OrderStatus.PROCESSING, laterTs));
        }
        if (rank >= 3) {
            items.add(new TimelineItem(OrderStatus.FULFILLMENT, laterTs));
        }
        if (rank >= 4) {
            items.add(new TimelineItem(OrderStatus.PACKED, laterTs));
        }
        if (rank >= 5) {
            items.add(new TimelineItem(OrderStatus.SHIPPED, laterTs));
        }
        if (rank >= 6) {
            items.add(new TimelineItem(OrderStatus.OUT_FOR_DELIVERY, laterTs));
        }
        if (rank >= 7) {
            items.add(new TimelineItem(OrderStatus.DELIVERED, laterTs));
        }

        return items;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    @Transactional
    public OrderResponse cancelOrder(String orderNumber, Long userId) {
        Order order = orderRepository.findByOrderNumber(orderNumber)
                .orElseThrow(() -> new ResourceNotFoundException("Order not found"));
        if (!order.getUser().getId().equals(userId)) {
            throw new BadRequestException("You cannot cancel this order");
        }
        return cancelOrderInternal(order);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    @Transactional
    public OrderResponse cancelOrderByAdmin(String orderNumber) {
        Order order = orderRepository.findByOrderNumber(orderNumber)
                .orElseThrow(() -> new ResourceNotFoundException("Order not found"));
        return cancelOrderInternal(order);
    }

    @Override
    @Transactional
    public void cancelOrder(Long orderId, User user) {
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Order not found"));
        if (!order.getUser().getId().equals(user.getId())) {
            throw new BadRequestException("You are not authorized to cancel this order");
        }
        if (order.getStatus() == OrderStatus.DELIVERED
                || order.getStatus() == OrderStatus.CANCELLED
                || order.getStatus() == OrderStatus.RETURNED) {
            throw new BadRequestException("Only active orders can be cancelled");
        }
        if (shouldRestoreStockOnCancel(order.getStatus())) {
            restoreStock(order);
        }
        order.setStatus(OrderStatus.CANCELLED);
        order.setUpdatedAt(LocalDateTime.now());
        orderRepository.save(order);
        discountRedemptionService.reverseRedemptionIfApplicable(order);
        discountPerUserLimitService.releaseCustomerUsageIfUnpaid(order);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    @Transactional(propagation = Propagation.REQUIRED)
    public void markOrderConfirmedAfterPayment(Order order) {
        if (order.getStatus() != OrderStatus.PENDING) {
            return;
        }
        order.setStatus(OrderStatus.CONFIRMED);
        order.setPaymentStatus(PaymentStatus.SUCCESS);
        order.setUpdatedAt(LocalDateTime.now());
        orderRepository.save(order);
        discountRedemptionService.redeemAfterSuccessfulPayment(order);
        if (checkoutProperties.isDeferAdminNotificationUntilPaid()) {
            createOrderNotification(order);
        }
        log.info("Order confirmed after payment orderNumber={}", order.getOrderNumber());
    }

    private OrderResponse cancelOrderInternal(Order order) {
        validateCancellation(order);
        if (shouldRestoreStockOnCancel(order.getStatus())) {
            restoreStock(order);
        }
        order.setStatus(OrderStatus.CANCELLED);
        order.setUpdatedAt(LocalDateTime.now());
        Order savedOrder = orderRepository.save(order);
        discountRedemptionService.reverseRedemptionIfApplicable(savedOrder);
        discountPerUserLimitService.releaseCustomerUsageIfUnpaid(savedOrder);
        List<OrderItem> items = orderItemRepository.findByOrder(savedOrder);
        return populateImages(OrderMapper.toResponse(savedOrder, items));
    }

    private void restoreStock(Order order) {
        List<OrderItem> items = orderItemRepository.findByOrder(order);
        for (OrderItem oi : items) {
            if (oi.getProductSize() == null) {
                continue;
            }
            ProductSize ps = productSizeRepository.findById(oi.getProductSize().getId())
                    .orElseThrow(() -> new ResourceNotFoundException("Variant not found"));
            ps.setStock(ps.getStock() + oi.getQuantity());
            productSizeRepository.save(ps);
        }
    }

    private void validateCancellation(Order order) {
        OrderStatus status = order.getStatus();
        if (status == OrderStatus.DELIVERED) {
            throw new BadRequestException("Order cannot be cancelled after delivery");
        }
        if (status == OrderStatus.CANCELLED) {
            throw new BadRequestException("Order already cancelled");
        }
        if (status == OrderStatus.RETURNED) {
            throw new BadRequestException("Order already returned");
        }
    }

    private void validateStatusTransition(OrderStatus currentStatus, OrderStatus newStatus) {
        Set<OrderStatus> allowed = VALID_TRANSITIONS.get(currentStatus);
        if (allowed == null || !allowed.contains(newStatus)) {
            throw new BadRequestException(
                    "Invalid status transition from " + currentStatus + " to " + newStatus);
        }
    }

    private OrderStatus parseIncomingStatus(String input) {
        if (input == null) {
            throw new BadRequestException("Invalid order status: null");
        }

        String normalized = input.trim()
                .toUpperCase(Locale.ROOT)
                .replace(' ', '_')
                .replace('-', '_');
        try {
            OrderStatus parsed = OrderStatus.valueOf(normalized);
            log.info("Parsed incoming order status '{}' as '{}'", input, parsed);
            return parsed;
        } catch (IllegalArgumentException ex) {
            throw new BadRequestException("Invalid order status: " + input);
        }
    }

    private boolean hasText(String value) {
        return value != null && !value.isBlank();
    }

    private boolean shouldRestoreStockOnCancel(OrderStatus currentStatus) {
        return currentStatus == OrderStatus.PENDING
                || currentStatus == OrderStatus.CONFIRMED
                || currentStatus == OrderStatus.PROCESSING
                || currentStatus == OrderStatus.FULFILLMENT
                || currentStatus == OrderStatus.PACKED;
    }

    private static final Map<OrderStatus, Set<OrderStatus>> VALID_TRANSITIONS = Map.of(
            OrderStatus.PENDING, Set.of(OrderStatus.CONFIRMED, OrderStatus.CANCELLED),
            OrderStatus.CONFIRMED, Set.of(OrderStatus.PROCESSING, OrderStatus.CANCELLED),
            OrderStatus.PROCESSING, Set.of(OrderStatus.FULFILLMENT, OrderStatus.CANCELLED),
            OrderStatus.FULFILLMENT, Set.of(OrderStatus.PACKED, OrderStatus.CANCELLED),
            OrderStatus.PACKED, Set.of(OrderStatus.SHIPPED, OrderStatus.CANCELLED),
            OrderStatus.SHIPPED, Set.of(OrderStatus.OUT_FOR_DELIVERY, OrderStatus.CANCELLED),
            OrderStatus.OUT_FOR_DELIVERY, Set.of(OrderStatus.DELIVERED, OrderStatus.CANCELLED),
            OrderStatus.DELIVERED, Set.of(OrderStatus.RETURNED),
            OrderStatus.CANCELLED, Set.of(),
            OrderStatus.RETURNED, Set.of()
    );

    private OrderResponse populateImages(OrderResponse response) {
        if (response == null || response.getItems() == null || response.getItems().isEmpty()) {
            return response;
        }
        List<Long> productIds = response.getItems().stream()
                .map(com.aarah.backend.order.dto.OrderItemResponse::getProductId)
                .filter(java.util.Objects::nonNull)
                .toList();
        if (productIds.isEmpty()) {
            return response;
        }
        List<com.aarah.backend.product.entity.ProductImage> images = productImageRepository.findByProductIdInAndIsPrimaryTrue(productIds);
        Map<Long, String> imageMap = new java.util.HashMap<>();
        for (com.aarah.backend.product.entity.ProductImage img : images) {
            if (img.getProduct() != null) {
                imageMap.put(img.getProduct().getId(), productMediaUrlService.productImageUrl(img.getId()));
            }
        }
        if (imageMap.size() < productIds.size()) {
            List<com.aarah.backend.product.entity.ProductImage> allImages = productImageRepository.findByProductIdIn(productIds);
            for (com.aarah.backend.product.entity.ProductImage img : allImages) {
                if (img.getProduct() != null && !imageMap.containsKey(img.getProduct().getId())) {
                    imageMap.put(img.getProduct().getId(), productMediaUrlService.productImageUrl(img.getId()));
                }
            }
        }
        for (com.aarah.backend.order.dto.OrderItemResponse item : response.getItems()) {
            if (item.getProductId() != null) {
                item.setImageUrl(imageMap.get(item.getProductId()));
            }
        }
        return response;
    }

    private List<OrderResponse> populateImages(List<OrderResponse> responses) {
        if (responses == null || responses.isEmpty()) {
            return responses;
        }
        for (OrderResponse res : responses) {
            populateImages(res);
        }
        return responses;
    }
}
