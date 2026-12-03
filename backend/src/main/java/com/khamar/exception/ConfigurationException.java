package com.khamar.exception;

/** Thrown at start-up when a configuration file or a required configuration key is missing or invalid (fail fast). */
public class ConfigurationException extends RuntimeException {

    public ConfigurationException(String message) {
        super(message);
    }

    public ConfigurationException(String message, Throwable cause) {
        super(message, cause);
    }
}
