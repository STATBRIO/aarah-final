package com.aarah.backend.order.repository;

import com.aarah.backend.order.entity.OrderItem;
import com.aarah.backend.order.entity.Order;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

/**
 * Repository interface for managing {@link OrderItem} entities.
 *
 * <p>
 * Provides database operations related to order items.
 * Extends {@link JpaRepository} for standard CRUD operations.
 * </p>
 *
 * <p>
 * Custom query methods are used to fetch items
 * associated with a specific order.
 * </p>
 */
public interface OrderItemRepository extends JpaRepository<OrderItem, Long> {

    /**
     * Retrieves all items belonging to a specific order.
     *
     * @param order order entity
     * @return list of order items
     */
    List<OrderItem> findByOrder(Order order);

    /**
     * Whether the user bought this product on a non-cancelled fulfilled order.
     *
     * @param userId    customer
     * @param productId catalog product
     * @return true if a qualifying line exists
     */
    @Query("""
            select case when count(oi) > 0 then true else false end
            from OrderItem oi join oi.order o
            where o.user.id = :userId and oi.product.id = :productId
            and o.status in ('CONFIRMED','SHIPPED','DELIVERED')
            """)
    boolean userHasPurchasedProduct(@Param("userId") Long userId, @Param("productId") Long productId);

    /**
     * Top products by sold quantity.
     *
     * @return rows [productId, productName, totalQty]
     */
    @Query("""
            select oi.product.id, oi.productName, sum(oi.quantity)
            from OrderItem oi
            where oi.order.status <> com.aarah.backend.order.enums.OrderStatus.CANCELLED
            group by oi.product.id, oi.productName
            order by sum(oi.quantity) desc
            """)
    List<Object[]> topProducts();

}