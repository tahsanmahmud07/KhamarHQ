package com.khamar.config;

import com.khamar.exception.ConfigurationException;
import org.junit.jupiter.api.Test;

import java.util.Map;
import java.util.Properties;

import static org.junit.jupiter.api.Assertions.*;

class AppConfigTest {

    @Test
    void environmentVariablesOverrideConfigKeys() {
        Properties props = new Properties();
        props.setProperty("server.allowedOrigin", "http://localhost:5173");
        props.setProperty("server.port", "8080");

        AppConfig cfg = AppConfig.fromProperties(props,
                Map.of("SERVER_ALLOWEDORIGIN", "https://khamar.example.com", "SERVER_PORT", "9090"),
                "config.properties");

        assertEquals("https://khamar.example.com", cfg.require("server.allowedOrigin"));
        assertEquals(9090, cfg.requireInt("server.port"));
    }

    @Test
    void missingRequiredKeyFailsFast() {
        AppConfig cfg = AppConfig.fromProperties(new Properties(), Map.of(), "empty.properties");
        ConfigurationException ex = assertThrows(ConfigurationException.class, () -> cfg.require("ai.model"));
        assertTrue(ex.getMessage().contains("ai.model"));
        assertTrue(ex.getMessage().contains("empty.properties"));
    }
}
