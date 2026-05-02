package com.aarah.backend.admin.controller;

import com.aarah.backend.discount.dto.DiscountPatchRequest;
import com.aarah.backend.discount.dto.DiscountRequest;
import com.aarah.backend.discount.dto.DiscountResponse;
import com.aarah.backend.discount.service.DiscountService;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * Coupon CRUD.
 */
@RestController
@PreAuthorize("hasAuthority('ROLE_ADMIN')")
@RequestMapping("/api/admin/discounts")
public class AdminDiscountController {

    private final DiscountService discountService;

    public AdminDiscountController(DiscountService discountService) {
        this.discountService = discountService;
    }

    @GetMapping
    public List<DiscountResponse> list() {
        return discountService.listAll();
    }

    @PostMapping
    public DiscountResponse create(@Valid @RequestBody DiscountRequest request) {
        return discountService.create(request);
    }

    @PatchMapping
    public DiscountResponse patch(@Valid @RequestBody DiscountPatchRequest request) {
        return discountService.patch(request);
    }

    @DeleteMapping
    public void delete(@RequestParam("id") Long id) {
        discountService.delete(id);
    }
}
