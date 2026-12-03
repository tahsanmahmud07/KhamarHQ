package com.khamar.api;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.khamar.app.AppWiring;
import com.khamar.auth.AuthService;
import com.khamar.auth.InMemoryAuthService;
import com.khamar.auth.PasswordHasher;
import com.khamar.config.AppConfig;
import com.khamar.util.Json;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import java.util.Properties;

import static org.junit.jupiter.api.Assertions.*;

class ApiSmokeTest {

    private final ObjectMapper json = Json.newMapper();
    private final HttpClient http = HttpClient.newHttpClient();
    private ApiServer server;
    private String baseUrl;

    @BeforeEach
    void setUp() throws Exception {
        Properties props = new Properties();
        props.setProperty("ai.provider", "mock");
        AppConfig cfg = AppConfig.fromProperties(props, Map.of(), "smoke-test");
        Clock fixedClock = Clock.fixed(Instant.parse("2026-06-01T09:00:00Z"), ZoneOffset.UTC);
        AppWiring wiring = AppWiring.create(cfg, fixedClock, Map.of());
        AuthService auth = new InMemoryAuthService(wiring.userRepository(), new PasswordHasher(), fixedClock);
        server = new ApiServer(wiring, auth, 0, List.of("http://localhost:5173", "https://khamar.app"));
        server.start();
        baseUrl = "http://127.0.0.1:" + server.getPort() + "/api/v1";
    }

    @AfterEach
    void tearDown() {
        if (server != null) {
            server.stop();
        }
    }

