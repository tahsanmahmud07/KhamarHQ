package com.khamar.ai;

import com.khamar.config.AppConfig;
import com.khamar.domain.enums.Language;
import com.khamar.exception.AIException;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.Map;
import java.util.Properties;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;

class AIRateLimitTest {

    private static final class MutableClock extends Clock {
        private Instant instant;

        MutableClock(Instant start) {
            this.instant = start;
        }

        void advanceSeconds(long seconds) {
            this.instant = this.instant.plusSeconds(seconds);
        }

        @Override
        public ZoneId getZone() {
            return ZoneOffset.UTC;
        }

        @Override
        public Clock withZone(ZoneId zone) {
            return this;
        }

        @Override
        public Instant instant() {
            return instant;
        }
    }

    private AppConfig testConfig(int perMinute, int perDay) {
        Properties props = new Properties();
        props.setProperty("ai.provider", "free");
        props.setProperty("ai.model", "meta-llama/llama-3-8b-instruct:free");
        props.setProperty("ai.baseUrl", "https://openrouter.ai/api/v1/chat/completions");
        props.setProperty("ai.timeoutSeconds", "20");
        props.setProperty("ai.maxRequestsPerMinute", String.valueOf(perMinute));
        props.setProperty("ai.maxRequestsPerDay", String.valueOf(perDay));
        props.setProperty("ai.cacheSize", "10");
        return AppConfig.fromProperties(props, Map.of(), "test-ai.properties");
    }

    @Test
    void enforcesPerMinuteAndPerDayLimitsWithoutCallingNetwork() throws Exception {
        MutableClock clock = new MutableClock(Instant.parse("2026-05-01T10:00:00Z"));
        AtomicInteger networkCalls = new AtomicInteger();
        ChatTransport transport = (uri, apiKey, body, timeout) -> {
            networkCalls.incrementAndGet();
            return new ChatTransport.HttpResult(200,
                    "{\"choices\":[{\"message\":{\"content\":\"Clean water helps.\"}}]}");
        };

        FreeModelService service = new FreeModelService(testConfig(2, 3), "test-key", clock, transport);

        assertEquals("Clean water helps.", service.ask("Prompt 1", Language.EN));
        assertEquals("Clean water helps.", service.ask("Prompt 2", Language.EN));
        // 3rd distinct prompt within 1 minute hits per-minute limit (2) without touching transport
        assertThrows(AIException.class, () -> service.ask("Prompt 3", Language.EN));
        assertEquals(2, networkCalls.get());

        // Identical prompt is served from cache even when rate-limited
        assertEquals("Clean water helps.", service.ask("Prompt 1", Language.EN));
        assertEquals(2, networkCalls.get());

        // Advance past 1 minute: 3rd daily call succeeds, 4th hits daily limit (3)
        clock.advanceSeconds(61);
        assertEquals("Clean water helps.", service.ask("Prompt 3", Language.EN));
        assertEquals(3, networkCalls.get());
        assertThrows(AIException.class, () -> service.ask("Prompt 4", Language.EN));
        assertEquals(3, networkCalls.get());

        // Advance to next day: daily counter resets
        clock.advanceSeconds(24 * 3600);
        assertEquals("Clean water helps.", service.ask("Prompt 4", Language.EN));
        assertEquals(4, networkCalls.get());
    }

    @Test
    void masksPiiRetriesOnceOn5xxAndFailsWhenKeyMissing() throws Exception {
        MutableClock clock = new MutableClock(Instant.parse("2026-05-01T10:00:00Z"));
        AtomicReference<String> sentBody = new AtomicReference<>();
        AtomicInteger attempts = new AtomicInteger();
        ChatTransport flaky = (uri, apiKey, body, timeout) -> {
            sentBody.set(body);
            if (attempts.incrementAndGet() == 1) {
                return new ChatTransport.HttpResult(503, "temporarily unavailable");
            }
            return new ChatTransport.HttpResult(200,
                    "{\"choices\":[{\"message\":{\"content\":\"General advice.\"}}]}");
        };

        FreeModelService service = new FreeModelService(testConfig(5, 10), "secret-key", clock, flaky);
        String reply = service.ask("Contact 01712345678 or a@b.com about my cow", Language.EN);
        assertEquals("General advice.", reply);
        assertEquals(2, attempts.get());
        assertFalse(sentBody.get().contains("01712345678"));
        assertFalse(sentBody.get().contains("a@b.com"));
        assertTrue(sentBody.get().contains("Respond in English"));

        // Missing API key throws AIException without calling network
        FreeModelService noKey = new FreeModelService(testConfig(5, 10), null, clock, flaky);
        assertThrows(AIException.class, () -> noKey.ask("Hello cow", Language.EN));
    }

    @Test
    void factorySelectsConfiguredProvider() {
        Clock clock = Clock.fixed(Instant.parse("2026-05-01T10:00:00Z"), ZoneOffset.UTC);

        Properties mockProps = new Properties();
        mockProps.setProperty("ai.provider", "mock");
        AIService mock = AIServiceFactory.create(AppConfig.fromProperties(mockProps, Map.of(), "t"), clock, Map.of());
        assertInstanceOf(MockAIService.class, mock);

        Properties paidProps = new Properties();
        paidProps.setProperty("ai.provider", "paid");
        AIService paid = AIServiceFactory.create(AppConfig.fromProperties(paidProps, Map.of(), "t"), clock, Map.of());
        assertThrows(UnsupportedOperationException.class, () -> paid.ask("test", Language.EN));
    }
}
