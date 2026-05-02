package com.aarah.backend.admin.controller;

import com.aarah.backend.admin.dto.AdminCustomerListResponse;
import com.aarah.backend.admin.dto.AdminCustomerPatchRequest;
import com.aarah.backend.admin.dto.AdminCustomerResponse;
import com.aarah.backend.admin.service.AdminCustomerService;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

/**
 * Admin customer management endpoints.
 */
@RestController
@PreAuthorize("hasAuthority('ROLE_ADMIN')")
@RequestMapping("/api/admin/customers")
public class AdminCustomerController {

    private final AdminCustomerService adminCustomerService;

    public AdminCustomerController(AdminCustomerService adminCustomerService) {
        this.adminCustomerService = adminCustomerService;
    }

    /**
     * Returns customers and dashboard aggregates (frontend Customer Manager contract).
     *
     * @param search optional search term
     * @param status status filter label
     * @param tier loyalty tier filter
     * @param tag tag filter (reserved)
     * @param sortBy sort key
     * @param page 1-based page number
     * @param pageSize page size
     * @return list response envelope
     */
    @GetMapping
    public AdminCustomerListResponse list(
            @RequestParam(required = false) String search,
            @RequestParam(defaultValue = "All") String status,
            @RequestParam(defaultValue = "All") String tier,
            @RequestParam(defaultValue = "All") String tag,
            @RequestParam(defaultValue = "newest") String sortBy,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int pageSize) {
        return adminCustomerService.getCustomers(search, status, tier, tag, sortBy, page, pageSize);
    }

    /**
     * Updates customer fields (identity and/or status).
     *
     * @param request patch payload
     * @return updated customer
     */
    @PatchMapping
    public AdminCustomerResponse patch(@Valid @RequestBody AdminCustomerPatchRequest request) {
        return adminCustomerService.patchCustomer(request);
    }

    /**
     * Soft deletes a customer.
     *
     * @param id customer id
     */
    @DeleteMapping("/{id}")
    public void delete(@PathVariable Long id) {
        adminCustomerService.deleteCustomer(id);
    }
}
