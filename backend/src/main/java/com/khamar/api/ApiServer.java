package com.khamar.api;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.khamar.api.dto.AnimalDtos.*;
import com.khamar.api.dto.ApiResponse;
import com.khamar.api.dto.AuthDtos.*;
import com.khamar.api.dto.FarmDtos.*;
import com.khamar.api.dto.OperationDtos.*;
import com.khamar.app.AppWiring;
import com.khamar.auth.AuthService;
import com.khamar.config.AppConfig;
import com.khamar.domain.*;
import com.khamar.domain.enums.*;
import com.khamar.exception.*;
import com.khamar.i18n.MessageKeys;
import com.khamar.service.FatteningTarget;
import com.khamar.service.HealthAdvice;
import com.khamar.util.Json;
import com.khamar.util.Validation;
import com.sun.net.httpserver.Headers;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.math.BigDecimal;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.Executors;

/**
 * REST API HTTP server built on JDK's {@link HttpServer} and Jackson.
 * All endpoints live under {@code /api/v1} and return the standard {@link ApiResponse} JSON envelope.
 */
public final class ApiServer {

    public static final String API_PREFIX = "/api/v1";

    private final AppWiring app;
    private final AuthService authService;
    private final Mapper mapper;
    private final ObjectMapper json;
    private final Router router;
    private final List<String> allowedOrigins;
    private final int configuredPort;
    private HttpServer server;

    public ApiServer(AppWiring app, AuthService authService, AppConfig config, Map<String, String> environment) {
        this(app, authService, resolvePort(config, environment), parseAllowedOrigins(config));
    }

    public ApiServer(AppWiring app, AuthService authService, int port, List<String> allowedOrigins) {
        this.app = app;
        this.authService = authService;
        this.mapper = new Mapper(app.messages());
        this.json = Json.newMapper();
        this.configuredPort = port;
        this.allowedOrigins = allowedOrigins == null || allowedOrigins.isEmpty()
                ? List.of("http://localhost:5173")
                : List.copyOf(allowedOrigins);
        this.router = buildRouter();
    }

    private static int resolvePort(AppConfig config, Map<String, String> env) {
        String envPort = env != null ? env.get("PORT") : null;
        if (envPort != null && !envPort.isBlank()) {
            return Integer.parseInt(envPort.trim());
        }
        return config.requireInt("server.port");
    }

   private static List<String> parseAllowedOrigins(AppConfig config) {
        String raw = config.getOrDefault("server.allowedOrigin", "*");
        List<String> origins = Arrays.stream(raw.split(","))
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .toList();
        return origins.isEmpty() ? List.of("*") : origins;
    }

    /** Starts listening on {@code 0.0.0.0:<port>} (pass 0 for an ephemeral port). */
    public void start() throws IOException {
        server = HttpServer.create(new InetSocketAddress("0.0.0.0", configuredPort), 0);
        server.createContext("/", this::handleExchange);
        server.setExecutor(Executors.newFixedThreadPool(8));
        server.start();
    }

    /** Stops the server cleanly. */
    public void stop() {
        if (server != null) {
            server.stop(0);
        }
    }

    /** @return the actual bound port (useful when started with port 0). */
    public int getPort() {
        return server != null ? server.getAddress().getPort() : configuredPort;
    }

