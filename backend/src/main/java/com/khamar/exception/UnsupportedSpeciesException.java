package com.khamar.exception;

import com.khamar.domain.enums.Species;
import com.khamar.i18n.MessageKeys;

/** Thrown when a service is asked to handle a species that this version does not support (for example SHEEP). */
public class UnsupportedSpeciesException extends LocalizedException {

    private final Species species;

    public UnsupportedSpeciesException(Species species) {
        super(MessageKeys.ERROR_SPECIES_UNSUPPORTED, String.valueOf(species));
        this.species = species;
    }

    /** @return the rejected species (may be {@code null} if none was given). */
    public Species getSpecies() {
        return species;
    }
}
