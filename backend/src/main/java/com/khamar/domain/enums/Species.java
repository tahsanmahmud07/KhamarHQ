package com.khamar.domain.enums;

import java.util.Locale;

/**
 * Animal species known to the system.
 * <p>
 * {@link #SHEEP} exists so the model is ready for a future version, but it is not
 * supported by the services yet ({@link #isSupported()} returns {@code false}).
 */
public enum Species {
    COW(true),
    GOAT(true),
    SHEEP(false);

    private final boolean supported;

    Species(boolean supported) {
        this.supported = supported;
    }

    /** @return {@code true} when the services of this version can handle the species. */
    public boolean isSupported() {
        return supported;
    }

    /** @return the lower-case prefix used for this species in configuration files, e.g. {@code cow}. */
    public String configKey() {
        return name().toLowerCase(Locale.ROOT);
    }
}