    private Router buildRouter() {
        Router r = new Router();
        r.get(API_PREFIX + "/health", this::handleHealth);

        r.post(API_PREFIX + "/auth/register", this::handleRegister);
        r.post(API_PREFIX + "/auth/login", this::handleLogin);
        r.get(API_PREFIX + "/me", this::handleMe);
        r.patch(API_PREFIX + "/me/language", this::handleUpdateLanguage);

        r.post(API_PREFIX + "/farms", this::handleCreateFarm);
        r.get(API_PREFIX + "/farms", this::handleListFarms);
        r.get(API_PREFIX + "/farms/{farmId}", this::handleGetFarm);
        r.get(API_PREFIX + "/farms/{farmId}/dashboard", this::handleDashboard);
        r.post(API_PREFIX + "/farms/{farmId}/roadmap", this::handleBuildRoadmap);

        r.post(API_PREFIX + "/calculators/roi", this::handleRoiCalculator);

        r.post(API_PREFIX + "/farms/{farmId}/animals", this::handleAddAnimal);
        r.get(API_PREFIX + "/farms/{farmId}/animals", this::handleListAnimals);
        r.get(API_PREFIX + "/farms/{farmId}/animals/{animalId}", this::handleGetAnimal);
        r.post(API_PREFIX + "/farms/{farmId}/animals/{animalId}/weights", this::handleLogWeight);
        r.post(API_PREFIX + "/farms/{farmId}/animals/{animalId}/health-records", this::handleAddHealthRecord);
        r.get(API_PREFIX + "/farms/{farmId}/animals/{animalId}/feed-plan", this::handleFeedPlan);
        r.post(API_PREFIX + "/farms/{farmId}/animals/{animalId}/qurbani-target", this::handleQurbaniTarget);

        r.get(API_PREFIX + "/farms/{farmId}/tasks", this::handleListTasks);
        r.post(API_PREFIX + "/farms/{farmId}/tasks/{taskId}/complete", this::handleCompleteTask);

        r.post(API_PREFIX + "/farms/{farmId}/transactions", this::handleAddTransaction);
        r.get(API_PREFIX + "/farms/{farmId}/transactions", this::handleListTransactions);
        r.get(API_PREFIX + "/farms/{farmId}/finance/summary", this::handleFinanceSummary);

        r.post(API_PREFIX + "/health/advice", this::handleHealthAdvice);
        r.post(API_PREFIX + "/farms/{farmId}/assistant/ask", this::handleAssistantAsk);
        r.get(API_PREFIX + "/meta/options", this::handleMetaOptions);

        return r;
    }

    private void handleExchange(HttpExchange exchange) throws IOException {
        applyCorsHeaders(exchange);
        if ("OPTIONS".equalsIgnoreCase(exchange.getRequestMethod())) {
            exchange.sendResponseHeaders(204, -1);
            exchange.close();
            return;
        }

        Language errorLang = Language.EN;
        try {
            Optional<Router.Match> match = router.match(
                    exchange.getRequestMethod(),
                    exchange.getRequestURI().getRawPath(),
                    exchange.getRequestURI().getRawQuery());
            if (match.isEmpty()) {
                writeJson(exchange, 404, ApiResponse.error("NOT_FOUND",
                        app.messages().get(errorLang, MessageKeys.ERROR_NOT_FOUND, exchange.getRequestURI().getPath())));
                return;
            }
            match.get().handler().handle(exchange, match.get().pathParams(), match.get().queryParams());
        } catch (InvalidInputException e) {
            writeLocalizedError(exchange, 400, "INVALID_INPUT", e, errorLang);
        } catch (UnauthorizedException e) {
            writeLocalizedError(exchange, 401, "UNAUTHORIZED", e, errorLang);
        } catch (ForbiddenException e) {
            writeLocalizedError(exchange, 403, "FORBIDDEN", e, errorLang);
        } catch (NotFoundException e) {
            writeLocalizedError(exchange, 404, "NOT_FOUND", e, errorLang);
        } catch (UnsupportedSpeciesException e) {
            writeLocalizedError(exchange, 422, "UNSUPPORTED_SPECIES", e, errorLang);
        } catch (TooManyAttemptsException e) {
            writeLocalizedError(exchange, 429, "TOO_MANY_ATTEMPTS", e, errorLang);
        } catch (AIException e) {
            String fallback = app.messages().get(errorLang, MessageKeys.ASSISTANT_FALLBACK);
            writeJson(exchange, 503, ApiResponse.errorWithData(
                    new FallbackDataDto(fallback), "AI_UNAVAILABLE", e.getMessage()));
        } catch (Exception e) {
            writeJson(exchange, 500, ApiResponse.error("INTERNAL",
                    app.messages().get(errorLang, MessageKeys.ERROR_INTERNAL)));
        } finally {
            exchange.close();
        }
    }

