package com.aarah.backend.admin.service;

import com.aarah.backend.admin.dto.AdminCustomerListResponse;
import com.aarah.backend.admin.dto.AdminCustomerPatchRequest;
import com.aarah.backend.admin.dto.AdminCustomerResponse;

/**
 * Admin customer operations.
 */
public interface AdminCustomerService {

    /**
     * Customer listing with pagination, filters, and dashboard aggregates (frontend contract).
     *
     * @param search optional text
     * @param status filter label ({@code All}, {@code Active}, {@code Blocked}, {@code Pending})
     * @param tier loyalty tier filter ({@code All} or tier name)
     * @param tag tag filter (ignored until tags are persisted)
     * @param sortBy frontend sort key
     * @param page 1-based page index
     * @param pageSize page size
     * @return list payload
     */
    AdminCustomerListResponse getCustomers(String search,
                                           String status,
                                           String tier,
                                           String tag,
                                           String sortBy,
                                           int page,
                                           int pageSize);

    /**
     * Updates customer fields from patch payload.
     *
     * @param request patch payload
     * @return updated customer
     */
    AdminCustomerResponse patchCustomer(AdminCustomerPatchRequest request);

    /**
     * Soft deletes a customer by blocking the account.
     *
     * @param id user id
     */
    void deleteCustomer(Long id);
}
