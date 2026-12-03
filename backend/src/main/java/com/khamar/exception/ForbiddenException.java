package com.khamar.exception;

/** Thrown when an authenticated user tries to access a resource they do not own (HTTP 403). */
public class ForbiddenException extends LocalizedException {

    public ForbiddenException(String messageKey, Object... args) {
        super(messageKey, args);
    }
}
