package com.aarah.backend.admin.controller;

import com.aarah.backend.admin.dto.AdminPasswordChangeRequest;
import com.aarah.backend.admin.dto.AdminProfilePatchRequest;
import com.aarah.backend.admin.dto.AdminProfileResponse;
import com.aarah.backend.admin.service.AdminProfileService;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

/**
 * Admin profile endpoints.
 */
@RestController
@PreAuthorize("hasAuthority('ROLE_ADMIN')")
@RequestMapping("/api/admin/profile")
public class AdminProfileController {

    private final AdminProfileService adminProfileService;

    public AdminProfileController(AdminProfileService adminProfileService) {
        this.adminProfileService = adminProfileService;
    }

    /**
     * Fetches authenticated admin profile.
     *
     * @param authentication auth principal
     * @return profile response
     */
    @GetMapping
    public AdminProfileResponse get(Authentication authentication) {
        return adminProfileService.getProfile(authentication.getName());
    }

    /**
     * Updates authenticated admin profile.
     *
     * @param authentication auth principal
     * @param request patch payload
     * @return updated profile
     */
    @PatchMapping
    public AdminProfileResponse patch(Authentication authentication,
                                      @Valid @RequestBody AdminProfilePatchRequest request) {
        return adminProfileService.patchProfile(authentication.getName(), request);
    }

    /**
     * Changes authenticated admin password.
     *
     * @param authentication auth principal
     * @param request change password payload
     */
    @PostMapping("/password")
    public void password(Authentication authentication,
                         @Valid @RequestBody AdminPasswordChangeRequest request) {
        adminProfileService.changePassword(authentication.getName(), request);
    }
}
