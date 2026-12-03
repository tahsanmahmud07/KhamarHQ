package com.khamar.exception;

import java.util.Arrays;

/**
 * Base class for unchecked exceptions whose user-facing text comes from the i18n layer.
 * The exception carries a message key and arguments; the UI translates them with
 * {@link com.khamar.i18n.MessageSource}.
 */
public abstract class LocalizedException extends RuntimeException {

    private final String messageKey;
    private final transient Object[] args;

    protected LocalizedException(String messageKey, Object... args) {
        super(messageKey + (args == null || args.length == 0 ? "" : " " + Arrays.toString(args)));
        this.messageKey = messageKey;
        this.args = args == null ? new Object[0] : args.clone();
    }

    /** @return the i18n message key describing the problem. */
    public String getMessageKey() {
        return messageKey;
    }

    /** @return a copy of the message arguments. */
    public Object[] getArgs() {
        return args.clone();
    }
}
