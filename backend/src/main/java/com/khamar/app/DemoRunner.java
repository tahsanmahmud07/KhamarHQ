package com.khamar.app;

import com.khamar.config.AppConfig;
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
import com.khamar.feed.FeedItem;
import com.khamar.feed.FeedPlan;
import com.khamar.i18n.MessageSource;
import com.khamar.service.DashboardSummary;
import com.khamar.service.FatteningTarget;
import com.khamar.service.HealthAdvice;

import java.io.PrintStream;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Properties;

/**
 * Non-interactive offline demo that runs the full farm workflow once using the {@code mock} AI provider
 * (selected through {@code AIServiceFactory} so it works completely offline without an API key).
 */
public final class DemoRunner {

    private final AppWiring app;
    private final PrintStream out;

    public DemoRunner(AppWiring app, PrintStream out) {
        this.app = app;
        this.out = out;
    }

    public static void main(String[] args) {
        Properties props = new Properties();
        props.setProperty("ai.provider", "mock");
        AppConfig offlineConfig = AppConfig.fromProperties(props, Map.of(), "demo-offline");
        AppWiring wiring = AppWiring.create(offlineConfig, Clock.systemDefaultZone(), Map.of());
        new DemoRunner(wiring, System.out).run();
    }

    /** Executes the complete offline demo flow once. */
    public void run() {
        Language lang = Language.EN;
        MessageSource ms = app.messages();
        LocalDate today = LocalDate.now(app.clock());

        out.println(ms.get(lang, "console.demo.header"));
        out.println();

        // 1. Create user and DAIRY farm with budget, build roadmap, and show due reminders
        User farmer = new User("Demo Farmer", "demo@khamar.local", "demo-hash");
        app.userRepository().save(farmer);

        BigDecimal budget = new BigDecimal("250000.00");
        Farm farm = new Farm(farmer.getId(), "Shobuj Bangla Dairy", Goal.DAIRY, budget);
        app.farmRepository().save(farm);
        farmer.addFarmId(farm.getId());
        app.userRepository().save(farmer);

        out.println(ms.get(lang, "console.farm.created", farm.getName(), farm.getGoal(), farm.getBudget().toPlainString()));
        List<Task> roadmap = app.roadmapService().buildPlan(farm, budget, today);
        out.println(ms.get(lang, "console.farm.roadmapCreated", roadmap.size()));

        out.println(ms.get(lang, "console.reminders.title"));
        for (Task reminder : app.taskEngine().dueReminders(farm)) {
            out.println(ms.get(lang, "console.tasks.item",
                    reminder.getType(), localize(ms, lang, reminder.getTitle()), reminder.getDueDate()));
        }
        out.println();

        // 2. Add one cow and one goat (and generate care + weigh-in tasks for each)
        Cow cow = new Cow("Lali", Goal.DAIRY, 24, 280.0, today.minusDays(14));
        Goat goat = new Goat("Moti", Goal.GOAT_MEAT, 10, 22.0, today.minusDays(14));
        farm.addAnimal(cow);
        farm.addAnimal(goat);
        app.farmRepository().save(farm);
        app.taskEngine().generateAnimalTasks(cow, farm);
        app.taskEngine().generateAnimalTasks(goat, farm);
        out.println(ms.get(lang, "console.animal.added", cow.getSpecies(), cow.getName(), cow.getWeightKg()));
        out.println(ms.get(lang, "console.animal.added", goat.getSpecies(), goat.getName(), goat.getWeightKg()));
        out.println();

        // 3. Log weights
        cow.logWeight(today, 286.5);
        goat.logWeight(today, 23.4);
        app.farmRepository().save(farm);
        out.println(ms.get(lang, "console.weight.logged", cow.getName(), cow.getWeightKg()));
        out.println(ms.get(lang, "console.weight.logged", goat.getName(), goat.getWeightKg()));
        out.println();

        // 4. Print daily feed plans (cow and goat visibly differ in mix, kg, and daily cost)
        printFeedPlan(ms, lang, cow.getName(), cow.getSpecies(), cow.getWeightKg(), cow.getGoal(),
                app.feedPlanner().dailyPlan(cow));
        printFeedPlan(ms, lang, goat.getName(), goat.getSpecies(), goat.getWeightKg(), goat.getGoal(),
                app.feedPlanner().dailyPlan(goat));
        out.println();

        // 5. Print this week's tasks
        out.println(ms.get(lang, "console.tasks.weeklyHeader"));
        for (Task task : app.taskEngine().weeklyTasks(farm)) {
            out.println(ms.get(lang, "console.tasks.item",
                    task.getType(), localize(ms, lang, task.getTitle()), task.getDueDate()));
        }
        out.println();

        // 6. Add transactions
        Transaction t1 = app.financeTracker().addTransaction(farm, new Transaction(
                new BigDecimal("120000.00"), TransactionType.EXPENSE, TransactionCategory.PURCHASE,
                today.minusDays(14), cow.getId(), "Dairy cow purchase"));
        Transaction t2 = app.financeTracker().addTransaction(farm, new Transaction(
                new BigDecimal("15000.00"), TransactionType.EXPENSE, TransactionCategory.PURCHASE,
                today.minusDays(14), goat.getId(), "Goat purchase"));
        Transaction t3 = app.financeTracker().addTransaction(farm, new Transaction(
                new BigDecimal("8500.00"), TransactionType.EXPENSE, TransactionCategory.FEED,
                today.minusDays(7), null, "Monthly fodder and concentrate"));
        Transaction t4 = app.financeTracker().addTransaction(farm, new Transaction(
                new BigDecimal("24000.00"), TransactionType.INCOME, TransactionCategory.MILK_SALE,
                today, cow.getId(), "First month milk sales"));
        for (Transaction tx : List.of(t1, t2, t3, t4)) {
            out.println(ms.get(lang, "console.tx.added", tx.getType(), tx.getAmount().toPlainString(), tx.getCategory()));
        }
        out.println();

        // 7. Print profit summary and dashboard
        DashboardSummary summary = app.dashboard().summary(farm);
        out.println(ms.get(lang, "console.dashboard.header", farm.getName()));
        out.println(ms.get(lang, "console.dashboard.animals", summary.animalsBySpecies()));
        out.println(ms.get(lang, "console.dashboard.tasks", summary.openTasks(), summary.overdueTasks()));
        out.println(ms.get(lang, "console.dashboard.income", summary.totalIncome().toPlainString()));
        out.println(ms.get(lang, "console.dashboard.expense", summary.totalExpense().toPlainString()));
        out.println(ms.get(lang, "console.dashboard.profit", summary.profit().toPlainString()));
        out.println(ms.get(lang, "console.dashboard.byCategory"));
        app.financeTracker().expenseByCategory(farm)
                .forEach((cat, total) -> out.println("    - " + cat + ": " + total.toPlainString() + " BDT"));
        out.println();

        // 8. Offline health guide, farm assistant (MockAIService), and Qurbani weight target
        HealthAdvice advice = app.healthGuide().suggest(Species.COW, List.of("fever", "not-eating"), lang);
        out.println(ms.get(lang, "console.health.severity", advice.severity(), advice.callVetNow()));
        out.println(ms.get(lang, "console.health.issues", String.join("; ", advice.possibleIssues())));
        out.println("  " + advice.disclaimer());

        String aiReply = app.farmAssistant().ask(farm, "How should I keep my dairy cow shed clean?", lang);
        out.println(ms.get(lang, "console.assistant.answer", aiReply));

        FatteningTarget target = app.profitCalculator().fatteningTarget(
                Species.COW, cow.getWeightKg(), 340.0, today, today.plusDays(90));
        out.println(ms.get(lang, "console.qurbani.result",
                target.daysLeft(), String.format(Locale.ROOT, "%.2f", target.requiredDailyGainKg()), target.realistic()));

        out.println();
        out.println(ms.get(lang, "console.demo.done"));
    }

    private void printFeedPlan(MessageSource ms, Language lang, String name, Species species,
                               double weightKg, Goal goal, FeedPlan plan) {
        out.println(ms.get(lang, "console.feed.header", name, species, weightKg, goal));
        for (FeedItem item : plan.items()) {
            out.println(ms.get(lang, "console.feed.item",
                    localize(ms, lang, item.feedName()), String.format(Locale.ROOT, "%.2f", item.kgPerDay())));
        }
        out.println(ms.get(lang, "console.feed.cost", plan.dailyCost().toPlainString()));
    }

    private String localize(MessageSource ms, Language lang, String key) {
        return ms.has(lang, key) ? ms.get(lang, key) : key;
    }
}
