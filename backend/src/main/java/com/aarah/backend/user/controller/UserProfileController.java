package com.aarah.backend.user.controller;

import com.aarah.backend.common.api.ApiResponse;
import com.aarah.backend.user.dto.UserResponse;
import com.aarah.backend.user.service.UserService;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Current user profile.
 */
@RestController
@RequestMapping("/api/user")
public class UserProfileController {

    private final UserService userService;

    public UserProfileController(UserService userService) {
        this.userService = userService;
    }

    @GetMapping("/me")
    public ApiResponse<UserResponse> me(Authentication authentication) {
        UserDetails userDetails = (UserDetails) authentication.getPrincipal();
        UserResponse response = userService.getUserByEmail(userDetails.getUsername());
        return ApiResponse.success("User profile fetched", response);
    }
}
