package com.khamar.i18n;

/**
 * Message keys used by Java code. Keys built from configuration values use the prefixes below
 * (for example {@code symptom.fever}); every key must exist in both message bundles.
 */
public final class MessageKeys {

    public static final String ERROR_REQUIRED = "error.required";
    public static final String ERROR_BLANK = "error.blank";
    public static final String ERROR_POSITIVE = "error.number.positive";
    public static final String ERROR_NON_NEGATIVE = "error.number.nonNegative";
    public static final String ERROR_EMAIL = "error.email.invalid";
    public static final String ERROR_BUDGET_MIN = "error.budget.belowMinimum";
    public static final String ERROR_SPECIES_UNSUPPORTED = "error.species.unsupported";
    public static final String ERROR_SPECIES_MISMATCH = "error.species.mismatch";
    public static final String ERROR_TASK_NOT_FOUND = "error.task.notFound";
    public static final String ERROR_ANIMAL_NOT_FOUND = "error.animal.notFound";
    public static final String ERROR_ANIMAL_DUPLICATE = "error.animal.duplicate";
    public static final String ERROR_ROI_ZERO_COST = "error.roi.zeroCost";
    public static final String ERROR_FATTENING_DAYS = "error.fattening.noDaysLeft";
    public static final String ERROR_FATTENING_TARGET = "error.fattening.targetNotAbove";
    public static final String ERROR_CATEGORY_MISMATCH = "error.transaction.categoryMismatch";
    public static final String ERROR_SYMPTOMS_EMPTY = "error.symptoms.empty";
    public static final String ERROR_QUESTION_EMPTY = "error.question.empty";
    public static final String ERROR_QUESTION_TOO_LONG = "error.question.tooLong";
    public static final String ERROR_PASSWORD_SHORT = "error.auth.passwordShort";
    public static final String ERROR_EMAIL_TAKEN = "error.auth.emailTaken";
    public static final String ERROR_INVALID_CREDENTIALS = "error.auth.invalidCredentials";
    public static final String ERROR_UNAUTHORIZED = "error.auth.unauthorized";
    public static final String ERROR_TOO_MANY_ATTEMPTS = "error.auth.tooManyAttempts";
    public static final String ERROR_FORBIDDEN = "error.forbidden";
    public static final String ERROR_NOT_FOUND = "error.notFound";
    public static final String ERROR_INVALID_JSON = "error.json.invalid";
    public static final String ERROR_INTERNAL = "error.internal";

    public static final String HEALTH_DISCLAIMER = "health.disclaimer";
    public static final String ASSISTANT_OFF_TOPIC = "assistant.offTopic";
    public static final String ASSISTANT_FALLBACK = "assistant.fallback";
    public static final String ASSISTANT_UNSAFE = "assistant.unsafeAnswer";
    public static final String TASK_WEIGH = "task.weigh";

    public static final String ROADMAP_STEP_PREFIX = "roadmap.step.";
    public static final String SYMPTOM_PREFIX = "symptom.";
    public static final String ISSUE_PREFIX = "issue.";
    public static final String FIRST_AID_PREFIX = "firstaid.";
    public static final String FEED_PREFIX = "feed.";

    public static final String ISSUE_UNKNOWN = "issue.unknown";
    public static final String FIRST_AID_OBSERVE = "firstaid.observe";
    public static final String FIRST_AID_CALL_VET = "firstaid.call-vet-now";
    public static final String FIRST_AID_NO_SELF_MEDICATION = "firstaid.no-self-medication";

    private MessageKeys() {
    }
}
