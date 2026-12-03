package com.khamar.config;

import java.util.List;
import java.util.Locale;

/**
 * Rules for the free-form farm assistant from {@code config/assistant-rules.properties}: farming topic keywords
 * (English and Bangla) used to refuse off-topic questions, and the maximum question length.
 */
public final class AssistantRules {

    public static final String RESOURCE = "config/assistant-rules.properties";

    private final List<String> topicKeywords;
    private final int maxQuestionLength;

    public AssistantRules(AppConfig config) {
        this.topicKeywords = config.requireList("topic-keywords").stream()
                .map(k -> k.toLowerCase(Locale.ROOT))
                .toList();
        this.maxQuestionLength = config.requireInt("max-question-length");
    }

    public static AssistantRules load() {
        return new AssistantRules(AppConfig.load(RESOURCE));
    }

    public List<String> topicKeywords() {
        return topicKeywords;
    }

    public int maxQuestionLength() {
        return maxQuestionLength;
    }

    /** @return {@code true} if the text contains at least one farming keyword (case-insensitive). */
    public boolean isFarmingTopic(String text) {
        if (text == null) {
            return false;
        }
        String lower = text.toLowerCase(Locale.ROOT);
        return topicKeywords.stream().anyMatch(lower::contains);
    }
}
