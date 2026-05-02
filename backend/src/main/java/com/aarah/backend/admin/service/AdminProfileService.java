package com.aarah.backend.admin.service;

import com.aarah.backend.admin.dto.AdminPasswordChangeRequest;
import com.aarah.backend.admin.dto.AdminProfilePatchRequest;
import com.aarah.backend.admin.dto.AdminProfileResponse;

/**
 * Admin self profile service.
 */
public interface AdminProfileService {

    /**
     * Fetches profile for authenticated admin.
     *
     * @param email principal email
     * @return profile
     */
    AdminProfileResponse getProfile(String email);

    /**
     * Patches profile for authenticated admin.
     *
     * @param email principal email
     * @param request patch payload
     * @return updated profile
     */
    AdminProfileResponse patchProfile(String email, AdminProfilePatchRequest request);

    /**
     * Changes admin password.
     *
     * @param email principal email
     * @param request password payload
     */
    void changePassword(String email, AdminPasswordChangeRequest request);
}
