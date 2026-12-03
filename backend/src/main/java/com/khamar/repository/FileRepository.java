package com.khamar.repository;

import com.fasterxml.jackson.databind.JavaType;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.khamar.domain.Identifiable;
import com.khamar.util.Json;
import com.khamar.util.Validation;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/**
 * Repository that stores all items as a JSON array in one file (bonus implementation). The full object graph
 * (for a {@link com.khamar.domain.Farm}: animals with their subtype, tasks, transactions) is written with Jackson.
 * Every call reads the file, so returned objects are fresh copies; changes must be saved explicitly.
 * Writes go to a temporary file that then replaces the original.
 */
public class FileRepository<T extends Identifiable> implements Repository<T> {

    private final Path file;
    private final ObjectMapper mapper;
    private final JavaType listType;

    public FileRepository(Path file, Class<T> type) {
        this(file, type, Json.newMapper());
    }

    public FileRepository(Path file, Class<T> type, ObjectMapper mapper) {
        this.file = Objects.requireNonNull(file, "file");
        this.mapper = Objects.requireNonNull(mapper, "mapper");
        this.listType = mapper.getTypeFactory().constructCollectionType(List.class, Objects.requireNonNull(type, "type"));
    }

    @Override
    public synchronized void save(T item) {
        Validation.requireNonNull(item, "item");
        Validation.requireNonBlank(item.getId(), "id");
        Map<String, T> all = readAll();
        all.put(item.getId(), item);
        writeAll(all);
    }

    @Override
    public synchronized Optional<T> findById(String id) {
        return id == null ? Optional.empty() : Optional.ofNullable(readAll().get(id));
    }

    @Override
    public synchronized List<T> findAll() {
        return List.copyOf(readAll().values());
    }

    @Override
    public synchronized void delete(String id) {
        if (id == null) {
            return;
        }
        Map<String, T> all = readAll();
        if (all.remove(id) != null) {
            writeAll(all);
        }
    }

    private Map<String, T> readAll() {
        Map<String, T> result = new LinkedHashMap<>();
        if (!Files.exists(file)) {
            return result;
        }
        try {
            List<T> items = mapper.readValue(file.toFile(), listType);
            for (T item : items) {
                result.put(item.getId(), item);
            }
            return result;
        } catch (IOException e) {
            throw new UncheckedIOException("Cannot read repository file " + file, e);
        }
    }

    private void writeAll(Map<String, T> all) {
        try {
            Path parent = file.toAbsolutePath().getParent();
            if (parent != null) {
                Files.createDirectories(parent);
            }
            Path tmp = file.resolveSibling(file.getFileName() + ".tmp");
            mapper.writerFor(listType).withDefaultPrettyPrinter().writeValue(tmp.toFile(), new ArrayList<>(all.values()));
            Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            throw new UncheckedIOException("Cannot write repository file " + file, e);
        }
    }
}