    // ---- Endpoint handlers ----

    private void handleHealth(HttpExchange ex, Map<String, String> p, Map<String, String> q) throws IOException {
        writeJson(ex, 200, ApiResponse.ok(new HealthStatusDto("ok")));
    }

    private void handleRegister(HttpExchange ex, Map<String, String> p, Map<String, String> q) throws IOException {
        RegisterRequest req = readBody(ex, RegisterRequest.class);
        User user = authService.register(req.name(), req.email(), req.password());
        String token = authService.login(req.email(), req.password());
        writeJson(ex, 201, ApiResponse.ok(new AuthResponse(token, mapper.toUserDto(user))));
    }

    private void handleLogin(HttpExchange ex, Map<String, String> p, Map<String, String> q) throws IOException {
        LoginRequest req = readBody(ex, LoginRequest.class);
        String token = authService.login(req.email(), req.password());
        User user = authService.userFor(token)
                .orElseThrow(() -> new UnauthorizedException(MessageKeys.ERROR_UNAUTHORIZED));
        writeJson(ex, 200, ApiResponse.ok(new AuthResponse(token, mapper.toUserDto(user))));
    }

    private void handleMe(HttpExchange ex, Map<String, String> p, Map<String, String> q) throws IOException {
        User user = requireAuth(ex);
        writeJson(ex, 200, ApiResponse.ok(mapper.toUserDto(user)));
    }

    private void handleUpdateLanguage(HttpExchange ex, Map<String, String> p, Map<String, String> q) throws IOException {
        User user = requireAuth(ex);
        LanguageUpdateRequest req = readBody(ex, LanguageUpdateRequest.class);
        Language language = mapper.parseEnum(req.language(), Language.class, "language");
        user.setLanguage(language);
        app.userRepository().save(user);
        writeJson(ex, 200, ApiResponse.ok(mapper.toUserDto(user)));
    }

    private void handleCreateFarm(HttpExchange ex, Map<String, String> p, Map<String, String> q) throws IOException {
        User user = requireAuth(ex);
        CreateFarmRequest req = readBody(ex, CreateFarmRequest.class);
        Goal goal = mapper.parseEnum(req.goal(), Goal.class, "goal");
        Farm farm = new Farm(user.getId(), req.name(), goal, req.budget());
        app.farmRepository().save(farm);
        user.addFarmId(farm.getId());
        app.userRepository().save(user);
        writeJson(ex, 201, ApiResponse.ok(mapper.toFarmDto(farm)));
    }

    private void handleListFarms(HttpExchange ex, Map<String, String> p, Map<String, String> q) throws IOException {
        User user = requireAuth(ex);
        List<FarmDto> farms = app.farmRepository().findAll().stream()
                .filter(f -> f.getOwnerId().equals(user.getId()))
                .map(mapper::toFarmDto)
                .toList();
        writeJson(ex, 200, ApiResponse.ok(farms));
    }

    private void handleGetFarm(HttpExchange ex, Map<String, String> p, Map<String, String> q) throws IOException {
        User user = requireAuth(ex);
        Farm farm = requireOwnedFarm(user, p.get("farmId"));
        writeJson(ex, 200, ApiResponse.ok(mapper.toFarmDto(farm)));
    }

    private void handleDashboard(HttpExchange ex, Map<String, String> p, Map<String, String> q) throws IOException {
        User user = requireAuth(ex);
        Farm farm = requireOwnedFarm(user, p.get("farmId"));
        writeJson(ex, 200, ApiResponse.ok(mapper.toDashboardDto(app.dashboard().summary(farm))));
    }

