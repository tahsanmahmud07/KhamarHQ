package com.khamar.app;

import com.khamar.config.AppConfig;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Map;
import java.util.Properties;

import static org.junit.jupiter.api.Assertions.*;

class DemoRunnerTest {

    private AppWiring offlineWiring() {
        Properties props = new Properties();
        props.setProperty("ai.provider", "mock");
        AppConfig cfg = AppConfig.fromProperties(props, Map.of(), "test-demo");
        Clock fixed = Clock.fixed(Instant.parse("2026-06-01T09:00:00Z"), ZoneOffset.UTC);
        return AppWiring.create(cfg, fixed, Map.of());
    }

    @Test
    void demoRunnerExecutesFullFlowOffline() {
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        PrintStream out = new PrintStream(baos, true, StandardCharsets.UTF_8);

        new DemoRunner(offlineWiring(), out).run();

        String output = baos.toString(StandardCharsets.UTF_8);
        assertTrue(output.contains("Shobuj Bangla Dairy"));
        assertTrue(output.contains("Dry straw"));
        assertTrue(output.contains("Green tree leaves"));
        assertTrue(output.contains("Net profit:"));
        assertTrue(output.contains("Demo completed successfully"));
    }

    @Test
    void mainHandlesInvalidInputWithoutCrashing() {
        String scriptedInput = String.join("\n",
                "abc",       // invalid menu option
                "2",         // add animal before farm exists
                "1", "Test Farm", "INVALID_GOAL", // bad goal
                "11", "BN",  // switch language to Bangla
                "0"          // exit
        ) + "\n";

        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        PrintStream out = new PrintStream(baos, true, StandardCharsets.UTF_8);
        ByteArrayInputStream in = new ByteArrayInputStream(scriptedInput.getBytes(StandardCharsets.UTF_8));

        assertDoesNotThrow(() -> new Main(offlineWiring(), in, out).run());
        String output = baos.toString(StandardCharsets.UTF_8);
        assertTrue(output.contains("Invalid option"));
        assertTrue(output.contains("বিদায়!"));
    }
}
