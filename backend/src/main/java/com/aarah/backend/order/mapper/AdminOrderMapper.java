package com.aarah.backend.order.mapper;

import com.aarah.backend.order.dto.OrderItemResponse;
import com.aarah.backend.order.dto.OrderResponse;
import com.aarah.backend.order.dto.admin.AdminOrderDTO;
import com.aarah.backend.order.dto.admin.AdminOrderItemDTO;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/**
 * Admin-only mapper from shared order DTOs to admin UI contract DTOs.
 */
public final class AdminOrderMapper {

    private AdminOrderMapper() {
    }

    public static AdminOrderDTO toAdmin(OrderResponse src) {
        AdminOrderDTO dto = new AdminOrderDTO();
        dto.setId(src.getId() != null ? String.valueOf(src.getId()) : "");
        dto.setInvoiceId(nz(src.getOrderNumber()));
        dto.setStatus(AdminOrderStatusMapper.toUi(src.getStatus()));
        dto.setTotal(nzMoney(src.getTotalAmount()));
        dto.setCreatedAt(src.getCreatedAt() != null ? src.getCreatedAt().toString() : "");
        dto.setUpdatedAt(src.getCreatedAt() != null ? src.getCreatedAt().toString() : "");

        dto.setSubtotal(nzMoney(src.getMerchandiseTotal()));
        dto.setDiscount(BigDecimal.ZERO);
        dto.setShipping(nzMoney(src.getShippingAmount()));
        dto.setTax(BigDecimal.ZERO);

        dto.setPaymentMode(src.getPaymentStatus() != null ? src.getPaymentStatus().name() : "UNKNOWN");
        dto.setPaymentId("");
        dto.setWeight("");
        dto.setLabelPrinted(false);
        dto.setTimeline(new ArrayList<>());

        dto.setCourierName(nz(src.getCourierName()));
        dto.setTrackingId(nz(src.getTrackingId()));

        String customerName = nz(src.getShippingName());
        String customerPhone = nz(src.getShippingPhone());
        String customerEmail = "N/A";
        dto.setCustomerName(customerName);
        dto.setCustomerPhone(customerPhone);
        dto.setCustomerEmail(customerEmail);
        AdminOrderDTO.Customer customer = new AdminOrderDTO.Customer();
        customer.setName(customerName);
        customer.setPhone(customerPhone);
        customer.setEmail(customerEmail);
        dto.setCustomer(customer);

        String line1 = nz(src.getShippingAddressLine1());
        String line2 = nz(src.getShippingAddressLine2());
        String city = nz(src.getShippingCity());
        String state = nz(src.getShippingState());
        String pin = nz(src.getShippingPostalCode());
        dto.setAddressLine1(line1);
        dto.setAddressLine2(line2);
        dto.setAddressCity(city);
        dto.setAddressState(state);
        dto.setAddressPin(pin);
        AdminOrderDTO.Address address = new AdminOrderDTO.Address();
        address.setLine1(line1);
        address.setLine2(line2);
        address.setCity(city);
        address.setState(state);
        address.setPincode(pin);
        dto.setAddress(address);

        dto.setItems(mapItems(src.getItems()));
        return dto;
    }

    private static List<AdminOrderItemDTO> mapItems(List<OrderItemResponse> items) {
        List<AdminOrderItemDTO> out = new ArrayList<>();
        if (items == null) {
            return out;
        }
        for (OrderItemResponse item : items) {
            if (item == null) {
                continue;
            }
            AdminOrderItemDTO row = new AdminOrderItemDTO();
            row.setSku(item.getProductId() != null ? String.valueOf(item.getProductId()) : "");
            row.setName(nz(item.getProductName()));
            row.setQty(item.getQuantity() != null ? item.getQuantity() : 0);
            row.setPrice(nzMoney(item.getPrice()));
            row.setSize(item.getSize());
            row.setColor(item.getColor());
            out.add(row);
        }
        return out;
    }

    private static BigDecimal nzMoney(BigDecimal value) {
        return value != null ? value : BigDecimal.ZERO;
    }

    private static String nz(String value) {
        return value != null ? value : "";
    }
}