    private void handleBuildRoadmap(HttpExchange ex, Map<String, String> p, Map<String, String> q) throws IOException {
        User user = requireAuth(ex);
        Farm farm = requireOwnedFarm(user, p.get("farmId"));
        RoadmapRequest req = readBody(ex, RoadmapRequest.class);
        List<Task> previousOpenRoadmap = farm.getTasks().stream()
                .filter(t -> !t.isDone() && t.getType() == TaskType.ROADMAP)
                .toList();
        farm.removeOpenTasksOfType(TaskType.ROADMAP);
        try {
            List<Task> generated = app.roadmapService().buildPlan(farm, req.budget(), req.startDate());
            List<TaskDto> dtos = generated.stream()
                    .map(t -> mapper.toTaskDto(t, user.getLanguage()))
                    .toList();
            writeJson(ex, 200, ApiResponse.ok(dtos));
        } catch (RuntimeException e) {
            previousOpenRoadmap.forEach(farm::addTask);
            throw e;
        }
    }

    private void handleRoiCalculator(HttpExchange ex, Map<String, String> p, Map<String, String> q) throws IOException {
        requireAuth(ex);
        RoiRequest req = readBody(ex, RoiRequest.class);
        int horizonMonths = req.horizonMonths() != null ? req.horizonMonths() : 12;
        if (horizonMonths <= 0) {
            throw new InvalidInputException(MessageKeys.ERROR_POSITIVE, "horizonMonths");
        }
        BigDecimal totalInvestment = app.profitCalculator().totalInvestment(
                req.purchase(), req.shed(), req.equipment(), req.otherSetup());
        BigDecimal monthlyCost = app.profitCalculator().monthlyCost(
                req.feed(), req.labor(), req.medicine(), req.other());
        BigDecimal monthlyRevenue = app.profitCalculator().monthlyRevenue(
                req.expectedUnits(), req.pricePerUnit());
        Integer breakEven = app.profitCalculator()
                .breakEvenMonths(totalInvestment, monthlyRevenue, monthlyCost)
                .orElse(null);

        BigDecimal horizon = BigDecimal.valueOf(horizonMonths);
        BigDecimal totalRevenue = monthlyRevenue.multiply(horizon);
        BigDecimal totalCost = totalInvestment.add(monthlyCost.multiply(horizon));
        BigDecimal roiPercent = app.profitCalculator().roiPercent(totalRevenue, totalCost);

        writeJson(ex, 200, ApiResponse.ok(new RoiResultDto(
                totalInvestment, monthlyCost, monthlyRevenue, breakEven, roiPercent)));
    }

    private void handleAddAnimal(HttpExchange ex, Map<String, String> p, Map<String, String> q) throws IOException {
        User user = requireAuth(ex);
        Farm farm = requireOwnedFarm(user, p.get("farmId"));
        CreateAnimalRequest req = readBody(ex, CreateAnimalRequest.class);
        Animal animal = mapper.toAnimal(req, LocalDate.now(app.clock()));
        farm.addAnimal(animal);
        app.farmRepository().save(farm);
        app.taskEngine().generateAnimalTasks(animal, farm);
        writeJson(ex, 201, ApiResponse.ok(mapper.toAnimalDto(animal)));
    }

    private void handleListAnimals(HttpExchange ex, Map<String, String> p, Map<String, String> q) throws IOException {
        User user = requireAuth(ex);
        Farm farm = requireOwnedFarm(user, p.get("farmId"));
        List<AnimalDto> animals = farm.getAnimals().stream().map(mapper::toAnimalDto).toList();
        writeJson(ex, 200, ApiResponse.ok(animals));
    }

    private void handleGetAnimal(HttpExchange ex, Map<String, String> p, Map<String, String> q) throws IOException {
        User user = requireAuth(ex);
        Farm farm = requireOwnedFarm(user, p.get("farmId"));
        Animal animal = requireAnimal(farm, p.get("animalId"));
        writeJson(ex, 200, ApiResponse.ok(mapper.toAnimalDetailDto(animal, user.getLanguage())));
    }

