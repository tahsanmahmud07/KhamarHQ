package com.khamar.util;

import java.util.UUID;

/** Generates opaque string ids. */
public final class Ids {

    private Ids() {
    }

    /** @return a new random id. */
    public static String newId() {
        return UUID.randomUUID().toString();
    }
}
