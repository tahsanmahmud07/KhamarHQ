package com.khamar.api;

import com.sun.net.httpserver.HttpExchange;

import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

/**
 * Lightweight HTTP router that matches path patterns with {@code {param}} segments and dispatches by HTTP method.
 */
public final class Router {

    /** Route handler receiving the HTTP exchange, extracted path params, and parsed query params. */
    @FunctionalInterface
    public interface RouteHandler {
        void handle(HttpExchange exchange, Map<String, String> pathParams, Map<String, String> queryParams)
                throws Exception;
    }

    /** Result of matching an incoming request against registered routes. */
    public record Match(RouteHandler handler, Map<String, String> pathParams, Map<String, String> queryParams) {
    }

    private record Route(String method, String[] segments, RouteHandler handler) {
    }

    private final List<Route> routes = new ArrayList<>();

    public Router get(String pattern, RouteHandler handler) {
        return add("GET", pattern, handler);
    }

    public Router post(String pattern, RouteHandler handler) {
        return add("POST", pattern, handler);
    }

    public Router patch(String pattern, RouteHandler handler) {
        return add("PATCH", pattern, handler);
    }

    public Router delete(String pattern, RouteHandler handler) {
        return add("DELETE", pattern, handler);
    }

    public Router add(String method, String pattern, RouteHandler handler) {
        routes.add(new Route(method.toUpperCase(Locale.ROOT), splitPath(pattern), handler));
        return this;
    }

    /** Matches an HTTP method and raw request URI path + query against registered routes. */
    public Optional<Match> match(String method, String rawPath, String rawQuery) {
        String normalizedMethod = method.toUpperCase(Locale.ROOT);
        String[] pathSegments = splitPath(rawPath);
        Map<String, String> queryParams = parseQuery(rawQuery);

        for (Route route : routes) {
            if (!route.method().equals(normalizedMethod)) {
                continue;
            }
            if (route.segments().length != pathSegments.length) {
                continue;
            }
            Map<String, String> params = new LinkedHashMap<>();
            boolean matched = true;
            for (int i = 0; i < route.segments().length; i++) {
                String expected = route.segments()[i];
                String actual = pathSegments[i];
                if (expected.startsWith("{") && expected.endsWith("}")) {
                    String key = expected.substring(1, expected.length() - 1);
                    params.put(key, URLDecoder.decode(actual, StandardCharsets.UTF_8));
                } else if (!expected.equals(actual)) {
                    matched = false;
                    break;
                }
            }
            if (matched) {
                return Optional.of(new Match(route.handler(), Collections.unmodifiableMap(params), queryParams));
            }
        }
        return Optional.empty();
    }

    private static String[] splitPath(String path) {
        if (path == null || path.isEmpty() || "/".equals(path)) {
            return new String[0];
        }
        String trimmed = path.startsWith("/") ? path.substring(1) : path;
        if (trimmed.endsWith("/")) {
            trimmed = trimmed.substring(0, trimmed.length() - 1);
        }
        return trimmed.isEmpty() ? new String[0] : trimmed.split("/");
    }

    private static Map<String, String> parseQuery(String rawQuery) {
        if (rawQuery == null || rawQuery.isBlank()) {
            return Map.of();
        }
        Map<String, String> result = new LinkedHashMap<>();
        for (String pair : rawQuery.split("&")) {
            if (pair.isEmpty()) {
                continue;
            }
            int eq = pair.indexOf('=');
            if (eq < 0) {
                result.put(URLDecoder.decode(pair, StandardCharsets.UTF_8), "");
            } else {
                String k = URLDecoder.decode(pair.substring(0, eq), StandardCharsets.UTF_8);
                String v = URLDecoder.decode(pair.substring(eq + 1), StandardCharsets.UTF_8);
                result.put(k, v);
            }
        }
        return Collections.unmodifiableMap(result);
    }
}