    private void handleLogWeight(HttpExchange ex, Map<String, String> p, Map<String, String> q) throws IOException {
        User user = requireAuth(ex);
        Farm farm = requireOwnedFarm(user, p.get("farmId"));
        Animal animal = requireAnimal(farm, p.get("animalId"));
        LogWeightRequest req = readBody(ex, LogWeightRequest.class);
        if (req.kg() == null) {
            throw new InvalidInputException(MessageKeys.ERROR_REQUIRED, "kg");
        }
        LocalDate date = req.date() != null ? req.date() : LocalDate.now(app.clock());
        animal.logWeight(date, req.kg());
        app.farmRepository().save(farm);
        writeJson(ex, 201, ApiResponse.ok(mapper.toAnimalDetailDto(animal, user.getLanguage())));
    }

    private void handleAddHealthRecord(HttpExchange ex, Map<String, String> p, Map<String, String> q) throws IOException {
        User user = requireAuth(ex);
        Farm farm = requireOwnedFarm(user, p.get("farmId"));
        Animal animal = requireAnimal(farm, p.get("animalId"));
        AddHealthRecordRequest req = readBody(ex, AddHealthRecordRequest.class);
        Severity severity = mapper.parseEnum(req.severity(), Severity.class, "severity");
        LocalDate date = req.date() != null ? req.date() : LocalDate.now(app.clock());
        HealthRecord record = new HealthRecord(req.symptom(), date, severity, req.note());
        animal.addHealthRecord(record);
        app.farmRepository().save(farm);
        writeJson(ex, 201, ApiResponse.ok(mapper.toHealthRecordDto(record)));
    }

    private void handleFeedPlan(HttpExchange ex, Map<String, String> p, Map<String, String> q) throws IOException {
        User user = requireAuth(ex);
        Farm farm = requireOwnedFarm(user, p.get("farmId"));
        Animal animal = requireAnimal(farm, p.get("animalId"));
        writeJson(ex, 200, ApiResponse.ok(
                mapper.toFeedPlanDto(app.feedPlanner().dailyPlan(animal), user.getLanguage())));
    }

    private void handleQurbaniTarget(HttpExchange ex, Map<String, String> p, Map<String, String> q) throws IOException {
        User user = requireAuth(ex);
        Farm farm = requireOwnedFarm(user, p.get("farmId"));
        Animal animal = requireAnimal(farm, p.get("animalId"));
        QurbaniTargetRequest req = readBody(ex, QurbaniTargetRequest.class);
        if (req.targetKg() == null) {
            throw new InvalidInputException(MessageKeys.ERROR_REQUIRED, "targetKg");
        }
        FatteningTarget target = app.profitCalculator().fatteningTarget(
                animal.getSpecies(), animal.getWeightKg(), req.targetKg(),
                LocalDate.now(app.clock()), req.targetDate());
        writeJson(ex, 200, ApiResponse.ok(mapper.toFatteningTargetDto(target)));
    }

    private void handleListTasks(HttpExchange ex, Map<String, String> p, Map<String, String> q) throws IOException {
        User user = requireAuth(ex);
        Farm farm = requireOwnedFarm(user, p.get("farmId"));
        String filter = q.getOrDefault("filter", "all").trim().toLowerCase(Locale.ROOT);
        List<Task> tasks = switch (filter) {
            case "week" -> app.taskEngine().weeklyTasks(farm);
            case "overdue" -> app.taskEngine().overdueTasks(farm);
            case "reminders" -> app.taskEngine().dueReminders(farm);
            case "all", "" -> farm.getTasks();
            default -> throw new InvalidInputException(MessageKeys.ERROR_REQUIRED, "filter");
        };
        List<TaskDto> dtos = tasks.stream().map(t -> mapper.toTaskDto(t, user.getLanguage())).toList();
        writeJson(ex, 200, ApiResponse.ok(dtos));
    }

