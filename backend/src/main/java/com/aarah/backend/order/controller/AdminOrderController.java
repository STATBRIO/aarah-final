package com.aarah.backend.order.controller;

import com.aarah.backend.common.api.PageResponse;
import com.aarah.backend.common.api.SkipApiResponseWrapper;
import com.aarah.backend.order.dto.OrderResponse;
import com.aarah.backend.order.dto.admin.AdminOrdersResponse;
import com.aarah.backend.order.dto.OrderStatusPatchRequest;
import com.aarah.backend.order.dto.OrderTrackingPatchRequest;
import com.aarah.backend.order.dto.OrderTrackingResponse;
import com.aarah.backend.order.enums.OrderStatus;
import com.aarah.backend.order.service.AdminOrderQueryService;
import com.aarah.backend.order.service.OrderService;
import jakarta.validation.Valid;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * REST controller for admin order management.
 *
 * <p>
 * Provides APIs for:
 * - viewing all orders
 * - viewing order details
 * - updating order status
 * </p>
 *
 * Base path: /api/admin/orders
 */
@RestController
@PreAuthorize("hasAuthority('ROLE_ADMIN')")
@RequestMapping("/api/admin/orders")
public class AdminOrderController {

    private final OrderService orderService;
    private final AdminOrderQueryService adminOrderQueryService;

    public AdminOrderController(OrderService orderService,
                                AdminOrderQueryService adminOrderQueryService) {
        this.orderService = orderService;
        this.adminOrderQueryService = adminOrderQueryService;
    }

    /**
     * Retrieves all orders with pagination and filters.
     */
    @SkipApiResponseWrapper
    @GetMapping
    public AdminOrdersResponse getAllOrders(
            @RequestParam(defaultValue = "All") String status,
            @RequestParam(required = false) String search,
            @RequestParam(required = false) String assigneeId,
            @RequestParam(defaultValue = "all") String dateRange,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int pageSize) {
        return adminOrderQueryService.getOrders(status, search, assigneeId, dateRange, page, pageSize);
    }

    /**
     * Backward-compatible list endpoint.
     */
    @GetMapping("/all")
    public List<OrderResponse> getAllOrdersLegacy() {
        return orderService.getAllOrders();
    }

    /**
     * Retrieves a specific order.
     */
    @GetMapping("/{orderNumber}")
    public OrderResponse getOrder(@PathVariable String orderNumber) {
        return orderService.getOrderForAdmin(orderNumber);
    }

    /**
     * Updates order status by internal id (new contract).
     */
    @PatchMapping("/{id}/status")
    public OrderResponse updateStatusById(@PathVariable Long id,
                                          @Valid @RequestBody OrderStatusPatchRequest request) {
        return orderService.updateOrderStatusById(id, request);
    }

    /**
     * Fetches tracking details by internal id.
     */
    @GetMapping("/{id}/tracking")
    public OrderTrackingResponse getTracking(@PathVariable Long id) {
        return orderService.getTracking(id);
    }

    /**
     * Updates tracking details by internal id.
     */
    @PatchMapping("/{id}/tracking")
    public OrderTrackingResponse patchTracking(@PathVariable Long id,
                                               @Valid @RequestBody OrderTrackingPatchRequest request) {
        return orderService.updateTracking(id, request);
    }
    /**
     * Cancels an order (ADMIN).
     * This API allows administrators to cancel any order in the system.
     * Unlike user cancellation, this does not require ownership validation.
     * However, business rules still apply (e.g., shipped or delivered orders cannot be cancelled).
     * Typical use cases:
     *     <li>Out-of-stock scenarios</li>
     *     <li>Fraudulent orders</li>
     *     <li>Manual support intervention</li>
     *     <li>Operational issues</li>
     * @param orderNumber unique order identifier
     * @return {@link OrderResponse} containing updated order details
     * @throws RuntimeException if:
     *     <li>Order is not found</li>
     *     <li>Order cannot be cancelled due to its current status</li>
     */
    @PutMapping("/{orderNumber}/cancel")
    public OrderResponse cancelOrderByAdmin(@PathVariable String orderNumber) {

        return orderService.cancelOrderByAdmin(orderNumber);
    }

    /**
     * Retrieves orders with pagination and optional status filtering (ADMIN).
     *
     * <p>
     * This API supports:
     * <ul>
     *     <li>Pagination (page, size)</li>
     *     <li>Sorting (e.g., createdAt desc)</li>
     *     <li>Optional filtering by order status</li>
     * </ul>
     *
     * <p>
     * If the status parameter is provided, the results will be filtered
     * based on the given order status. Otherwise, all orders will be returned.
     *
     * <p>
     * Example requests:
     * <pre>
     * GET /api/admin/orders/paginated?page=0&size=10
     * GET /api/admin/orders/paginated?page=0&size=10&status=PAID
     * </pre>
     *
     * @param status   optional order status filter (e.g., PAID, SHIPPED)
     * @param size pagination and sorting information
     * @return paginated list of orders wrapped in {@link ResponseEntity}
     */
    @GetMapping("/paginated")
    public PageResponse<OrderResponse> getAllOrdersPaginated(
            @RequestParam(required = false) OrderStatus status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return PageResponse.from(orderService.getAllOrdersForAdmin(status, null, PageRequest.of(page, size)));
    }
}