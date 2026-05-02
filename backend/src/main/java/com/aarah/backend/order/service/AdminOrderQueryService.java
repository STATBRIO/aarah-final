package com.aarah.backend.order.service;

import com.aarah.backend.order.dto.admin.AdminOrdersResponse;

/**
 * Admin-only order query contract for the frontend admin orders page.
 */
public interface AdminOrderQueryService {

    /**
     * Returns admin orders list payload in admin UI contract shape.
     *
     * @param statusUi status filter from UI (e.g. All, Pending, Shipped)
     * @param search optional search text
     * @param pageUi 1-based page from UI
     * @param pageSize page size
     * @return response payload
     */
    AdminOrdersResponse getOrders(String statusUi,
                                  String search,
                                  String assigneeId,
                                  String dateRange,
                                  int pageUi,
                                  int pageSize);
}
