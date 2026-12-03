package com.khamar.exception;

/** Thrown when a requested entity id cannot be found (HTTP 404). */
public class NotFoundException extends LocalizedException {

    public NotFoundException(String messageKey, Object... args) {
        super(messageKey, args);
    }
}
