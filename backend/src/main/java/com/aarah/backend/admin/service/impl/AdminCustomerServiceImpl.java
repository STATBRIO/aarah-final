package com.aarah.backend.admin.service.impl;

import com.aarah.backend.admin.dto.AdminCustomerListResponse;
import com.aarah.backend.admin.dto.AdminCustomerPatchRequest;
import com.aarah.backend.admin.dto.AdminCustomerResponse;
import com.aarah.backend.admin.dto.AdminCustomerStatsResponse;
import com.aarah.backend.admin.dto.AdminCustomerTopSpender;
import com.aarah.backend.admin.service.AdminCustomerService;
import com.aarah.backend.exception.ResourceNotFoundException;
import com.aarah.backend.order.repository.OrderRepository;
import com.aarah.backend.user.entity.User;
import com.aarah.backend.user.enums.UserStatus;
import com.aarah.backend.user.repository.UserRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.core.type.TypeReference;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;

/**
 * Default implementation for admin customer features.
 */
@Service
public class AdminCustomerServiceImpl implements AdminCustomerService {

    private static final DateTimeFormatter ISO = DateTimeFormatter.ISO_LOCAL_DATE_TIME;
    private static final ObjectMapper MAPPER = new ObjectMapper();

    private static final BigDecimal SILVER_MIN = new BigDecimal("5000");
    private static final BigDecimal GOLD_MIN = new BigDecimal("20000");
    private static final BigDecimal PLATINUM_MIN = new BigDecimal("50000");

    private final UserRepository userRepository;
    private final OrderRepository orderRepository;

