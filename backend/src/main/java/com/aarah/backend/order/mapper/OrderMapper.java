package com.aarah.backend.order.mapper;

import com.aarah.backend.order.dto.OrderItemResponse;
import com.aarah.backend.order.dto.OrderResponse;
import com.aarah.backend.order.entity.Order;
import com.aarah.backend.order.entity.OrderItem;
import com.aarah.backend.order.enums.OrderStatus;
import com.aarah.backend.order.enums.PaymentStatus;

import java.util.ArrayList;
import java.util.List;

/**
 * Utility class responsible for converting Order entities
 * and OrderItem entities into their respective DTOs.
 *
 * <p>
 * This class helps in keeping the service layer clean by
 * centralizing mapping logic.
 * </p>
 */
public final class OrderMapper {

    /**
     * Private constructor to prevent instantiation.
     */
    private OrderMapper() {
    }

    /**
     * Converts Order entity and its items into OrderResponse DTO.
     *
     * @param order order entity
     * @param orderItems list of order items associated with the order
     * @return OrderResponse DTO
     */
    public static OrderResponse toResponse(Order order, List<OrderItem> orderItems) {

        if (order == null) {
            return null;
        }

        OrderResponse response = new OrderResponse();

        // Basic fields
        response.setId(order.getId());
        response.setOrderNumber(order.getOrderNumber());
        response.setStatus(order.getStatus());
        response.setPaymentStatus(order.getPaymentStatus());
        response.setPaymentIncomplete(
                order.getStatus() == OrderStatus.PENDING
                        && order.getPaymentStatus() == PaymentStatus.PENDING);
        response.setTotalAmount(order.getTotalAmount());
        response.setMerchandiseTotal(order.getMerchandiseTotal());
        response.setShippingAmount(order.getShippingAmount());
        response.setCreatedAt(order.getCreatedAt());

        // Shipping details
        response.setShippingName(
                order.getShippingFirstName() + " " + order.getShippingLastName()
        );
        response.setShippingPhone(order.getShippingPhone());
        response.setShippingAddressLine1(order.getShippingAddressLine1());
        response.setShippingAddressLine2(order.getShippingAddressLine2());
        response.setShippingCity(order.getShippingCity());
        response.setShippingState(order.getShippingState());
        response.setShippingPostalCode(order.getShippingPostalCode());
        response.setShippingCountry(order.getShippingCountry());
        response.setCourierName(order.getCourierName());
        response.setTrackingId(order.getTrackingId());

        // Items mapping
        List<OrderItemResponse> itemResponses = new ArrayList<>();

        if (orderItems != null) {
            for (OrderItem item : orderItems) {
                itemResponses.add(toItemResponse(item));
            }
        }

        response.setItems(itemResponses);

        return response;
    }

    /**
     * Converts OrderItem entity into OrderItemResponse DTO.
     *
     * @param item order item entity
     * @return OrderItemResponse DTO
     */
    public static OrderItemResponse toItemResponse(OrderItem item) {

        if (item == null) {
            return null;
        }

        OrderItemResponse response = new OrderItemResponse();

        if (item.getProduct() != null) {
            response.setProductId(item.getProduct().getId());
            response.setProductSlug(item.getProduct().getSlug());
        }
        response.setProductName(item.getProductName());
        response.setSize(item.getSize());
        response.setColor(item.getColor());
        response.setQuantity(item.getQuantity());
        response.setPrice(item.getPrice());
        response.setSubtotal(item.getSubtotal());

        return response;
    }
}