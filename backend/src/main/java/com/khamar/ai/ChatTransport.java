package com.khamar.ai;

import java.io.IOException;
import java.net.URI;
import java.time.Duration;

/** Minimal HTTP abstraction used by {@link FreeModelService}, so tests can run without a network. */
@FunctionalInterface
public interface ChatTransport {

    /** Result of an HTTP call. */
    record HttpResult(int status, String body) {
    }

    HttpResult post(URI uri, String apiKey, String jsonBody, Duration timeout) throws IOException, InterruptedException;
}
