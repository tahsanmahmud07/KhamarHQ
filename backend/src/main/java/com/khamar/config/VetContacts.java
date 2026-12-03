package com.khamar.config;

/**
 * Veterinary contact hint from {@code config/vet-contacts.properties} (placeholder; a real vet directory is a later
 * feature). {@code hint-key} is an i18n key whose text receives the {@code helpline} value as argument 0.
 */
public final class VetContacts {

    public static final String RESOURCE = "config/vet-contacts.properties";

    private final String hintKey;
    private final String helpline;

    public VetContacts(AppConfig config) {
        this.hintKey = config.require("hint-key");
        this.helpline = config.require("helpline");
    }

    public static VetContacts load() {
        return new VetContacts(AppConfig.load(RESOURCE));
    }

    public String hintKey() {
        return hintKey;
    }

    public String helpline() {
        return helpline;
    }
}
