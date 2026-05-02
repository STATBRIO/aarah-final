package com.aarah.backend.common.api;

/**
 * Generic API response wrapper used across the application.
 *
 * <p>
 * This class standardizes all API responses returned from controllers.
 * It ensures consistency in success and error responses.
 * </p>
 *
 * @param <T> the type of the response payload
 */
public class ApiResponse<T> {

    private boolean success;
    private String message;
    private T data;

    public ApiResponse() {
    }

    public ApiResponse(boolean success, String message, T data) {
        this.success = success;
        this.message = message;
        this.data = data;
    }

    /**
     * Creates a successful API response.
     *
     * @param message success message
     * @param data response payload
     * @param <T> response type
     * @return ApiResponse instance
     */
    public static <T> ApiResponse<T> success(String message, T data) {
        return new ApiResponse<>(true, message, data);
    }

    /**
     * Creates an error API response.
     *
     * @param message error message
     * @param data additional error details
     * @param <T> response type
     * @return ApiResponse instance representing failure
     */
    public static <T> ApiResponse<T> error(String message, T data) {
        return new ApiResponse<>(false, message, data);
    }

    public boolean isSuccess() {
        return success;
    }

    public void setSuccess(boolean success) {
        this.success = success;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }

    public T getData() {
        return data;
    }

    public void setData(T data) {
        this.data = data;
    }
}