    private void handleCompleteTask(HttpExchange ex, Map<String, String> p, Map<String, String> q) throws IOException {
        User user = requireAuth(ex);
        Farm farm = requireOwnedFarm(user, p.get("farmId"));
        String taskId = p.get("taskId");
        Task task = farm.findTask(taskId)
                .orElseThrow(() -> new NotFoundException(MessageKeys.ERROR_NOT_FOUND, taskId));
        app.taskEngine().complete(farm, taskId);
        writeJson(ex, 200, ApiResponse.ok(mapper.toTaskDto(task, user.getLanguage())));
    }

    private void handleAddTransaction(HttpExchange ex, Map<String, String> p, Map<String, String> q) throws IOException {
        User user = requireAuth(ex);
        Farm farm = requireOwnedFarm(user, p.get("farmId"));
        CreateTransactionRequest req = readBody(ex, CreateTransactionRequest.class);
        Transaction tx = mapper.toTransaction(req, LocalDate.now(app.clock()));
        app.financeTracker().addTransaction(farm, tx);
        writeJson(ex, 201, ApiResponse.ok(mapper.toTransactionDto(tx)));
    }

    private void handleListTransactions(HttpExchange ex, Map<String, String> p, Map<String, String> q) throws IOException {
        User user = requireAuth(ex);
        Farm farm = requireOwnedFarm(user, p.get("farmId"));
        List<TransactionDto> txs = farm.getTransactions().stream().map(mapper::toTransactionDto).toList();
        writeJson(ex, 200, ApiResponse.ok(txs));
    }

    private void handleFinanceSummary(HttpExchange ex, Map<String, String> p, Map<String, String> q) throws IOException {
        User user = requireAuth(ex);
        Farm farm = requireOwnedFarm(user, p.get("farmId"));
        Map<String, BigDecimal> profitByAnimal = new LinkedHashMap<>();
        for (Animal animal : farm.getAnimals()) {
            profitByAnimal.put(animal.getId(), app.financeTracker().profitForAnimal(farm, animal.getId()));
        }
        FinanceSummaryDto summary = new FinanceSummaryDto(
                app.financeTracker().totalIncome(farm),
                app.financeTracker().totalExpense(farm),
                app.financeTracker().profitForFarm(farm),
                mapper.toCategoryMap(app.financeTracker().expenseByCategory(farm)),
                profitByAnimal);
        writeJson(ex, 200, ApiResponse.ok(summary));
    }

    private void handleHealthAdvice(HttpExchange ex, Map<String, String> p, Map<String, String> q) throws IOException {
        User user = requireAuth(ex);
        HealthAdviceRequest req = readBody(ex, HealthAdviceRequest.class);
        Species species = mapper.parseEnum(req.species(), Species.class, "species");
        Language lang = req.language() != null && !req.language().isBlank()
                ? mapper.parseEnum(req.language(), Language.class, "language")
                : user.getLanguage();
        HealthAdvice advice = app.healthGuide().suggest(species, req.symptoms(), lang);
        writeJson(ex, 200, ApiResponse.ok(mapper.toHealthAdviceDto(advice)));
    }

    private void handleAssistantAsk(HttpExchange ex, Map<String, String> p, Map<String, String> q) throws IOException {
        User user = requireAuth(ex);
        Farm farm = requireOwnedFarm(user, p.get("farmId"));
        AssistantAskRequest req = readBody(ex, AssistantAskRequest.class);
        Language lang = req.language() != null && !req.language().isBlank()
                ? mapper.parseEnum(req.language(), Language.class, "language")
                : user.getLanguage();
        String answer = app.farmAssistant().ask(farm, req.question(), lang);
        writeJson(ex, 200, ApiResponse.ok(new AssistantAnswerDto(answer)));
    }

