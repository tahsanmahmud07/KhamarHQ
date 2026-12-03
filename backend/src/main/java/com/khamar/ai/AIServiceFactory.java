package com.khamar.ai;

import com.khamar.config.AppConfig;
import com.khamar.exception.ConfigurationException;

import java.time.Clock;
import java.util.Locale;
import java.util.Map;

/**
 * The only place that names concrete AI providers. {@code ai.provider} in {@code config.properties} selects
 * {@code free}, {@code mock} (default) or {@code paid}. The API key is read from {@code OPENROUTER_API_KEY} only.
 */
public final class AIServiceFactory {

    public static final String API_KEY_ENV = "OPENROUTER_API_KEY";

    private AIServiceFactory() {
    }

    public static AIService create(AppConfig config, Clock clock) {
        return create(config, clock, System.getenv());
    }

    public static AIService create(AppConfig config, Clock clock, Map<String, String> environment) {
        String provider = config.getOrDefault("ai.provider", "mock").trim().toLowerCase(Locale.ROOT);
        return switch (provider) {
            case "mock" -> new MockAIService();
            case "free" -> new FreeModelService(config, environment.get(API_KEY_ENV), clock);
            case "paid" -> new PaidModelService();
            default -> throw new ConfigurationException(
                    "Unknown ai.provider '" + provider + "' in " + config.source() + " (expected free, mock or paid)");
        };
    }
}
