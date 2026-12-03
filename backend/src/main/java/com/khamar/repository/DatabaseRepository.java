package com.khamar.repository;

import com.khamar.domain.Identifiable;

import java.util.List;
import java.util.Optional;

/** Placeholder for a future database-backed repository. Every method throws {@link UnsupportedOperationException}. */
public class DatabaseRepository<T extends Identifiable> implements Repository<T> {

    private static final String MESSAGE = "Planned: database support";

    @Override
    public void save(T item) {
        throw new UnsupportedOperationException(MESSAGE);
    }

    @Override
    public Optional<T> findById(String id) {
        throw new UnsupportedOperationException(MESSAGE);
    }

    @Override
    public List<T> findAll() {
        throw new UnsupportedOperationException(MESSAGE);
    }

    @Override
    public void delete(String id) {
        throw new UnsupportedOperationException(MESSAGE);
    }
}