    public AdminCustomerServiceImpl(UserRepository userRepository, OrderRepository orderRepository) {
        this.userRepository = userRepository;
        this.orderRepository = orderRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public AdminCustomerListResponse getCustomers(String search,
                                                  String status,
                                                  String tier,
                                                  String tag,
                                                  String sortBy,
                                                  int page,
                                                  int pageSize) {
        String q = normalizeSearch(search);
        UserStatus statusFilter = parseStatusFilter(status);
        String tierFilter = tier == null ? "All" : tier;
        String sort = sortBy == null || sortBy.isBlank() ? "newest" : sortBy;
        int pageIdx = Math.max(0, page - 1);
        int size = Math.max(1, Math.min(pageSize, 200));

        AdminCustomerListResponse out = new AdminCustomerListResponse();
        attachDashboard(out);

        boolean needsMemory = !"All".equalsIgnoreCase(tierFilter)
                || "spend_hi".equals(sort)
                || "spend_lo".equals(sort)
                || "orders_hi".equals(sort)
                || "recent".equals(sort);

        if (needsMemory) {
            List<User> all = userRepository.findCustomersList(q, statusFilter);
            List<Long> ids = all.stream().map(User::getId).toList();
            Map<Long, OrderAgg> agg = loadAggs(ids);
            List<User> filtered = new ArrayList<>();
            for (User u : all) {
                String derivedTier = tierFromSpend(agg.get(u.getId()).spend);
                String finalTier = (u.getLoyaltyTier() != null && !u.getLoyaltyTier().isBlank()) ? u.getLoyaltyTier() : derivedTier;
                if (tierMatches(tierFilter, finalTier)) {
                    filtered.add(u);
                }
            }
            filtered.sort(customerSort(sort, agg));
            long total = filtered.size();
            int from = Math.min(pageIdx * size, filtered.size());
            int to = Math.min(from + size, filtered.size());
            List<AdminCustomerResponse> slice = new ArrayList<>();
            for (int i = from; i < to; i++) {
                User u = filtered.get(i);
                slice.add(toResponse(u, agg.get(u.getId())));
            }
            out.setCustomers(slice);
            out.setTotal(total);
        } else {
            Sort springSort = springSortFor(sort);
            Page<User> pg = userRepository.findCustomers(q, statusFilter, PageRequest.of(pageIdx, size, springSort));
            List<Long> pageIds = pg.getContent().stream().map(User::getId).toList();
            Map<Long, OrderAgg> agg = loadAggs(pageIds);
            List<AdminCustomerResponse> customers = pg.getContent().stream()
                    .map(u -> toResponse(u, agg.get(u.getId())))
                    .toList();
            out.setCustomers(customers);
            out.setTotal(pg.getTotalElements());
        }

        return out;
    }

    @Override
    @Transactional
    public AdminCustomerResponse patchCustomer(AdminCustomerPatchRequest request) {
        User user = userRepository.findById(request.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Customer not found"));

        // Support both combined 'name' field (legacy) and separate firstName/lastName (frontend)
        if (request.getFirstName() != null && !request.getFirstName().isBlank()) {
            user.setFirstName(request.getFirstName().trim());
        }
        if (request.getLastName() != null) {
            user.setLastName(request.getLastName().trim());
        }
        if (request.getName() != null && !request.getName().isBlank()) {
            String[] parts = request.getName().trim().split("\\s+", 2);
            user.setFirstName(parts[0]);
            user.setLastName(parts.length > 1 ? parts[1] : "");
        }
        if (request.getEmail() != null && !request.getEmail().isBlank()) {
            user.setEmail(request.getEmail().trim().toLowerCase(Locale.ROOT));
        }
        if (request.getStatus() != null && !request.getStatus().isBlank()) {
            user.setStatus(parseDisplayStatus(request.getStatus()));
        }
        if (request.getPhone() != null) {
            user.setPhoneNumber(request.getPhone().trim());
        }
        if (request.getAltPhone() != null) {
            user.setAltPhone(request.getAltPhone().trim());
        }
        if (request.getGender() != null) {
            user.setGender(request.getGender().trim());
        }
        if (request.getDob() != null) {
            user.setDob(request.getDob().trim());
        }
        if (request.getLoyaltyTier() != null) {
            user.setLoyaltyTier(request.getLoyaltyTier().trim());
        }
        try {
            if (request.getTags() != null) {
                user.setTags(MAPPER.writeValueAsString(request.getTags()));
            }
            if (request.getNotes() != null) {
                user.setNotesJson(MAPPER.writeValueAsString(request.getNotes()));
            }
        } catch (Exception e) {
            // Ignore serialization errors
        }

        user = userRepository.save(user);
        Map<Long, OrderAgg> agg = loadAggs(List.of(user.getId()));
        return toResponse(user, agg.get(user.getId()));
    }

    @Override
    @Transactional
    public void deleteCustomer(Long id) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Customer not found"));
        user.setStatus(UserStatus.BLOCKED);
        userRepository.save(user);
    }

    private void attachDashboard(AdminCustomerListResponse out) {
        long totalUsers = userRepository.countByRoleName("USER");
        LinkedHashMap<String, Long> statusCounts = new LinkedHashMap<>();
        statusCounts.put("All", totalUsers);
        statusCounts.put("Active", userRepository.countCustomersByStatus(UserStatus.ACTIVE));
        statusCounts.put("Blocked", userRepository.countCustomersByStatus(UserStatus.BLOCKED));
        statusCounts.put("Pending", userRepository.countCustomersByStatus(UserStatus.PENDING_VERIFICATION));
        out.setStatusCounts(statusCounts);

        List<Long> allIds = userRepository.findAllCustomerUserIds();
        Map<Long, OrderAgg> allAgg = loadAggs(allIds);
        LinkedHashMap<String, Long> tierCounts = new LinkedHashMap<>();
        tierCounts.put("Platinum", 0L);
        tierCounts.put("Gold", 0L);
        tierCounts.put("Silver", 0L);
        tierCounts.put("Bronze", 0L);
        LinkedHashMap<String, Long> tierBreakdown = new LinkedHashMap<>();
        tierBreakdown.put("Platinum", 0L);
        tierBreakdown.put("Gold", 0L);
        tierBreakdown.put("Silver", 0L);
        tierBreakdown.put("Bronze", 0L);
        for (Long id : allIds) {
            User u = userRepository.findById(id).orElse(null);
            String derivedTier = tierFromSpend(allAgg.get(id).spend);
            String finalTier = (u != null && u.getLoyaltyTier() != null && !u.getLoyaltyTier().isBlank()) ? u.getLoyaltyTier() : derivedTier;
            tierCounts.merge(finalTier, 1L, Long::sum);
            tierBreakdown.merge(finalTier, 1L, Long::sum);
        }
        out.setTierCounts(tierCounts);

        LocalDateTime monthStart = LocalDate.now().withDayOfMonth(1).atStartOfDay();
        BigDecimal totalRevenue = orderRepository.sumTotalRevenueExcludingCancelled();
        if (totalRevenue == null) {
            totalRevenue = BigDecimal.ZERO;
        }
        BigDecimal avgLtv = totalUsers > 0
                ? totalRevenue.divide(BigDecimal.valueOf(totalUsers), 2, RoundingMode.HALF_UP)
                : BigDecimal.ZERO;

        AdminCustomerStatsResponse stats = new AdminCustomerStatsResponse();
        stats.setTotal(totalUsers);
        stats.setActive(userRepository.countCustomersByStatus(UserStatus.ACTIVE));
        stats.setBlocked(userRepository.countCustomersByStatus(UserStatus.BLOCKED));
        stats.setPending(userRepository.countCustomersByStatus(UserStatus.PENDING_VERIFICATION));
        stats.setNewThisMonth(userRepository.countCustomersCreatedSince(monthStart));
        stats.setTotalRevenue(totalRevenue.setScale(2, RoundingMode.HALF_UP));
        stats.setAvgLTV(avgLtv);
        stats.setTierBreakdown(tierBreakdown);
        stats.setTopSpenders(buildTopSpenders());
        out.setStats(stats);
    }

    private List<AdminCustomerTopSpender> buildTopSpenders() {
        List<Object[]> rows = orderRepository.findTopSpendingCustomers(PageRequest.of(0, 5));
        List<AdminCustomerTopSpender> list = new ArrayList<>();
        if (rows == null) {
            return list;
        }
        for (Object[] row : rows) {
            Long id = (Long) row[0];
            String name = row[1] != null ? row[1].toString() : "";
            BigDecimal spend = row[2] instanceof BigDecimal b ? b : BigDecimal.ZERO;
            String tier = tierFromSpend(spend);
            list.add(new AdminCustomerTopSpender(String.valueOf(id), name, spend.setScale(2, RoundingMode.HALF_UP), tier));
        }
        return list;
    }

    private Map<Long, OrderAgg> loadAggs(Collection<Long> ids) {
        Map<Long, OrderAgg> map = new HashMap<>();
        if (ids == null || ids.isEmpty()) {
            return map;
        }
        for (Long id : ids) {
            map.put(id, new OrderAgg());
        }
        for (Object[] row : orderRepository.sumNonCancelledTotalsGroupedByUserId(ids)) {
            Long uid = (Long) row[0];
            BigDecimal sum = row[1] instanceof BigDecimal b ? b : BigDecimal.ZERO;
            if (map.containsKey(uid)) {
                map.get(uid).spend = sum != null ? sum : BigDecimal.ZERO;
            }
        }
        for (Object[] row : orderRepository.countOrdersGroupedByUserId(ids)) {
            Long uid = (Long) row[0];
            long cnt = row[1] instanceof Long l ? l : ((Number) row[1]).longValue();
            if (map.containsKey(uid)) {
                map.get(uid).orders = (int) Math.min(cnt, Integer.MAX_VALUE);
            }
        }
        for (Object[] row : orderRepository.countCancelledOrdersGroupedByUserId(ids)) {
            Long uid = (Long) row[0];
            long cnt = row[1] instanceof Long l ? l : ((Number) row[1]).longValue();
            if (map.containsKey(uid)) {
                map.get(uid).cancelled = (int) Math.min(cnt, Integer.MAX_VALUE);
            }
        }
        for (Object[] row : orderRepository.maxOrderCreatedAtGroupedByUserId(ids)) {
            Long uid = (Long) row[0];
            LocalDateTime at = (LocalDateTime) row[1];
            if (map.containsKey(uid)) {
                map.get(uid).lastOrderAt = at;
            }
        }
        return map;
    }

    private AdminCustomerResponse toResponse(User u, OrderAgg a) {
        OrderAgg agg = a != null ? a : new OrderAgg();
        
        String derivedTier = tierFromSpend(agg.spend);
        String finalTier = (u.getLoyaltyTier() != null && !u.getLoyaltyTier().isBlank()) ? u.getLoyaltyTier() : derivedTier;

        AdminCustomerResponse r = AdminCustomerResponse.build(
                String.valueOf(u.getId()),
                nz(u.getFirstName()),
                nz(u.getLastName()),
                nz(u.getEmail()),
                nz(u.getPhoneNumber()),
                displayStatus(u.getStatus()),
                finalTier,
                pointsFromSpend(agg.spend),
                agg.spend,
                agg.orders,
                agg.cancelled,
                lastActiveIso(u, agg.lastOrderAt),
                u.getCreatedAt() != null ? u.getCreatedAt().format(ISO) : "",
                "Web"
        );
        r.setAltPhone(nz(u.getAltPhone()));
        r.setGender(nz(u.getGender()));
        r.setDob(nz(u.getDob()));
        
        try {
            if (u.getTags() != null && !u.getTags().isBlank()) {
                r.setTags(MAPPER.readValue(u.getTags(), new TypeReference<List<String>>() {}));
            }
            if (u.getNotesJson() != null && !u.getNotesJson().isBlank()) {
                r.setNotes(MAPPER.readValue(u.getNotesJson(), new TypeReference<List<Object>>() {}));
            }
        } catch (Exception e) {
            // fallback to empty lists set in build()
        }

        return r;
    }

    private static String nz(String s) {
        return s == null ? "" : s;
    }

    private static String displayStatus(UserStatus s) {
        if (s == null) {
            return "";
        }
        return switch (s) {
            case ACTIVE -> "Active";
            case BLOCKED -> "Blocked";
            case PENDING_VERIFICATION -> "Pending";
        };
    }

    private static UserStatus parseDisplayStatus(String display) {
        if (display == null) {
            return UserStatus.PENDING_VERIFICATION;
        }
        return switch (display.trim()) {
            case "Active" -> UserStatus.ACTIVE;
            case "Blocked" -> UserStatus.BLOCKED;
            case "Pending" -> UserStatus.PENDING_VERIFICATION;
            default -> UserStatus.PENDING_VERIFICATION;
        };
    }

    private static UserStatus parseStatusFilter(String status) {
        if (status == null || status.isBlank() || "All".equalsIgnoreCase(status)) {
            return null;
        }
        return switch (status.trim()) {
            case "Active" -> UserStatus.ACTIVE;
            case "Blocked" -> UserStatus.BLOCKED;
            case "Pending" -> UserStatus.PENDING_VERIFICATION;
            default -> null;
        };
    }

    private static String normalizeSearch(String search) {
        if (search == null) {
            return null;
        }
        String t = search.trim();
        return t.isEmpty() ? null : t;
    }

    private static boolean tierMatches(String filter, String derivedTier) {
        if (filter == null || "All".equalsIgnoreCase(filter)) {
            return true;
        }
        return filter.equalsIgnoreCase(derivedTier);
    }

    private static String tierFromSpend(BigDecimal spend) {
        BigDecimal s = spend != null ? spend : BigDecimal.ZERO;
        if (s.compareTo(PLATINUM_MIN) >= 0) {
            return "Platinum";
        }
        if (s.compareTo(GOLD_MIN) >= 0) {
            return "Gold";
        }
        if (s.compareTo(SILVER_MIN) >= 0) {
            return "Silver";
        }
        return "Bronze";
    }

    private static int pointsFromSpend(BigDecimal spend) {
        if (spend == null) {
            return 0;
        }
        try {
            int p = spend.setScale(0, RoundingMode.DOWN).intValueExact();
            return Math.min(p, Integer.MAX_VALUE / 4);
        } catch (ArithmeticException ex) {
            return Integer.MAX_VALUE / 4;
        }
    }

    private static String lastActiveIso(User u, LocalDateTime lastOrderAt) {
        LocalDateTime best = null;
        if (lastOrderAt != null) {
            best = lastOrderAt;
        }
        if (u.getUpdatedAt() != null && (best == null || u.getUpdatedAt().isAfter(best))) {
            best = u.getUpdatedAt();
        }
        if (u.getCreatedAt() != null && (best == null || u.getCreatedAt().isAfter(best))) {
            best = u.getCreatedAt();
        }
        return best != null ? best.format(ISO) : "";
    }

    private static LocalDateTime lastActiveTime(User u, OrderAgg agg) {
        LocalDateTime lastOrderAt = agg != null ? agg.lastOrderAt : null;
        LocalDateTime best = lastOrderAt;
        if (u.getUpdatedAt() != null && (best == null || u.getUpdatedAt().isAfter(best))) {
            best = u.getUpdatedAt();
        }
        if (u.getCreatedAt() != null && (best == null || u.getCreatedAt().isAfter(best))) {
            best = u.getCreatedAt();
        }
        return best;
    }

    private static Sort springSortFor(String sortBy) {
        return switch (sortBy) {
            case "oldest" -> Sort.by(Sort.Direction.ASC, "createdAt");
            case "name_az" -> Sort.by(Sort.Direction.ASC, "firstName", "lastName");
            default -> Sort.by(Sort.Direction.DESC, "createdAt");
        };
    }

    private Comparator<User> customerSort(String sortBy, Map<Long, OrderAgg> agg) {
        Comparator<User> idTie = Comparator.comparing(User::getId);
        return switch (sortBy) {
            case "oldest" -> Comparator
                    .<User, LocalDateTime>comparing(User::getCreatedAt, Comparator.nullsLast(Comparator.naturalOrder()))
                    .thenComparing(idTie);
            case "name_az" -> Comparator
                    .comparing((User u) -> nz(u.getFirstName()).toLowerCase(Locale.ROOT))
                    .thenComparing(u -> nz(u.getLastName()).toLowerCase(Locale.ROOT))
                    .thenComparing(idTie);
            case "spend_hi" -> Comparator
                    .<User, BigDecimal>comparing(u -> agg.get(u.getId()).spend)
                    .reversed()
                    .thenComparing(idTie);
            case "spend_lo" -> Comparator
                    .comparing((User u) -> agg.get(u.getId()).spend)
                    .thenComparing(idTie);
            case "orders_hi" -> Comparator
                    .<User, Integer>comparing(u -> agg.get(u.getId()).orders)
                    .reversed()
                    .thenComparing(idTie);
            case "recent" -> Comparator
                    .<User, LocalDateTime>comparing(u -> lastActiveTime(u, agg.get(u.getId())),
                            Comparator.nullsLast(Comparator.naturalOrder()))
                    .reversed()
                    .thenComparing(idTie);
            default -> Comparator
                    .<User, LocalDateTime>comparing(User::getCreatedAt, Comparator.nullsLast(Comparator.naturalOrder()))
                    .reversed()
                    .thenComparing(idTie);
        };
    }

    private static final class OrderAgg {
        private BigDecimal spend = BigDecimal.ZERO;
        private int orders;
        private int cancelled;
        private LocalDateTime lastOrderAt;
    }
}
