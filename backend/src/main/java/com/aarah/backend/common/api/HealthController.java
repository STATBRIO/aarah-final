package com.aarah.backend.common.api;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Health check controller.
 *
 * <p>
 * Used to verify backend availability.
 */
@RestController
public class HealthController {

    /**
     * Health endpoint.
     *
     * @return API response confirming backend is running
     */
    @GetMapping("/health")
    public ApiResponse<String> health() {

        return ApiResponse.success(
                "Backend is running",
                "AARAH backend service is healthy"
        );
    }
}