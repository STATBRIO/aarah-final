package com.aarah.backend.order.service.impl;

import com.aarah.backend.order.dto.OrderResponse;
import com.aarah.backend.order.dto.admin.AdminOrderDTO;
import com.aarah.backend.order.dto.admin.AdminOrdersResponse;
import com.aarah.backend.order.enums.OrderStatus;
import com.aarah.backend.order.mapper.AdminOrderMapper;
import com.aarah.backend.order.mapper.AdminOrderStatusMapper;
import com.aarah.backend.order.repository.OrderRepository;
import com.aarah.backend.order.service.AdminOrderQueryService;
import com.aarah.backend.order.service.OrderService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Isolated admin order contract adapter; does not alter shared user DTO contracts.
 */
@Service
public class AdminOrderQueryServiceImpl implements AdminOrderQueryService {

    private final OrderService orderService;
    private final OrderRepository orderRepository;

    public AdminOrderQueryServiceImpl(OrderService orderService, OrderRepository orderRepository) {
        this.orderService = orderService;
        this.orderRepository = orderRepository;
    }

    @Override
    public AdminOrdersResponse getOrders(String statusUi,
                                         String search,
                                         String assigneeId,
                                         String dateRange,
                                         int pageUi,
                                         int pageSize) {
        int safePageSize = Math.max(1, pageSize);
        int backendPage = Math.max(0, pageUi - 1);
        String normalizedSearch = normalizeSearch(search);
        OrderStatus statusFilter = parseStatusFilter(statusUi);
        LocalDateTime fromDate = parseDateRangeStart(dateRange);
        // Assignment is not represented in the current order domain yet.
        String normalizedAssigneeId = normalizeAssigneeId(assigneeId);
        if (normalizedAssigneeId != null) {
            // Intentionally no-op to preserve current behavior until assignment is modeled.
        }

        Page<OrderResponse> page = orderService.getAllOrdersForAdmin(
                statusFilter, normalizedSearch, fromDate, PageRequest.of(backendPage, safePageSize)
        );

        List<AdminOrderDTO> mapped = new ArrayList<>();
        for (OrderResponse row : page.getContent()) {
            mapped.add(AdminOrderMapper.toAdmin(row));
        }

        AdminOrdersResponse out = new AdminOrdersResponse();
        out.setOrders(mapped);
        out.setTotal(page.getTotalElements());
        out.setStatusCounts(buildStatusCounts(statusFilter, normalizedSearch, fromDate));
        return out;
    }

    private Map<String, Long> buildStatusCounts(OrderStatus status, String search, LocalDateTime fromDate) {
        LinkedHashMap<String, Long> counts = new LinkedHashMap<>();
        counts.put("All", 0L);
        counts.put("Pending", 0L);
        counts.put("Confirmed", 0L);
        counts.put("Processing", 0L);
        counts.put("Fulfillment", 0L);
        counts.put("Packed", 0L);
        counts.put("Shipped", 0L);
        counts.put("Out for Delivery", 0L);
        counts.put("Delivered", 0L);
        counts.put("Cancelled", 0L);
        counts.put("Returned", 0L);

        long total = 0L;
        List<Object[]> rows = (search == null || search.isBlank())
                ? orderRepository.countByStatusForAdminFiltersNoSearch(status, fromDate)
                : orderRepository.countByStatusForAdminFilters(status, search, fromDate);
        for (Object[] row : rows) {
            if (row == null || row.length < 2 || !(row[0] instanceof OrderStatus rowStatus)) {
                continue;
            }
            long c = ((Number) row[1]).longValue();
            total += c;
            counts.put(AdminOrderStatusMapper.toUi(rowStatus), c);
        }
        counts.put("All", total);
        return counts;
    }

    private static String normalizeSearch(String search) {
        if (search == null) {
            return null;
        }
        String trimmed = search.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    private static OrderStatus parseStatusFilter(String statusUi) {
        if (statusUi == null || statusUi.isBlank()) {
            return null;
        }
        String normalized = statusUi.trim();
        if ("all".equalsIgnoreCase(normalized)) {
            return null;
        }
        try {
            return OrderStatus.valueOf(
                    normalized
                            .toUpperCase(Locale.ROOT)
                            .replace(' ', '_')
                            .replace('-', '_')
            );
        } catch (IllegalArgumentException ex) {
            return null;
        }
    }

    private static String normalizeAssigneeId(String assigneeId) {
        if (assigneeId == null) {
            return null;
        }
        String trimmed = assigneeId.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    private static LocalDateTime parseDateRangeStart(String dateRange) {
        if (dateRange == null || dateRange.isBlank() || "all".equalsIgnoreCase(dateRange)) {
            return null;
        }
        LocalDateTime now = LocalDateTime.now();
        return switch (dateRange.trim().toLowerCase()) {
            case "today" -> now.toLocalDate().atStartOfDay();
            case "last_7_days", "7d", "week" -> now.minusDays(7);
            case "last_30_days", "last_month", "30d", "month" -> now.minusDays(30);
            case "last_90_days", "90d" -> now.minusDays(90);
            default -> null;
        };
    }
}
