package com.aarah.backend.order.repository;

import com.aarah.backend.order.entity.Order;
import com.aarah.backend.order.enums.OrderStatus;
import com.aarah.backend.order.enums.PaymentStatus;
import com.aarah.backend.user.entity.User;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

/**
 * Repository interface for managing {@link Order} entities.
 *
 * <p>
 * Provides database operations related to orders.
 * Extends {@link JpaRepository} to inherit standard CRUD methods.
 * </p>
 *
 * <p>
 * Custom query methods are defined to support:
 * - fetching orders by user
 * - fetching order by order number
 * </p>
 */
public interface OrderRepository extends JpaRepository<Order, Long> {

    /**
     * Retrieves all orders belonging to a specific user.
     *
     * <p>
     * ⚠️ Not recommended for large datasets.
     * Use {@link #findByUser(User, Pageable)} for pagination.
     * </p>
     *
     * @param user user entity
     * @return list of orders placed by the user
     */
    List<Order> findByUser(User user);
    /**
     * Retrieves an order by its public order number.
     *
     * @param orderNumber unique order number
     * @return optional order
     */
    Optional<Order> findByOrderNumber(String orderNumber);

    Optional<Order> findByOrderNumberAndUser(String orderNumber, User user);

    /**
     * Retrieves paginated orders for a specific user.
     *
     * @param user     user entity
     * @param pageable pagination information
     * @return paginated orders
     */
    Page<Order> findByUser(User user, Pageable pageable);

    @Query("""
            select o from Order o
            where o.user = :user
              and not (o.status = com.aarah.backend.order.enums.OrderStatus.PENDING
                       and o.paymentStatus = com.aarah.backend.order.enums.PaymentStatus.PENDING)
            order by o.createdAt desc
            """)
    Page<Order> findVisibleOrdersForUser(@Param("user") User user, Pageable pageable);

    Optional<Order> findFirstByUserAndIdempotencyKeyAndStatusAndPaymentStatusAndCreatedAtAfterOrderByCreatedAtDesc(
            User user,
            String idempotencyKey,
            OrderStatus status,
            PaymentStatus paymentStatus,
            LocalDateTime createdAt);

    Optional<Order> findFirstByUserAndStatusAndPaymentStatusAndCartFingerprintAndCreatedAtAfterOrderByCreatedAtDesc(
            User user,
            OrderStatus status,
            PaymentStatus paymentStatus,
            String cartFingerprint,
            LocalDateTime createdAt);

    @Query("""
            select o from Order o
            where o.status = com.aarah.backend.order.enums.OrderStatus.PENDING
              and o.paymentStatus = com.aarah.backend.order.enums.PaymentStatus.PENDING
              and o.createdAt < :cutoff
            """)
    List<Order> findAbandonedUnpaidPending(@Param("cutoff") LocalDateTime cutoff);

    /**
     * Retrieves all orders with pagination (Admin use case).
     *
     * <p>
     * This method supports efficient retrieval of large datasets
     * using pagination.
     * </p>
     *
     * @param pageable pagination information
     * @return paginated orders
     */
    Page<Order> findAll(Pageable pageable);

    /**
     * Retrieves orders filtered by status with pagination.
     *
     * @param status   order status
     * @param pageable pagination information
     * @return paginated orders
     */
    Page<Order> findByStatus(OrderStatus status, Pageable pageable);

    /**
     * Finds an order owned by the given user.
     *
     * @param id     order pk
     * @param userId owner user id
     * @return order if found
     */
    Optional<Order> findByIdAndUser_Id(Long id, Long userId);

    /**
     * Admin page with optional status and text search.
     *
     * @param status optional order status
     * @param search optional text against order number, shipping name, or tracking id
     * @param pageable paging
     * @return paged orders
     */
    @Query("""
            select o from Order o
            where (coalesce(:status, o.status) = o.status)
              and (o.createdAt >= coalesce(:fromDate, o.createdAt))
              and (
                    coalesce(:search, '') = '' or
                    lower(o.orderNumber) like lower(concat('%', coalesce(:search, ''), '%')) or
                    lower(concat(o.shippingFirstName, ' ', o.shippingLastName)) like lower(concat('%', coalesce(:search, ''), '%')) or
                    lower(coalesce(o.trackingId, '')) like lower(concat('%', coalesce(:search, ''), '%'))
                  )
            order by o.createdAt desc
            """)
    Page<Order> searchForAdmin(@Param("status") OrderStatus status,
                               @Param("search") String search,
                               @Param("fromDate") LocalDateTime fromDate,
                               Pageable pageable);

