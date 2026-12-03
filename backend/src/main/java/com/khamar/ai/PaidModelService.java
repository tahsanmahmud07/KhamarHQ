package com.khamar.ai;

import com.khamar.domain.enums.Language;

/** Placeholder for a future paid AI provider. */
public final class PaidModelService implements AIService {

    @Override
    public String ask(String prompt, Language language) {
        throw new UnsupportedOperationException("Planned: paid AI model support");
    }
}
