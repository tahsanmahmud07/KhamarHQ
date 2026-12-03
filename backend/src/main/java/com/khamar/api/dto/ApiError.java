package com.khamar.api.dto;

/** Standard JSON error object inside {@link ApiResponse}. */
public record ApiError(String code, String message) {
}
