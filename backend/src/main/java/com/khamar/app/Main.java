package com.khamar.app;

import com.khamar.config.AppConfig;
import com.khamar.domain.Animal;
import com.khamar.domain.Cow;
import com.khamar.domain.Farm;
import com.khamar.domain.Goat;
import com.khamar.domain.Task;
import com.khamar.domain.Transaction;
import com.khamar.domain.User;
import com.khamar.domain.enums.Goal;
import com.khamar.domain.enums.Language;
import com.khamar.domain.enums.Species;
import com.khamar.domain.enums.TransactionCategory;
import com.khamar.domain.enums.TransactionType;
import com.khamar.exception.LocalizedException;
import com.khamar.feed.FeedItem;
import com.khamar.feed.FeedPlan;
import com.khamar.i18n.MessageSource;
import com.khamar.service.DashboardSummary;
import com.khamar.service.FatteningTarget;
import com.khamar.service.HealthAdvice;

import java.io.InputStream;
import java.io.PrintStream;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Scanner;
import java.util.stream.Collectors;

/**
 * Interactive console entry point for Khamar. All dependencies are wired by hand (no static singletons).
 * Every user input is validated so malformed input never crashes the application.
 */
public final class Main {

    private final AppWiring app;
    private final Scanner in;
    private final PrintStream out;
    private final User currentUser;
    private Farm currentFarm;

    public Main(AppWiring app, InputStream input, PrintStream output) {
        this.app = app;
        this.in = new Scanner(input, StandardCharsets.UTF_8);
        this.out = output;
        this.currentUser = new User("Farmer", "farmer@khamar.local", "console-local-user");
        this.app.userRepository().save(currentUser);
    }

    public static void main(String[] args) {
        AppConfig config = AppConfig.loadWithEnvironment(AppConfig.MAIN_CONFIG);
        AppWiring wiring = AppWiring.create(config, Clock.systemDefaultZone(), System.getenv());
        new Main(wiring, System.in, System.out).run();
    }

    /** Runs the interactive menu loop until option 0 or end-of-input. */
    public void run() {
        out.println(msg("console.banner"));
        printStartupReminders();

        while (true) {
            printMenu();
            out.print(msg("console.prompt.choice"));
            if (!in.hasNextLine()) {
                break;
            }
            String choice = in.nextLine().trim();
            if ("0".equals(choice)) {
                out.println(msg("console.goodbye"));
                break;
            }
            try {
                handleChoice(choice);
            } catch (LocalizedException e) {
                out.println(app.messages().get(lang(), e.getMessageKey(), e.getArgs()));
            } catch (Exception e) {
                out.println(msg("console.invalid.choice"));
            }
        }
    }

    private void handleChoice(String choice) {
        switch (choice) {
            case "1" -> createFarm();
            case "2" -> addAnimal();
            case "3" -> logWeight();
            case "4" -> showFeedPlan();
            case "5" -> showWeeklyTasks();
            case "6" -> addTransaction();
            case "7" -> showDashboard();
            case "8" -> askHealthGuide();
            case "9" -> askFarmAssistant();
            case "10" -> qurbaniTarget();
            case "11" -> changeLanguage();
            default -> out.println(msg("console.invalid.choice"));
        }
    }

    private void printStartupReminders() {
        if (currentFarm == null) {
            return;
        }
        List<Task> reminders = app.taskEngine().dueReminders(currentFarm);
        out.println(msg("console.reminders.title"));
        if (reminders.isEmpty()) {
            out.println("  " + msg("console.reminders.none"));
            return;
        }
        for (Task task : reminders) {
            out.println(msg("console.tasks.item", task.getType(), localize(task.getTitle()), task.getDueDate()));
        }
    }

    private void printMenu() {
        out.println();
        out.println(msg("console.menu.title"));
        out.println(msg("console.menu.1"));
        out.println(msg("console.menu.2"));
        out.println(msg("console.menu.3"));
        out.println(msg("console.menu.4"));
        out.println(msg("console.menu.5"));
        out.println(msg("console.menu.6"));
        out.println(msg("console.menu.7"));
        out.println(msg("console.menu.8"));
        out.println(msg("console.menu.9"));
        out.println(msg("console.menu.10"));
        out.println(msg("console.menu.11"));
        out.println(msg("console.menu.0"));
    }

