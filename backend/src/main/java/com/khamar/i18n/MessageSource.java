package com.khamar.i18n;

import com.khamar.domain.enums.Language;

import java.text.MessageFormat;
import java.util.Collections;
import java.util.EnumMap;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.ResourceBundle;
import java.util.Set;
import java.util.TreeSet;

/**
 * Thin wrapper around {@link ResourceBundle} that serves {@code messages_en.properties} (default) and
 * {@code messages_bn.properties} (UTF-8). Placeholders such as <code>{0}</code> are filled with
 * {@link MessageFormat} only when arguments are given.
 */
public final class MessageSource {

    public static final String DEFAULT_BASE_NAME = "messages";

    private final Map<Language, ResourceBundle> bundles = new EnumMap<>(Language.class);

    public MessageSource() {
        this(DEFAULT_BASE_NAME);
    }

    public MessageSource(String baseName) {
        Objects.requireNonNull(baseName, "baseName");
        ResourceBundle.Control control = ResourceBundle.Control.getNoFallbackControl(ResourceBundle.Control.FORMAT_PROPERTIES);
        for (Language language : Language.values()) {
            bundles.put(language, ResourceBundle.getBundle(baseName, localeOf(language), control));
        }
    }

    /** @return the {@link Locale} used for the given language. */
    public static Locale localeOf(Language language) {
        return language == Language.BN ? Locale.forLanguageTag("bn") : Locale.ENGLISH;
    }

    /**
     * Returns the text for {@code key} in {@code language} (EN when {@code language} is null).
     *
     * @throws java.util.MissingResourceException if the key does not exist
     */
    public String get(Language language, String key, Object... args) {
        Language lang = language == null ? Language.EN : language;
        String pattern = bundles.get(lang).getString(key);
        if (args == null || args.length == 0) {
            return pattern;
        }
        return new MessageFormat(pattern, localeOf(lang)).format(args);
    }

    /** @return {@code true} if the key exists for the language. */
    public boolean has(Language language, String key) {
        return key != null && bundles.get(language == null ? Language.EN : language).containsKey(key);
    }

    /** @return all keys of the bundle for the language (sorted, unmodifiable). */
    public Set<String> keys(Language language) {
        return Collections.unmodifiableSet(new TreeSet<>(bundles.get(language).keySet()));
    }
}
