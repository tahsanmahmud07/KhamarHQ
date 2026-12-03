package com.khamar.domain;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.khamar.domain.enums.Language;
import com.khamar.exception.InvalidInputException;
import com.khamar.i18n.MessageKeys;
import com.khamar.util.Ids;
import com.khamar.util.Validation;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.regex.Pattern;

/**
 * An application user. A user stores only farm ids (never {@link Farm} objects), so each farm is persisted in
 * exactly one place ({@code Repository<Farm>}).
 */
public final class User implements Identifiable {

    private static final Pattern EMAIL = Pattern.compile("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$");

    private final String id;
    private final String name;
    private final String email;
    private final String passwordHash;
    private Language language;
    private final List<String> farmIds = new ArrayList<>();

    public User(String name, String email, String passwordHash) {
        this(Ids.newId(), name, email, passwordHash, Language.EN, List.of());
    }

    @JsonCreator
    User(@JsonProperty("id") String id,
         @JsonProperty("name") String name,
         @JsonProperty("email") String email,
         @JsonProperty("passwordHash") String passwordHash,
         @JsonProperty("language") Language language,
         @JsonProperty("farmIds") List<String> farmIds) {
        this.id = Validation.requireNonBlank(id, "id");
        this.name = Validation.requireNonBlank(name, "name");
        String normalizedEmail = Validation.requireNonBlank(email, "email").toLowerCase(Locale.ROOT);
        if (!EMAIL.matcher(normalizedEmail).matches()) {
            throw new InvalidInputException(MessageKeys.ERROR_EMAIL);
        }
        this.email = normalizedEmail;
        this.passwordHash = Validation.requireNonBlank(passwordHash, "passwordHash");
        this.language = language == null ? Language.EN : language;
        if (farmIds != null) {
            farmIds.forEach(this::addFarmId);
        }
    }

    public void setLanguage(Language language) {
        this.language = Validation.requireNonNull(language, "language");
    }

    /** Adds a farm id (ignored if already present). */
    public void addFarmId(String farmId) {
        String value = Validation.requireNonBlank(farmId, "farmId");
        if (!farmIds.contains(value)) {
            farmIds.add(value);
        }
    }

    /** @return an unmodifiable copy of the farm ids. */
    public List<String> getFarmIds() {
        return List.copyOf(farmIds);
    }

    @Override
    public String getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getEmail() {
        return email;
    }

    public String getPasswordHash() {
        return passwordHash;
    }

    public Language getLanguage() {
        return language;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        return o instanceof User other && id.equals(other.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }

    @Override
    public String toString() {
        return "User{id='" + id + "', language=" + language + ", farms=" + farmIds.size() + "}";
    }
}