    private void createFarm() {
        String name = readLine("console.farm.promptName");
        if (name == null) return;
        Goal goal = readEnum("console.farm.promptGoal", Goal.class);
        if (goal == null) return;
        BigDecimal budget = readBigDecimal("console.farm.promptBudget");
        if (budget == null) return;

        Farm farm = new Farm(currentUser.getId(), name, goal, budget);
        app.farmRepository().save(farm);
        currentUser.addFarmId(farm.getId());
        app.userRepository().save(currentUser);
        this.currentFarm = farm;

        out.println(msg("console.farm.created", farm.getName(), farm.getGoal(), farm.getBudget().toPlainString()));
        try {
            List<Task> roadmap = app.roadmapService().buildPlan(farm, budget, LocalDate.now(app.clock()));
            out.println(msg("console.farm.roadmapCreated", roadmap.size()));
            printStartupReminders();
        } catch (LocalizedException e) {
            out.println(app.messages().get(lang(), e.getMessageKey(), e.getArgs()));
        }
    }

    private void addAnimal() {
        if (!requireFarm()) return;
        Species species = readEnum("console.animal.promptSpecies", Species.class);
        if (species == null) return;
        String name = readLine("console.animal.promptName");
        if (name == null) return;
        Goal goal = readEnum("console.animal.promptGoal", Goal.class);
        if (goal == null) return;
        Integer ageMonths = readInt("console.animal.promptAge");
        if (ageMonths == null) return;
        Double weightKg = readDouble("console.animal.promptWeight");
        if (weightKg == null) return;
        LocalDate acquiredOn = readDateOrToday("console.animal.promptDate");
        if (acquiredOn == null) return;

        Animal animal = switch (species) {
            case COW -> new Cow(name, goal, ageMonths, weightKg, acquiredOn);
            case GOAT -> new Goat(name, goal, ageMonths, weightKg, acquiredOn);
            default -> throw new com.khamar.exception.UnsupportedSpeciesException(species);
        };
        currentFarm.addAnimal(animal);
        app.farmRepository().save(currentFarm);
        app.taskEngine().generateAnimalTasks(animal, currentFarm);
        out.println(msg("console.animal.added", animal.getSpecies(), animal.getName(), animal.getWeightKg()));
    }

    private void logWeight() {
        Animal animal = selectAnimal();
        if (animal == null) return;
        Double kg = readDouble("console.weight.promptKg");
        if (kg == null) return;
        LocalDate date = readDateOrToday("console.weight.promptDate");
        if (date == null) return;

        animal.logWeight(date, kg);
        app.farmRepository().save(currentFarm);
        out.println(msg("console.weight.logged", animal.getName(), animal.getWeightKg()));
    }

    private void showFeedPlan() {
        Animal animal = selectAnimal();
        if (animal == null) return;
        FeedPlan plan = app.feedPlanner().dailyPlan(animal);
        out.println(msg("console.feed.header",
                animal.getName(), animal.getSpecies(), animal.getWeightKg(), animal.getGoal()));
        for (FeedItem item : plan.items()) {
            out.println(msg("console.feed.item", localize(item.feedName()), String.format(Locale.ROOT, "%.2f", item.kgPerDay())));
        }
        out.println(msg("console.feed.cost", plan.dailyCost().toPlainString()));
    }

    private void showWeeklyTasks() {
        if (!requireFarm()) return;
        List<Task> weekly = app.taskEngine().weeklyTasks(currentFarm);
        out.println(msg("console.tasks.weeklyHeader"));
        if (weekly.isEmpty()) {
            out.println("  " + msg("console.tasks.none"));
        } else {
            for (Task task : weekly) {
                out.println(msg("console.tasks.item", task.getType(), localize(task.getTitle()), task.getDueDate()));
            }
        }
        List<Task> overdue = app.taskEngine().overdueTasks(currentFarm);
        if (!overdue.isEmpty()) {
            out.println(msg("console.tasks.overdueHeader"));
            for (Task task : overdue) {
                out.println(msg("console.tasks.item", task.getType(), localize(task.getTitle()), task.getDueDate()));
            }
        }
    }

