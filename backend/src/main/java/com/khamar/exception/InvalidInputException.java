package com.khamar.exception;

/** Thrown when a caller passes invalid input to a domain object or service. */
public class InvalidInputException extends LocalizedException {

    public InvalidInputException(String messageKey, Object... args) {
        super(messageKey, args);
    }
}
