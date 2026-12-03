package com.khamar.service;

import com.khamar.domain.enums.Species;
import com.khamar.exception.UnsupportedSpeciesException;

/** Rejects species that this version does not support (for example SHEEP). */
final class SpeciesSupport {

    private SpeciesSupport() {
    }

    static Species requireSupported(Species species) {
        if (species == null || !species.isSupported()) {
            throw new UnsupportedSpeciesException(species);
        }
        return species;
    }
}
