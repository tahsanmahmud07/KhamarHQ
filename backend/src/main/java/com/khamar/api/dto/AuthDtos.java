package com.khamar.api.dto;

import java.util.List;

/** Auth and user request/response DTO records. */
public final class AuthDtos {

    private AuthDtos() {
    }

    public record RegisterRequest(String name, String email, String password) {
    }

    public record LoginRequest(String email, String password) {
    }

    public record UserDto(String id, String name, String email, String language, List<String> farmIds) {
    }

    public record AuthResponse(String token, UserDto user) {
    }

    public record LanguageUpdateRequest(String language) {
    }
}
