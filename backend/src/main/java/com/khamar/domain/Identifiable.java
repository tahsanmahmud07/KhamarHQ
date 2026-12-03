package com.khamar.domain;

/** An entity with a stable string id; required by {@link com.khamar.repository.Repository}. */
public interface Identifiable {

    String getId();
}
