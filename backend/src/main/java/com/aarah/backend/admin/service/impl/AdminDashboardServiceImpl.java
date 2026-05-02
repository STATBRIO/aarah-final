package com.aarah.backend.admin.service.impl;

import com.aarah.backend.admin.dto.AdminDashboardResponse;
import com.aarah.backend.admin.dto.RevenuePointResponse;
import com.aarah.backend.admin.dto.TopProductResponse;
import com.aarah.backend.admin.service.AdminDashboardService;
import com.aarah.backend.order.dto.OrderResponse;
import com.aarah.backend.order.enums.OrderStatus;
import com.aarah.backend.order.mapper.OrderMapper;
import com.aarah.backend.order.repository.OrderItemRepository;
import com.aarah.backend.order.repository.OrderRepository;
import com.aarah.backend.user.repository.UserRepository;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.sql.Date;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Collectors;

/**
 * Aggregates order and customer data for admin dashboard.
 */
@Service
public class AdminDashboardServiceImpl implements AdminDashboardService {

    private final OrderRepository orderRepository;
    private final OrderItemRepository orderItemRepository;
    private final UserRepository userRepository;

    public AdminDashboardServiceImpl(OrderRepository orderRepository,
                                     OrderItemRepository orderItemRepository,
                                     UserRepository userRepository) {
        this.orderRepository = orderRepository;
        this.orderItemRepository = orderItemRepository;
        this.userRepository = userRepository;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public AdminDashboardResponse getDashboard(String range) {
        LocalDateTime start = startOfRange(range);

        var ordersPage = orderRepository.searchForAdminNoSearch(null, null, PageRequest.of(0, 100000));
        var orders = ordersPage.getContent().stream()
                .filter(o -> o.getCreatedAt() != null && !o.getCreatedAt().isBefore(start))
                .toList();

        BigDecimal revenue = orders.stream()
                .filter(o -> o.getStatus() != OrderStatus.CANCELLED)
                .map(o -> o.getTotalAmount() != null ? o.getTotalAmount() : BigDecimal.ZERO)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        List<OrderResponse> recent = orderRepository.findRecent(PageRequest.of(0, 5)).getContent()
                .stream()
                .map(o -> OrderMapper.toResponse(o, orderItemRepository.findByOrder(o)))
                .toList();

        List<TopProductResponse> topProducts = orderItemRepository.topProducts().stream()
                .limit(5)
                .map(r -> new TopProductResponse(
                        ((Number) r[0]).longValue(),
                        (String) r[1],
                        ((Number) r[2]).longValue()))
                .toList();

        Map<LocalDate, BigDecimal> revenueByDay = new TreeMap<>();
        for (Object[] row : orderRepository.revenueByDaySince(start)) {
            LocalDate d;
            if (row[0] instanceof Date sd) {
                d = sd.toLocalDate();
            } else if (row[0] instanceof LocalDate ld) {
                d = ld;
            } else {
                d = LocalDate.parse(row[0].toString());
            }
            BigDecimal amt = row[1] instanceof BigDecimal b ? b : BigDecimal.valueOf(((Number) row[1]).doubleValue());
            revenueByDay.put(d, amt);
        }
        List<RevenuePointResponse> chart = revenueByDay.entrySet().stream()
                .map(e -> new RevenuePointResponse(e.getKey().toString(), e.getValue()))
                .collect(Collectors.toList());

        var allOrders = ordersPage.getContent();
        var usersInPeriod = orders.stream()
                .map(o -> o.getUser() != null ? o.getUser().getId() : null)
                .filter(id -> id != null)
                .distinct()
                .collect(Collectors.toSet());

        long newCount = 0;
        long returningCount = 0;

        for (Long userId : usersInPeriod) {
            boolean hasPriorOrder = allOrders.stream()
                    .anyMatch(o -> o.getUser() != null && 
                                   o.getUser().getId().equals(userId) && 
                                   o.getCreatedAt() != null && 
                                   o.getCreatedAt().isBefore(start));
            if (hasPriorOrder) {
                returningCount++;
            } else {
                newCount++;
            }
        }

        long totalPeriodCustomers = newCount + returningCount;
        double newPct = totalPeriodCustomers > 0 ? (double) newCount / totalPeriodCustomers * 100 : 0;
        double returningPct = totalPeriodCustomers > 0 ? (double) returningCount / totalPeriodCustomers * 100 : 0;

        java.util.Map<String, Double> customerSplit = java.util.Map.of(
                "new", Math.round(newPct * 100.0) / 100.0,
                "returning", Math.round(returningPct * 100.0) / 100.0
        );

        return new AdminDashboardResponse(
                revenue,
                orders.size(),
                userRepository.countByRoleName("USER"),
                recent,
                topProducts,
                chart,
                customerSplit
        );
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public byte[] exportCsv(String range) {
        AdminDashboardResponse d = getDashboard(range);
        StringBuilder sb = new StringBuilder();
        sb.append("metric,value\n");
        sb.append("totalRevenue,").append(d.getTotalRevenue()).append('\n');
        sb.append("totalOrders,").append(d.getTotalOrders()).append('\n');
        sb.append("totalCustomers,").append(d.getTotalCustomers()).append('\n');
        sb.append('\n');
        sb.append("topProducts\n");
        sb.append("productId,productName,quantitySold\n");
        for (TopProductResponse p : d.getTopProducts()) {
            sb.append(p.getProductId()).append(',')
                    .append(csv(p.getProductName())).append(',')
                    .append(p.getQuantitySold()).append('\n');
        }
        sb.append('\n');
        sb.append("revenueChart\n");
        sb.append("label,revenue\n");
        for (RevenuePointResponse p : d.getRevenueChart()) {
            sb.append(csv(p.getLabel())).append(',').append(p.getRevenue()).append('\n');
        }
        return sb.toString().getBytes(StandardCharsets.UTF_8);
    }

    private LocalDateTime startOfRange(String raw) {
        String range = raw == null ? "30d" : raw.trim().toLowerCase(Locale.ROOT);
        LocalDateTime now = LocalDateTime.now();
        return switch (range) {
            case "today" -> now.toLocalDate().atStartOfDay();
            case "7d" -> now.minusDays(7);
            case "30d" -> now.minusDays(30);
            case "90d" -> now.minusDays(90);
            case "12m" -> now.minus(12, ChronoUnit.MONTHS);
            default -> now.minusDays(30);
        };
    }

    private String csv(String in) {
        if (in == null) {
            return "";
        }
        String escaped = in.replace("\"", "\"\"");
        return "\"" + escaped + "\"";
    }
}
