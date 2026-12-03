package com.khamar.exception;

/**
 * Checked exception thrown by {@link com.khamar.ai.AIService} implementations when no answer is available
 * (missing API key, network failure, quota or local request limit exhausted). Callers must fall back to
 * rule-based text.
 */
public class AIException extends Exception {

    public AIException(String message) {
        super(message);
    }

    public AIException(String message, Throwable cause) {
        super(message, cause);
    }
}
