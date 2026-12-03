package com.khamar.exception;

/** Thrown when login rate limits are exceeded (HTTP 429). */
public class TooManyAttemptsException extends LocalizedException {

    public TooManyAttemptsException(String messageKey, Object... args) {
        super(messageKey, args);
    }
}
