package com.khamar.exception;

/** Thrown when authentication is missing, invalid, or expired (HTTP 401). */
public class UnauthorizedException extends LocalizedException {

    public UnauthorizedException(String messageKey, Object... args) {
        super(messageKey, args);
    }
}
