package com.khamar.config;

import com.khamar.exception.ConfigurationException;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Properties;
import java.util.Set;
import java.util.TreeSet;

/**
 * Immutable key/value configuration loaded from a UTF-8 properties file on the classpath.
 * <p>
 * Required keys fail fast with a {@link ConfigurationException} that names the key and the file.
 * {@link #loadWithEnvironment(String)} lets every key be overridden by an environment variable whose
 * name is the key in upper case with every non-alphanumeric character replaced by '_'
 * (for example {@code server.allowedOrigin} becomes {@code SERVER_ALLOWEDORIGIN}).
 */
public final class AppConfig {

    /** The main application configuration file. */
    public static final String MAIN_CONFIG = "config.properties";

    private final String source;
    private final Map<String, String> values;

    private AppConfig(String source, Map<String, String> values) {
        this.source = source;
        this.values = Collections.unmodifiableMap(new LinkedHashMap<>(values));
    }

    /** Loads a classpath resource without environment overrides. */
    public static AppConfig load(String resourcePath) {
        return fromProperties(readClasspath(resourcePath), Map.of(), resourcePath);
    }

    /** Loads a classpath resource and applies environment-variable overrides from {@link System#getenv()}. */
    public static AppConfig loadWithEnvironment(String resourcePath) {
        return fromProperties(readClasspath(resourcePath), System.getenv(), resourcePath);
    }

    /** Builds a configuration from properties and an environment map (used by tests). */
    public static AppConfig fromProperties(Properties properties, Map<String, String> environment, String source) {
        Map<String, String> result = new LinkedHashMap<>();
        Map<String, String> env = environment == null ? Map.of() : environment;
        for (String name : new TreeSet<>(properties.stringPropertyNames())) {
            String value = properties.getProperty(name).trim();
            String override = env.get(envKeyFor(name));
            result.put(name, override != null ? override.trim() : value);
        }
        return new AppConfig(source == null ? "<memory>" : source, result);
    }

    /** @return the environment variable name that overrides {@code key}. */
    public static String envKeyFor(String key) {
        return key.toUpperCase(Locale.ROOT).replaceAll("[^A-Z0-9]", "_");
    }

    static Properties readClasspath(String resourcePath) {
        ClassLoader loader = AppConfig.class.getClassLoader();
        try (InputStream in = loader.getResourceAsStream(resourcePath)) {
            if (in == null) {
                throw new ConfigurationException("Configuration file not found on classpath: " + resourcePath);
            }
            Properties properties = new Properties();
            try (Reader reader = new InputStreamReader(in, StandardCharsets.UTF_8)) {
                properties.load(reader);
            }
            return properties;
        } catch (IOException e) {
            throw new ConfigurationException("Cannot read configuration file: " + resourcePath, e);
        }
    }

    /** @return the name of the file this configuration was read from. */
    public String source() {
        return source;
    }

    /** @return all keys (sorted, unmodifiable). */
    public Set<String> keys() {
        return Collections.unmodifiableSet(new TreeSet<>(values.keySet()));
    }

    /** @return the value if present and not blank. */
    public Optional<String> find(String key) {
        String value = values.get(key);
        return value == null || value.isEmpty() ? Optional.empty() : Optional.of(value);
    }

    public String getOrDefault(String key, String defaultValue) {
        return find(key).orElse(defaultValue);
    }

    /** @throws ConfigurationException if the key is missing or blank */
    public String require(String key) {
        return find(key).orElseThrow(() -> new ConfigurationException(
                "Missing required configuration key '" + key + "' in " + source));
    }

    public int requireInt(String key) {
        String raw = require(key);
        try {
            return Integer.parseInt(raw);
        } catch (NumberFormatException e) {
            throw invalid(key, raw, "an integer", e);
        }
    }

    public double requireDouble(String key) {
        String raw = require(key);
        try {
            return Double.parseDouble(raw);
        } catch (NumberFormatException e) {
            throw invalid(key, raw, "a number", e);
        }
    }

    public BigDecimal requireDecimal(String key) {
        String raw = require(key);
        try {
            return new BigDecimal(raw);
        } catch (NumberFormatException e) {
            throw invalid(key, raw, "a decimal number", e);
        }
    }

    /** @return the comma-separated values of the key, trimmed, never empty. */
    public List<String> requireList(String key) {
        List<String> items = Arrays.stream(require(key).split(","))
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .toList();
        if (items.isEmpty()) {
            throw new ConfigurationException("Configuration key '" + key + "' in " + source + " must list at least one value");
        }
        return items;
    }

    public <E extends Enum<E>> E requireEnum(String key, Class<E> type) {
        String raw = require(key);
        try {
            return Enum.valueOf(type, raw.toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            throw invalid(key, raw, "one of " + Arrays.toString(type.getEnumConstants()), e);
        }
    }

    private ConfigurationException invalid(String key, String raw, String expected, Exception cause) {
        return new ConfigurationException("Configuration key '" + key + "' in " + source
                + " must be " + expected + " but was '" + raw + "'", cause);
    }
}
