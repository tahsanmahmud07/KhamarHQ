package com.khamar.ai;

import com.khamar.domain.enums.Language;
import com.khamar.exception.AIException;

/** Offline AI provider that returns fixed text. Used in tests and in the offline demo. */
public final class MockAIService implements AIService {

    private static final String DEFAULT_EN = "[Offline demo answer] Keep the shed clean and dry, give clean water at all "
            + "times, follow the feed plan and the vaccination calendar, and contact a veterinarian if the animal looks sick.";
    private static final String DEFAULT_BN = "[অফলাইন ডেমো উত্তর] ঘর পরিষ্কার ও শুকনো রাখুন, সবসময় পরিষ্কার পানি দিন, "
            + "খাদ্য পরিকল্পনা ও টিকার ক্যালেন্ডার মেনে চলুন, এবং পশু অসুস্থ মনে হলে পশুচিকিৎসকের সাথে যোগাযোগ করুন।";

    private final String fixedText;

    /** Uses the built-in fixed text in the requested language. */
    public MockAIService() {
        this(null);
    }

    /** Always returns {@code fixedText} (if not null). */
    public MockAIService(String fixedText) {
        this.fixedText = fixedText;
    }

    @Override
    public String ask(String prompt, Language language) throws AIException {
        if (prompt == null || prompt.isBlank()) {
            throw new AIException("Prompt is empty");
        }
        if (fixedText != null) {
            return fixedText;
        }
        return language == Language.BN ? DEFAULT_BN : DEFAULT_EN;
    }
}