    private void handleMetaOptions(HttpExchange ex, Map<String, String> p, Map<String, String> q) throws IOException {
        User user = requireAuth(ex);
        String rawLang = q.get("language");
        Language lang = rawLang != null && !rawLang.isBlank()
                ? mapper.parseEnum(rawLang, Language.class, "language")
                : user.getLanguage();
        writeJson(ex, 200, ApiResponse.ok(mapper.toMetaOptionsDto(app.healthRules(), lang)));
    }

    // ---- Helpers ----

    private User requireAuth(HttpExchange ex) {
        String header = ex.getRequestHeaders().getFirst("Authorization");
        if (header == null || !header.startsWith("Bearer ")) {
            throw new UnauthorizedException(MessageKeys.ERROR_UNAUTHORIZED);
        }
        String token = header.substring("Bearer ".length()).trim();
        return authService.userFor(token)
                .orElseThrow(() -> new UnauthorizedException(MessageKeys.ERROR_UNAUTHORIZED));
    }

    private Farm requireOwnedFarm(User user, String farmId) {
        Validation.requireNonBlank(farmId, "farmId");
        Farm farm = app.farmRepository().findById(farmId)
                .orElseThrow(() -> new NotFoundException(MessageKeys.ERROR_NOT_FOUND, farmId));
        if (!farm.getOwnerId().equals(user.getId())) {
            throw new ForbiddenException(MessageKeys.ERROR_FORBIDDEN);
        }
        return farm;
    }

    private Animal requireAnimal(Farm farm, String animalId) {
        Validation.requireNonBlank(animalId, "animalId");
        return farm.findAnimal(animalId)
                .orElseThrow(() -> new NotFoundException(MessageKeys.ERROR_NOT_FOUND, animalId));
    }

    private <T> T readBody(HttpExchange ex, Class<T> type) {
        try (InputStream body = ex.getRequestBody()) {
            byte[] bytes = body.readAllBytes();
            if (bytes.length == 0) {
                throw new InvalidInputException(MessageKeys.ERROR_INVALID_JSON);
            }
            T value = json.readValue(bytes, type);
            if (value == null) {
                throw new InvalidInputException(MessageKeys.ERROR_INVALID_JSON);
            }
            return value;
        } catch (InvalidInputException e) {
            throw e;
        } catch (IOException e) {
            throw new InvalidInputException(MessageKeys.ERROR_INVALID_JSON);
        }
    }

    private void applyCorsHeaders(HttpExchange ex) {
        Headers resp = ex.getResponseHeaders();
        String requestOrigin = ex.getRequestHeaders().getFirst("Origin");
        String allowOrigin = resolveAllowedOrigin(requestOrigin);
        if (allowOrigin != null) {
            resp.set("Access-Control-Allow-Origin", allowOrigin);
        }
        resp.set("Vary", "Origin");
        resp.set("Access-Control-Allow-Methods", "GET, POST, PATCH, DELETE, OPTIONS");
        resp.set("Access-Control-Allow-Headers", "Authorization, Content-Type");
    }

    private String resolveAllowedOrigin(String requestOrigin) {
        if (allowedOrigins.contains("*")) {
            return "*";
        }
        if (requestOrigin != null && allowedOrigins.contains(requestOrigin)) {
            return requestOrigin;
        }
        return allowedOrigins.isEmpty() ? null : allowedOrigins.get(0);
    }

    private void writeLocalizedError(HttpExchange ex, int status, String code, LocalizedException e, Language lang)
            throws IOException {
        String message = app.messages().get(lang, e.getMessageKey(), e.getArgs());
        writeJson(ex, status, ApiResponse.error(code, message));
    }

    private void writeJson(HttpExchange ex, int status, Object payload) throws IOException {
        byte[] bytes = json.writeValueAsBytes(payload);
        ex.getResponseHeaders().set("Content-Type", "application/json; charset=UTF-8");
        ex.sendResponseHeaders(status, bytes.length);
        try (OutputStream out = ex.getResponseBody()) {
            out.write(bytes);
        }
    }
}
