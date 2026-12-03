package com.khamar.ai;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.khamar.config.AppConfig;
import com.khamar.domain.enums.Language;
import com.khamar.exception.AIException;
import com.khamar.util.Json;
import com.khamar.util.PiiMasker;

import java.io.IOException;
import java.net.URI;
import java.time.Clock;
import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

/**
 * Calls the OpenRouter chat-completions endpoint (a {@code :free} model) with {@link java.net.http.HttpClient}.
 * <ul>
 *   <li>Model id and base URL come from {@code ai.model} and {@code ai.baseUrl} in {@code config.properties}.</li>
 *   <li>The API key comes only from the {@code OPENROUTER_API_KEY} environment variable (passed in by the factory).</li>
 *   <li>Timeout {@code ai.timeoutSeconds} (20 s), one retry on network errors and HTTP 5xx.</li>
 *   <li>Identical prompts are answered from an in-memory cache.</li>
 *   <li>Phone numbers and e-mail addresses are masked with {@link PiiMasker} before sending.</li>
 *   <li>Local limits {@code ai.maxRequestsPerMinute} / {@code ai.maxRequestsPerDay}: when exceeded,
 *       {@link AIException} is thrown without calling the network.</li>
 *   <li>Every request starts with the fixed system instruction from {@link PromptTemplates}.</li>
 * </ul>
 * Missing key, network failure or exhausted quota all result in {@link AIException}.
 */
public final class FreeModelService implements AIService {

    private static final int MAX_ATTEMPTS = 2;
    private static final String MODEL_PLACEHOLDER_MARKER = "REPLACE";

    private final URI endpoint;
    private final String model;
    private final String apiKey;
    private final Duration timeout;
    private final RequestLimiter limiter;
    private final ChatTransport transport;
    private final ObjectMapper mapper = Json.newMapper();
    private final Map<String, String> cache;

    public FreeModelService(AppConfig config, String apiKey, Clock clock) {
        this(config, apiKey, clock, new HttpClientTransport(Duration.ofSeconds(config.requireInt("ai.timeoutSeconds"))));
    }

    public FreeModelService(AppConfig config, String apiKey, Clock clock, ChatTransport transport) {
        Objects.requireNonNull(config, "config");
        this.endpoint = URI.create(config.require("ai.baseUrl"));
        this.model = config.require("ai.model");
        this.apiKey = apiKey == null ? null : apiKey.trim();
        this.timeout = Duration.ofSeconds(config.requireInt("ai.timeoutSeconds"));
        this.limiter = new RequestLimiter(config.requireInt("ai.maxRequestsPerMinute"),
                config.requireInt("ai.maxRequestsPerDay"), Objects.requireNonNull(clock, "clock"));
        this.transport = Objects.requireNonNull(transport, "transport");
        int cacheSize = config.requireInt("ai.cacheSize");
        this.cache = new LinkedHashMap<>(16, 0.75f, true) {
            @Override
            protected boolean removeEldestEntry(Map.Entry<String, String> eldest) {
                return size() > cacheSize;
            }
        };
    }

    @Override
    public String ask(String prompt, Language language) throws AIException {
        if (prompt == null || prompt.isBlank()) {
            throw new AIException("Prompt is empty");
        }
        Language lang = language == null ? Language.EN : language;
        if (apiKey == null || apiKey.isEmpty()) {
            throw new AIException("OPENROUTER_API_KEY is not set");
        }
        if (model.toUpperCase(java.util.Locale.ROOT).contains(MODEL_PLACEHOLDER_MARKER)) {
            throw new AIException("ai.model is still a placeholder; set it to a ':free' model id");
        }
        String userContent = PiiMasker.mask(PromptTemplates.stripSystemInstruction(prompt, lang));
        String cacheKey = lang.name() + '\n' + userContent;
        synchronized (cache) {
            String cached = cache.get(cacheKey);
            if (cached != null) {
                return cached;
            }
        }
        if (!limiter.tryAcquire()) {
            throw new AIException("Local AI request limit reached");
        }
        String answer = sendWithRetry(buildBody(lang, userContent));
        synchronized (cache) {
            cache.put(cacheKey, answer);
        }
        return answer;
    }

    private String buildBody(Language language, String userContent) throws AIException {
        ObjectNode root = mapper.createObjectNode();
        root.put("model", model);
        ArrayNode messages = root.putArray("messages");
        messages.addObject().put("role", "system").put("content", PromptTemplates.systemInstruction(language));
        messages.addObject().put("role", "user").put("content", userContent);
        try {
            return mapper.writeValueAsString(root);
        } catch (IOException e) {
            throw new AIException("Cannot build AI request", e);
        }
    }

    private String sendWithRetry(String body) throws AIException {
        AIException last = null;
        for (int attempt = 1; attempt <= MAX_ATTEMPTS; attempt++) {
            try {
                ChatTransport.HttpResult result = transport.post(endpoint, apiKey, body, timeout);
                int status = result.status();
                if (status >= 200 && status < 300) {
                    return parseAnswer(result.body());
                }
                if (status == 429) {
                    throw new AIException("AI quota exhausted (HTTP 429)");
                }
                if (status >= 500) {
                    last = new AIException("AI provider error (HTTP " + status + ")");
                    continue;
                }
                throw new AIException("AI request rejected (HTTP " + status + ")");
            } catch (IOException e) {
                last = new AIException("AI network error: " + e.getMessage(), e);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                throw new AIException("AI request interrupted", e);
            }
        }
        throw last;
    }

    private String parseAnswer(String body) throws AIException {
        try {
            JsonNode root = mapper.readTree(body);
            if (root.hasNonNull("error")) {
                throw new AIException("AI provider returned an error");
            }
            String content = root.path("choices").path(0).path("message").path("content").asText("");
            if (content.isBlank()) {
                throw new AIException("AI provider returned an empty answer");
            }
            return content.trim();
        } catch (IOException e) {
            throw new AIException("Cannot parse AI response", e);
        }
    }
}
