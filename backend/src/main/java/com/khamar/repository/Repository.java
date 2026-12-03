package com.khamar.repository;

import com.khamar.domain.Identifiable;

import java.util.List;
import java.util.Optional;

/**
 * Storage abstraction. The persistence unit for farm data is the whole {@link com.khamar.domain.Farm} aggregate.
 *
 * @param <T> entity type exposing its id through {@link Identifiable}
 */
public interface Repository<T extends Identifiable> {

    /** Inserts or replaces the item with the same id. */
    void save(T item);

    Optional<T> findById(String id);

    List<T> findAll();

    /** Deletes the item with the id; unknown ids are ignored. */
    void delete(String id);
}
