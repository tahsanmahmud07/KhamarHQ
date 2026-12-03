package com.khamar.repository;

import com.khamar.domain.Identifiable;
import com.khamar.util.Validation;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** Default repository backed by a {@link Map}. Data is lost when the process stops. Thread-safe. */
public class InMemoryRepository<T extends Identifiable> implements Repository<T> {

    private final Map<String, T> items = new LinkedHashMap<>();

    @Override
    public synchronized void save(T item) {
        Validation.requireNonNull(item, "item");
        items.put(Validation.requireNonBlank(item.getId(), "id"), item);
    }

    @Override
    public synchronized Optional<T> findById(String id) {
        return id == null ? Optional.empty() : Optional.ofNullable(items.get(id));
    }

    @Override
    public synchronized List<T> findAll() {
        return List.copyOf(new ArrayList<>(items.values()));
    }

    @Override
    public synchronized void delete(String id) {
        if (id != null) {
            items.remove(id);
        }
    }
}