    private void addTransaction() {
        if (!requireFarm()) return;
        TransactionType type = readEnum("console.tx.promptType", TransactionType.class);
        if (type == null) return;
        String allowedCats = Arrays.stream(TransactionCategory.values())
                .filter(c -> c.allows(type))
                .map(Enum::name)
                .collect(Collectors.joining(", "));
        out.print(msg("console.tx.promptCategory", allowedCats));
        TransactionCategory category = parseEnumLine(TransactionCategory.class);
        if (category == null) return;

        BigDecimal amount = readBigDecimal("console.tx.promptAmount");
        if (amount == null) return;
        LocalDate date = readDateOrToday("console.tx.promptDate");
        if (date == null) return;

        String animalId = null;
        if (!currentFarm.getAnimals().isEmpty()) {
            printAnimalsList();
            String rawAnimal = readLine("console.tx.promptAnimal");
            if (rawAnimal != null && !rawAnimal.isEmpty()) {
                try {
                    int idx = Integer.parseInt(rawAnimal) - 1;
                    List<Animal> animals = currentFarm.getAnimals();
                    if (idx < 0 || idx >= animals.size()) {
                        out.println(msg("console.invalid.number"));
                        return;
                    }
                    animalId = animals.get(idx).getId();
                } catch (NumberFormatException e) {
                    out.println(msg("console.invalid.number"));
                    return;
                }
            }
        }
        String note = readLine("console.tx.promptNote");
        Transaction tx = new Transaction(amount, type, category, date, animalId, note);
        app.financeTracker().addTransaction(currentFarm, tx);
        out.println(msg("console.tx.added", tx.getType(), tx.getAmount().toPlainString(), tx.getCategory()));
    }

    private void showDashboard() {
        if (!requireFarm()) return;
        DashboardSummary summary = app.dashboard().summary(currentFarm);
        out.println(msg("console.dashboard.header", currentFarm.getName()));
        out.println(msg("console.dashboard.animals", summary.animalsBySpecies()));
        out.println(msg("console.dashboard.tasks", summary.openTasks(), summary.overdueTasks()));
        out.println(msg("console.dashboard.income", summary.totalIncome().toPlainString()));
        out.println(msg("console.dashboard.expense", summary.totalExpense().toPlainString()));
        out.println(msg("console.dashboard.profit", summary.profit().toPlainString()));
        Map<TransactionCategory, BigDecimal> byCat = app.financeTracker().expenseByCategory(currentFarm);
        if (!byCat.isEmpty()) {
            out.println(msg("console.dashboard.byCategory"));
            byCat.forEach((cat, total) -> out.println("    - " + cat + ": " + total.toPlainString()));
        }
    }

    private void askHealthGuide() {
        Species species = readEnum("console.animal.promptSpecies", Species.class);
        if (species == null) return;
        List<String> offered = app.healthRules().symptomsFor(species);
        out.println(msg("console.health.symptomsList", species, String.join(", ", offered)));
        String raw = readLine("console.health.promptSymptoms");
        if (raw == null) return;
        List<String> symptoms = Arrays.stream(raw.split(",")).map(String::trim).filter(s -> !s.isEmpty()).toList();
        HealthAdvice advice = app.healthGuide().suggest(species, symptoms, lang());
        out.println(msg("console.health.severity", advice.severity(), advice.callVetNow()));
        out.println(msg("console.health.issues", String.join("; ", advice.possibleIssues())));
        out.println(msg("console.health.firstAid"));
        for (String step : advice.firstAidSteps()) {
            out.println("    - " + step);
        }
        out.println(msg("console.health.vet", advice.vetContactHint()));
        if (advice.aiExplanation() != null) {
            out.println(msg("console.health.ai", advice.aiExplanation()));
        }
        out.println("  " + advice.disclaimer());
    }

    private void askFarmAssistant() {
        if (!requireFarm()) return;
        String question = readLine("console.assistant.promptQuestion");
        if (question == null) return;
        String answer = app.farmAssistant().ask(currentFarm, question, lang());
        out.println(msg("console.assistant.answer", answer));
    }

    private void qurbaniTarget() {
        Animal animal = selectAnimal();
        if (animal == null) return;
        Double targetKg = readDouble("console.qurbani.promptTargetKg");
        if (targetKg == null) return;
        LocalDate targetDate = readDateRequired("console.qurbani.promptTargetDate");
        if (targetDate == null) return;
        FatteningTarget target = app.profitCalculator().fatteningTarget(
                animal.getSpecies(), animal.getWeightKg(), targetKg, LocalDate.now(app.clock()), targetDate);
        out.println(msg("console.qurbani.result",
                target.daysLeft(), String.format(Locale.ROOT, "%.2f", target.requiredDailyGainKg()), target.realistic()));
    }

