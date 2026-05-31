package com.aarah.backend.order.service;

import com.aarah.backend.order.dto.OrderRequest;
import com.aarah.backend.order.dto.OrderResponse;
import com.aarah.backend.order.dto.OrderStatusPatchRequest;
import com.aarah.backend.order.dto.OrderTrackingPatchRequest;
import com.aarah.backend.order.dto.OrderTrackingResponse;
import com.aarah.backend.order.entity.Order;
import com.aarah.backend.order.enums.OrderStatus;
import com.aarah.backend.user.entity.User;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Order domain operations for storefront, user account, and admin.
 */
public interface OrderService {

    /**
     * Creates an order from the user's cart and decrements variant stock.
     *
     * @param request payload (e.g. shipping address id)
     * @param user    authenticated customer
     * @return created order
     */
    OrderResponse createOrder(OrderRequest request, User user);

    List<OrderResponse> getOrdersByUser(User user);

    OrderResponse getOrderById(Long orderId, User user);

    void cancelOrder(Long orderId, User user);

    /**
     * Lists orders for a user (non-paginated; prefer {@link #getUserOrders(Long, User, Pageable)}).
     *
     * @param user owner
     * @return orders
     */
    List<OrderResponse> getUserOrders(User user);

    /**
     * Paginated user orders; {@code customerId} must match the authenticated user.
     *
     * @param customerId customer id from query (must equal principal)
     * @param principal  authenticated user
     * @param pageable   page and size
     * @return page of orders
     */
    Page<OrderResponse> getUserOrders(Long customerId, User principal, Pageable pageable);

    /**
     * Paginated user orders with optional inclusion of unpaid PENDING checkout rows.
     */
    Page<OrderResponse> getUserOrders(Long customerId, User principal, Pageable pageable, boolean includeIncomplete);

    /**
     * Order detail for a user by public order number.
     *
     * @param orderNumber order number
     * @param user        owner
     * @return order
     */
    OrderResponse getOrderByOrderNumber(String orderNumber, User user);

    /**
     * Cancels an order for the owner using internal id; restores stock when allowed.
     *
     * @param orderId order pk
     * @param userId  owner user id
     * @return updated order
     */
    OrderResponse cancelOrderById(Long orderId, Long userId);

    List<OrderResponse> getAllOrders();

    OrderResponse getOrderForAdmin(String orderNumber);

    OrderResponse updateOrderStatus(String orderNumber, OrderStatus status);

    OrderResponse cancelOrder(String orderNumber, Long userId);

    OrderResponse cancelOrderByAdmin(String orderNumber);

    Page<OrderResponse> getUserOrders(User user, Pageable pageable);

    Page<OrderResponse> getAllOrders(Pageable pageable);

    Page<OrderResponse> getAllOrders(OrderStatus status, Pageable pageable);

    /**
     * Admin paginated order search.
     *
     * @param status optional status
     * @param search optional search text
     * @param pageable page request
     * @return page of order responses
     */
    Page<OrderResponse> getAllOrdersForAdmin(OrderStatus status, String search, Pageable pageable);

    /**
     * Admin paginated order search with optional createdAt lower bound.
     *
     * @param status optional status
     * @param search optional search text
     * @param fromDate optional createdAt lower bound
     * @param pageable page request
     * @return page of order responses
     */
    Page<OrderResponse> getAllOrdersForAdmin(OrderStatus status, String search, LocalDateTime fromDate, Pageable pageable);

    /**
     * Updates order status by internal order id.
     *
     * @param orderId internal id
     * @param request raw UI/backend status value
     * @return updated order
     */
    OrderResponse updateOrderStatusById(Long orderId, OrderStatusPatchRequest request);

    /**
     * Fetches tracking details by internal order id.
     *
     * @param orderId internal id
     * @return tracking details
     */
    OrderTrackingResponse getTracking(Long orderId);

    /**
     * Fetches tracking for the order owner; rejects when the order belongs to another user.
     *
     * @param orderId internal id
     * @param user    authenticated customer
     * @return same shape as {@link #getTracking(Long)}
     */
    OrderTrackingResponse getTrackingForUser(Long orderId, User user);

    /**
     * Updates tracking details by internal order id.
     *
     * @param orderId internal id
     * @param request tracking payload
     * @return updated tracking details
     */
    OrderTrackingResponse updateTracking(Long orderId, OrderTrackingPatchRequest request);

    /**
     * After successful payment, moves a {@link OrderStatus#PENDING} order to {@link OrderStatus#CONFIRMED}.
     *
     * @param order persisted order row
     */
    void markOrderConfirmedAfterPayment(Order order);
}
