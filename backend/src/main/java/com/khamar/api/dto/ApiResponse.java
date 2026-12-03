package com.khamar.api.dto;

/** Universal JSON envelope: {@code {"data": ..., "error": null}} or {@code {"data": ..., "error": {"code": "...", "message": "..."}}}. */
public record ApiResponse<T>(T data, ApiError error) {

    public static <T> ApiResponse<T> ok(T data) {
        return new ApiResponse<>(data, null);
    }

    public static ApiResponse<Void> error(String code, String message) {
        return new ApiResponse<>(null, new ApiError(code, message));
    }

    public static <T> ApiResponse<T> errorWithData(T data, String code, String message) {
        return new ApiResponse<>(data, new ApiError(code, message));
    }
}