    /**
     * Admin page with status/date filters and no search text.
     */
    @Query("""
            select o from Order o
            where (coalesce(:status, o.status) = o.status)
              and (o.createdAt >= coalesce(:fromDate, o.createdAt))
            order by o.createdAt desc
            """)
    Page<Order> searchForAdminNoSearch(@Param("status") OrderStatus status,
                                       @Param("fromDate") LocalDateTime fromDate,
                                       Pageable pageable);

    /**
     * Admin status counts for current search text.
     *
     * @param search optional text against order number, shipping name, or tracking id
     * @return rows [status, count]
     */
    @Query("""
            select o.status, count(o) from Order o
            where (coalesce(:status, o.status) = o.status)
              and (o.createdAt >= coalesce(:fromDate, o.createdAt))
              and (
                    coalesce(:search, '') = '' or
                    lower(o.orderNumber) like lower(concat('%', coalesce(:search, ''), '%')) or
                    lower(concat(o.shippingFirstName, ' ', o.shippingLastName)) like lower(concat('%', coalesce(:search, ''), '%')) or
                    lower(coalesce(o.trackingId, '')) like lower(concat('%', coalesce(:search, ''), '%'))
                  )
            group by o.status
            """)
    List<Object[]> countByStatusForAdminFilters(@Param("status") OrderStatus status,
                                                @Param("search") String search,
                                                @Param("fromDate") LocalDateTime fromDate);

    /**
     * Admin grouped status counts with status/date filters and no search.
     */
    @Query("""
            select o.status, count(o) from Order o
            where (coalesce(:status, o.status) = o.status)
              and (o.createdAt >= coalesce(:fromDate, o.createdAt))
            group by o.status
            """)
    List<Object[]> countByStatusForAdminFiltersNoSearch(@Param("status") OrderStatus status,
                                                        @Param("fromDate") LocalDateTime fromDate);

    /**
     * Admin status counts for current search text.
     *
     * @param search optional text against order number, shipping name, or tracking id
     * @return rows [status, count]
     */
    @Deprecated(forRemoval = false)
    @Query("""
            select o.status, count(o) from Order o
            where (
                    coalesce(:search, '') = '' or
                    lower(o.orderNumber) like lower(concat('%', coalesce(:search, ''), '%')) or
                    lower(concat(o.shippingFirstName, ' ', o.shippingLastName)) like lower(concat('%', coalesce(:search, ''), '%')) or
                    lower(coalesce(o.trackingId, '')) like lower(concat('%', coalesce(:search, ''), '%'))
                  )
            group by o.status
            """)
    List<Object[]> countByStatusForAdminSearch(@Param("search") String search);

    /**
     * Recent orders for dashboard.
     *
     * @param pageable limit
     * @return recent orders
     */
    @Query("select o from Order o order by o.createdAt desc")
    Page<Order> findRecent(Pageable pageable);

    /**
     * Revenue grouped by date bucket (DB date) after a start instant.
     *
     * @param start start instant inclusive
     * @return rows [date, revenue]
     */
    @Query("""
            select cast(o.createdAt as date), coalesce(sum(o.totalAmount), 0)
            from Order o
            where o.createdAt >= :start and o.status <> com.aarah.backend.order.enums.OrderStatus.CANCELLED
            group by cast(o.createdAt as date)
            order by cast(o.createdAt as date)
            """)
    List<Object[]> revenueByDaySince(@Param("start") LocalDateTime start);