    private void changeLanguage() {
        Language chosen = readEnum("console.language.prompt", Language.class);
        if (chosen == null) return;
        currentUser.setLanguage(chosen);
        app.userRepository().save(currentUser);
        out.println(msg("console.language.changed", chosen));
    }

    private boolean requireFarm() {
        if (currentFarm == null) {
            out.println(msg("console.noFarm"));
            return false;
        }
        return true;
    }

    private Animal selectAnimal() {
        if (!requireFarm()) return null;
        List<Animal> animals = currentFarm.getAnimals();
        if (animals.isEmpty()) {
            out.println(msg("console.noAnimals"));
            return null;
        }
        printAnimalsList();
        Integer idx = readInt("console.animal.select");
        if (idx == null || idx < 1 || idx > animals.size()) {
            out.println(msg("console.invalid.number"));
            return null;
        }
        return animals.get(idx - 1);
    }

    private void printAnimalsList() {
        List<Animal> animals = currentFarm.getAnimals();
        for (int i = 0; i < animals.size(); i++) {
            Animal a = animals.get(i);
            out.printf(Locale.ROOT, "  %d. %s (%s, %.1f kg, %s)%n",
                    i + 1, a.getName(), a.getSpecies(), a.getWeightKg(), a.getGoal());
        }
    }

    private String readLine(String promptKey) {
        out.print(msg(promptKey));
        return in.hasNextLine() ? in.nextLine().trim() : null;
    }

    private Integer readInt(String promptKey) {
        String raw = readLine(promptKey);
        if (raw == null) return null;
        try {
            return Integer.parseInt(raw);
        } catch (NumberFormatException e) {
            out.println(msg("console.invalid.number"));
            return null;
        }
    }

    private Double readDouble(String promptKey) {
        String raw = readLine(promptKey);
        if (raw == null) return null;
        try {
            return Double.parseDouble(raw);
        } catch (NumberFormatException e) {
            out.println(msg("console.invalid.number"));
            return null;
        }
    }

    private BigDecimal readBigDecimal(String promptKey) {
        String raw = readLine(promptKey);
        if (raw == null) return null;
        try {
            return new BigDecimal(raw);
        } catch (NumberFormatException e) {
            out.println(msg("console.invalid.number"));
            return null;
        }
    }

    private LocalDate readDateOrToday(String promptKey) {
        String raw = readLine(promptKey);
        if (raw == null) return null;
        if (raw.isEmpty()) {
            return LocalDate.now(app.clock());
        }
        try {
            return LocalDate.parse(raw);
        } catch (DateTimeParseException e) {
            out.println(msg("console.invalid.date"));
            return null;
        }
    }

    private LocalDate readDateRequired(String promptKey) {
        String raw = readLine(promptKey);
        if (raw == null || raw.isEmpty()) {
            out.println(msg("console.invalid.date"));
            return null;
        }
        try {
            return LocalDate.parse(raw);
        } catch (DateTimeParseException e) {
            out.println(msg("console.invalid.date"));
            return null;
        }
    }

    private <E extends Enum<E>> E readEnum(String promptKey, Class<E> enumType) {
        out.print(msg(promptKey));
        return parseEnumLine(enumType);
    }

    private <E extends Enum<E>> E parseEnumLine(Class<E> enumType) {
        if (!in.hasNextLine()) return null;
        String raw = in.nextLine().trim().toUpperCase(Locale.ROOT);
        try {
            return Enum.valueOf(enumType, raw);
        } catch (IllegalArgumentException e) {
            out.println(msg("console.invalid.enum", Arrays.toString(enumType.getEnumConstants())));
            return null;
        }
    }

    private Language lang() {
        return currentUser.getLanguage();
    }

    private String msg(String key, Object... args) {
        return app.messages().get(lang(), key, args);
    }

    private String localize(String keyOrText) {
        MessageSource ms = app.messages();
        return ms.has(lang(), keyOrText) ? ms.get(lang(), keyOrText) : keyOrText;
    }
}