    @Test
    void fullHttpWorkflowCoversAllEndpointsAndErrorMappings() throws Exception {
        // 1. Health check (no auth)
        HttpResponse<String> health = send("GET", "/health", null, null);
        assertEquals(200, health.statusCode());
        assertEquals("ok", body(health).path("data").path("status").asText());

        // 2. CORS preflight
        HttpRequest preflightReq = HttpRequest.newBuilder(URI.create(baseUrl + "/farms"))
                .header("Origin", "http://localhost:5173")
                .method("OPTIONS", HttpRequest.BodyPublishers.noBody())
                .build();
        HttpResponse<String> preflight = http.send(preflightReq, HttpResponse.BodyHandlers.ofString());
        assertEquals(204, preflight.statusCode());
        assertEquals("http://localhost:5173",
                preflight.headers().firstValue("Access-Control-Allow-Origin").orElse(""));

        // 3. Unauthenticated request -> 401 UNAUTHORIZED
        HttpResponse<String> unauth = send("GET", "/me", null, null);
        assertEquals(401, unauth.statusCode());
        assertEquals("UNAUTHORIZED", body(unauth).path("error").path("code").asText());

        // 4. Register & Login
        HttpResponse<String> reg = send("POST", "/auth/register", null,
                "{\"name\":\"Rahim\",\"email\":\"rahim@khamar.test\",\"password\":\"password123\"}");
        assertEquals(201, reg.statusCode());

        HttpResponse<String> login = send("POST", "/auth/login", null,
                "{\"email\":\"rahim@khamar.test\",\"password\":\"password123\"}");
        assertEquals(200, login.statusCode());
        String token = body(login).path("data").path("token").asText();
        assertFalse(token.isBlank());

        // 5. GET /me & PATCH /me/language
        HttpResponse<String> me = send("GET", "/me", token, null);
        assertEquals(200, me.statusCode());
        assertEquals("EN", body(me).path("data").path("language").asText());

        HttpResponse<String> langUpdate = send("PATCH", "/me/language", token, "{\"language\":\"BN\"}");
        assertEquals(200, langUpdate.statusCode());
        assertEquals("BN", body(langUpdate).path("data").path("language").asText());

        // Switch back to EN for assertions
        send("PATCH", "/me/language", token, "{\"language\":\"EN\"}");

        // 6. GET /meta/options
        HttpResponse<String> meta = send("GET", "/meta/options?language=EN", token, null);
        assertEquals(200, meta.statusCode());
        assertTrue(body(meta).path("data").path("goals").isArray());
        assertTrue(body(meta).path("data").path("symptoms").path("COW").size() > 0);

        // 7. Create, list, and get farm
        HttpResponse<String> createFarm = send("POST", "/farms", token,
                "{\"name\":\"Shobuj Dairy\",\"goal\":\"DAIRY\",\"budget\":250000}");
        assertEquals(201, createFarm.statusCode());
        String farmId = body(createFarm).path("data").path("id").asText();

        assertEquals(200, send("GET", "/farms", token, null).statusCode());
        assertEquals(200, send("GET", "/farms/" + farmId, token, null).statusCode());

        // 8. Build roadmap twice -> open ROADMAP tasks replaced (not duplicated)
        HttpResponse<String> roadmap1 = send("POST", "/farms/" + farmId + "/roadmap", token,
                "{\"budget\":200000,\"startDate\":\"2026-06-01\"}");
        assertEquals(200, roadmap1.statusCode());
        int roadmapCount = body(roadmap1).path("data").size();
        assertTrue(roadmapCount > 0);

        HttpResponse<String> roadmap2 = send("POST", "/farms/" + farmId + "/roadmap", token,
                "{\"budget\":200000,\"startDate\":\"2026-06-02\"}");
        assertEquals(200, roadmap2.statusCode());
        assertEquals(roadmapCount, body(roadmap2).path("data").size());

        // 9. ROI Calculator
        HttpResponse<String> roi = send("POST", "/calculators/roi", token,
                "{\"purchase\":60000,\"shed\":20000,\"equipment\":5000,\"otherSetup\":3000,"
                        + "\"feed\":6000,\"labor\":3000,\"medicine\":500,\"other\":500,"
                        + "\"expectedUnits\":300,\"pricePerUnit\":60,\"horizonMonths\":12}");
        assertEquals(200, roi.statusCode());
        assertEquals(11, body(roi).path("data").path("breakEvenMonths").asInt());

        // 10. Add COW animal (and verify SHEEP returns 422 UNSUPPORTED_SPECIES)
        HttpResponse<String> sheepRes = send("POST", "/farms/" + farmId + "/animals", token,
                "{\"species\":\"SHEEP\",\"name\":\"Bhera\",\"ageMonths\":6,\"weightKg\":20,\"goal\":\"BEEF\"}");
        assertEquals(422, sheepRes.statusCode());
        assertEquals("UNSUPPORTED_SPECIES", body(sheepRes).path("error").path("code").asText());

        HttpResponse<String> addCow = send("POST", "/farms/" + farmId + "/animals", token,
                "{\"species\":\"COW\",\"name\":\"Lali\",\"ageMonths\":24,\"weightKg\":280.0,\"goal\":\"DAIRY\"}");
        assertEquals(201, addCow.statusCode());
        String cowId = body(addCow).path("data").path("id").asText();

        assertEquals(200, send("GET", "/farms/" + farmId + "/animals", token, null).statusCode());

        // 11. Log weight & add health record & get animal detail
        HttpResponse<String> weightRes = send("POST", "/farms/" + farmId + "/animals/" + cowId + "/weights", token,
                "{\"date\":\"2026-06-01\",\"kg\":285.5}");
        assertEquals(201, weightRes.statusCode());
        assertEquals(285.5, body(weightRes).path("data").path("weightKg").asDouble(), 1e-6);

        HttpResponse<String> hrRes = send("POST", "/farms/" + farmId + "/animals/" + cowId + "/health-records", token,
                "{\"symptom\":\"fever\",\"severity\":\"MODERATE\",\"note\":\"Checked\"}");
        assertEquals(201, hrRes.statusCode());

        HttpResponse<String> detail = send("GET", "/farms/" + farmId + "/animals/" + cowId, token, null);
        assertEquals(200, detail.statusCode());
        assertEquals(1, body(detail).path("data").path("healthRecords").size());
        assertTrue(body(detail).path("data").path("careSchedule").size() > 0);

        // 12. Feed plan & Qurbani target
        HttpResponse<String> feedPlan = send("GET", "/farms/" + farmId + "/animals/" + cowId + "/feed-plan", token, null);
        assertEquals(200, feedPlan.statusCode());
        assertTrue(body(feedPlan).path("data").path("dailyCost").asDouble() > 0);

        HttpResponse<String> qurbani = send("POST", "/farms/" + farmId + "/animals/" + cowId + "/qurbani-target", token,
                "{\"targetKg\":340.0,\"targetDate\":\"2026-09-01\"}");
        assertEquals(200, qurbani.statusCode());
        assertTrue(body(qurbani).path("data").path("realistic").asBoolean());

        // 13. Tasks & complete task
        HttpResponse<String> tasks = send("GET", "/farms/" + farmId + "/tasks?filter=week", token, null);
        assertEquals(200, tasks.statusCode());
        assertTrue(body(tasks).path("data").size() > 0);
        String firstTaskId = body(tasks).path("data").get(0).path("id").asText();

        HttpResponse<String> completed = send("POST", "/farms/" + farmId + "/tasks/" + firstTaskId + "/complete", token, "{}");
        assertEquals(200, completed.statusCode());
        assertTrue(body(completed).path("data").path("done").asBoolean());

        // 14. Transactions & Finance summary & Dashboard
        HttpResponse<String> tx1 = send("POST", "/farms/" + farmId + "/transactions", token,
                "{\"amount\":5000,\"type\":\"EXPENSE\",\"category\":\"FEED\",\"animalId\":\"" + cowId + "\"}");
        assertEquals(201, tx1.statusCode());
        HttpResponse<String> tx2 = send("POST", "/farms/" + farmId + "/transactions", token,
                "{\"amount\":18000,\"type\":\"INCOME\",\"category\":\"MILK_SALE\",\"animalId\":\"" + cowId + "\"}");
        assertEquals(201, tx2.statusCode());

        assertEquals(2, body(send("GET", "/farms/" + farmId + "/transactions", token, null)).path("data").size());

        HttpResponse<String> finSummary = send("GET", "/farms/" + farmId + "/finance/summary", token, null);
        assertEquals(200, finSummary.statusCode());
        assertEquals(13000.0, body(finSummary).path("data").path("profit").asDouble(), 1e-6);

        HttpResponse<String> dashboard = send("GET", "/farms/" + farmId + "/dashboard", token, null);
        assertEquals(200, dashboard.statusCode());
        assertEquals(1, body(dashboard).path("data").path("animalsBySpecies").path("COW").asInt());
        assertEquals(13000.0, body(dashboard).path("data").path("profit").asDouble(), 1e-6);

        // 15. Health advice & Farm assistant
        HttpResponse<String> advice = send("POST", "/health/advice", token,
                "{\"species\":\"COW\",\"symptoms\":[\"bloating\"],\"language\":\"EN\"}");
        assertEquals(200, advice.statusCode());
        assertTrue(body(advice).path("data").path("callVetNow").asBoolean());

        HttpResponse<String> ask = send("POST", "/farms/" + farmId + "/assistant/ask", token,
                "{\"question\":\"How should I keep my dairy cow shed dry?\",\"language\":\"EN\"}");
        assertEquals(200, ask.statusCode());
        assertFalse(body(ask).path("data").path("answer").asText().isBlank());

        // 16. Cross-user ownership -> 403 FORBIDDEN & unknown farm -> 404 NOT_FOUND
        HttpResponse<String> reg2 = send("POST", "/auth/register", null,
                "{\"name\":\"Karim\",\"email\":\"karim@khamar.test\",\"password\":\"password123\"}");
        String token2 = body(reg2).path("data").path("token").asText();

        HttpResponse<String> forbidden = send("GET", "/farms/" + farmId, token2, null);
        assertEquals(403, forbidden.statusCode());
        assertEquals("FORBIDDEN", body(forbidden).path("error").path("code").asText());

        HttpResponse<String> notFound = send("GET", "/farms/non-existent", token, null);
        assertEquals(404, notFound.statusCode());
        assertEquals("NOT_FOUND", body(notFound).path("error").path("code").asText());
    }

    private HttpResponse<String> send(String method, String path, String token, String jsonBody) throws Exception {
        HttpRequest.Builder builder = HttpRequest.newBuilder(URI.create(baseUrl + path))
                .header("Content-Type", "application/json");
        if (token != null) {
            builder.header("Authorization", "Bearer " + token);
        }
        HttpRequest.BodyPublisher publisher = jsonBody == null
                ? HttpRequest.BodyPublishers.noBody()
                : HttpRequest.BodyPublishers.ofString(jsonBody, StandardCharsets.UTF_8);
        builder.method(method, publisher);
        return http.send(builder.build(), HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
    }

    private JsonNode body(HttpResponse<String> response) throws Exception {
        return json.readTree(response.body());
    }
}