    /**
     * Sum order totals per user (excludes cancelled orders from spend).
     *
     * @param userIds customer user ids
     * @return rows [userId, sum]
     */
    @Query("""
            select o.user.id, coalesce(sum(o.totalAmount), 0)
            from Order o
            where o.user.id in :userIds
              and o.status <> com.aarah.backend.order.enums.OrderStatus.CANCELLED
            group by o.user.id
            """)
    List<Object[]> sumNonCancelledTotalsGroupedByUserId(@Param("userIds") Collection<Long> userIds);

    /**
     * Total non-cancelled order revenue (all users).
     */
    @Query("""
            select coalesce(sum(o.totalAmount), 0) from Order o
            where o.status <> com.aarah.backend.order.enums.OrderStatus.CANCELLED
            """)
    BigDecimal sumTotalRevenueExcludingCancelled();

    /**
     * Order counts per user (all statuses).
     */
    @Query("select o.user.id, count(o) from Order o where o.user.id in :userIds group by o.user.id")
    List<Object[]> countOrdersGroupedByUserId(@Param("userIds") Collection<Long> userIds);

    /**
     * Cancelled order counts per user.
     */
    @Query("""
            select o.user.id, count(o) from Order o
            where o.user.id in :userIds and o.status = com.aarah.backend.order.enums.OrderStatus.CANCELLED
            group by o.user.id
            """)
    List<Object[]> countCancelledOrdersGroupedByUserId(@Param("userIds") Collection<Long> userIds);

    @Query("select o.user.id, max(o.createdAt) from Order o where o.user.id in :userIds group by o.user.id")
    List<Object[]> maxOrderCreatedAtGroupedByUserId(@Param("userIds") Collection<Long> userIds);

    /**
     * Top spending customers (USER role) by lifetime non-cancelled order total.
     */
    @Query("""
            select u.id, concat(u.firstName, ' ', u.lastName), coalesce(sum(o.totalAmount), 0)
            from Order o
            join o.user u
            join u.role r
            where r.name = 'USER'
              and o.status <> com.aarah.backend.order.enums.OrderStatus.CANCELLED
            group by u.id, u.firstName, u.lastName
            order by coalesce(sum(o.totalAmount), 0) desc
            """)
    List<Object[]> findTopSpendingCustomers(Pageable pageable);

    long countByUser_IdAndAppliedDiscountIdAndPaymentStatus(
            Long userId, Long appliedDiscountId, PaymentStatus paymentStatus);

    /**
     * Non-cancelled orders that consumed a per-user coupon (paid or progressed beyond pending checkout).
     */
    @Query("""
            select count(o) from Order o
            where o.user.id = :userId
              and o.appliedDiscountId = :discountId
              and o.status <> com.aarah.backend.order.enums.OrderStatus.CANCELLED
              and (
                  o.paymentStatus = com.aarah.backend.order.enums.PaymentStatus.SUCCESS
                  or o.status in (
                      com.aarah.backend.order.enums.OrderStatus.CONFIRMED,
                      com.aarah.backend.order.enums.OrderStatus.PROCESSING,
                      com.aarah.backend.order.enums.OrderStatus.SHIPPED,
                      com.aarah.backend.order.enums.OrderStatus.DELIVERED))
            """)
    long countNonCancelledDiscountUses(@Param("userId") Long userId, @Param("discountId") Long discountId);

    @Query("""
            select count(o) from Order o
            where o.user.id = :userId
              and o.appliedDiscountId = :discountId
              and o.id <> :excludeOrderId
              and o.status <> com.aarah.backend.order.enums.OrderStatus.CANCELLED
              and (
                  o.paymentStatus = com.aarah.backend.order.enums.PaymentStatus.SUCCESS
                  or o.status in (
                      com.aarah.backend.order.enums.OrderStatus.CONFIRMED,
                      com.aarah.backend.order.enums.OrderStatus.PROCESSING,
                      com.aarah.backend.order.enums.OrderStatus.SHIPPED,
                      com.aarah.backend.order.enums.OrderStatus.DELIVERED))
            """)
    long countNonCancelledDiscountUsesExcludingOrder(@Param("userId") Long userId,
                                                     @Param("discountId") Long discountId,
                                                     @Param("excludeOrderId") Long excludeOrderId);
}