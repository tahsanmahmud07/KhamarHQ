package com.khamar.ai;

import com.khamar.domain.enums.Language;
import com.khamar.exception.AIException;

/** Abstraction over text-generation providers. Callers must handle {@link AIException} with a rule-based fallback. */
@FunctionalInterface
public interface AIService {

    String ask(String prompt, Language language) throws AIException;
}
