package com.khamar.app;

import com.khamar.ai.AIService;
import com.khamar.ai.AIServiceFactory;
import com.khamar.config.AppConfig;
import com.khamar.config.AssistantRules;
import com.khamar.config.FeedRules;
import com.khamar.config.HealthRules;
import com.khamar.config.RoadmapConfig;
import com.khamar.config.TaskRules;
import com.khamar.config.VetContacts;
import com.khamar.domain.Farm;
import com.khamar.domain.User;
import com.khamar.domain.enums.Species;
import com.khamar.feed.CowFeed;
import com.khamar.feed.FeedStrategy;
import com.khamar.feed.GoatFeed;
import com.khamar.i18n.MessageSource;
import com.khamar.repository.InMemoryRepository;
import com.khamar.repository.Repository;
import com.khamar.service.Dashboard;
import com.khamar.service.FarmAssistant;
import com.khamar.service.FeedPlanner;
import com.khamar.service.FinanceTracker;
import com.khamar.service.HealthGuide;
import com.khamar.service.ProfitCalculator;
import com.khamar.service.RoadmapService;
import com.khamar.service.TaskEngine;

import java.time.Clock;
import java.util.EnumMap;
import java.util.Map;

/**
 * Hand-wired object graph for the console application and demo runner (no static singletons).
 */
public final class AppWiring {

    private final Clock clock;
    private final MessageSource messages;
    private final HealthRules healthRules;
    private final Repository<User> userRepository;
    private final Repository<Farm> farmRepository;
    private final AIService aiService;
    private final ProfitCalculator profitCalculator;
    private final FeedPlanner feedPlanner;
    private final TaskEngine taskEngine;
    private final RoadmapService roadmapService;
    private final HealthGuide healthGuide;
    private final FinanceTracker financeTracker;
    private final Dashboard dashboard;
    private final FarmAssistant farmAssistant;

    private AppWiring(Clock clock,
                      MessageSource messages,
                      HealthRules healthRules,
                      Repository<User> userRepository,
                      Repository<Farm> farmRepository,
                      AIService aiService,
                      ProfitCalculator profitCalculator,
                      FeedPlanner feedPlanner,
                      TaskEngine taskEngine,
                      RoadmapService roadmapService,
                      HealthGuide healthGuide,
                      FinanceTracker financeTracker,
                      Dashboard dashboard,
                      FarmAssistant farmAssistant) {
        this.clock = clock;
        this.messages = messages;
        this.healthRules = healthRules;
        this.userRepository = userRepository;
        this.farmRepository = farmRepository;
        this.aiService = aiService;
        this.profitCalculator = profitCalculator;
        this.feedPlanner = feedPlanner;
        this.taskEngine = taskEngine;
        this.roadmapService = roadmapService;
        this.healthGuide = healthGuide;
        this.financeTracker = financeTracker;
        this.dashboard = dashboard;
        this.farmAssistant = farmAssistant;
    }

    /** Wires all repositories, strategies, configs, AI service and domain services by hand. */
    public static AppWiring create(AppConfig config, Clock clock, Map<String, String> environment) {
        MessageSource messages = new MessageSource();
        FeedRules feedRules = FeedRules.load();
        HealthRules healthRules = HealthRules.load();
        RoadmapConfig roadmapConfig = RoadmapConfig.load();
        TaskRules taskRules = TaskRules.load();
        VetContacts vetContacts = VetContacts.load();
        AssistantRules assistantRules = AssistantRules.load();

        Repository<User> userRepo = new InMemoryRepository<>();
        Repository<Farm> farmRepo = new InMemoryRepository<>();
        AIService aiService = AIServiceFactory.create(config, clock, environment);

        Map<Species, FeedStrategy> strategies = new EnumMap<>(Species.class);
        strategies.put(Species.COW, new CowFeed(feedRules));
        strategies.put(Species.GOAT, new GoatFeed(feedRules));

        ProfitCalculator profitCalculator = new ProfitCalculator(feedRules);
        FeedPlanner feedPlanner = new FeedPlanner(strategies);
        TaskEngine taskEngine = new TaskEngine(clock, farmRepo, taskRules);
        RoadmapService roadmapService = new RoadmapService(
                clock, profitCalculator, taskEngine, aiService, roadmapConfig, messages);
        HealthGuide healthGuide = new HealthGuide(aiService, healthRules, vetContacts, messages);
        FinanceTracker financeTracker = new FinanceTracker(farmRepo);
        Dashboard dashboard = new Dashboard(financeTracker, taskEngine);
        FarmAssistant farmAssistant = new FarmAssistant(aiService, assistantRules, messages);

        return new AppWiring(clock, messages, healthRules, userRepo, farmRepo, aiService,
                profitCalculator, feedPlanner, taskEngine, roadmapService, healthGuide,
                financeTracker, dashboard, farmAssistant);
    }

    public Clock clock() { return clock; }
    public MessageSource messages() { return messages; }
    public HealthRules healthRules() { return healthRules; }
    public Repository<User> userRepository() { return userRepository; }
    public Repository<Farm> farmRepository() { return farmRepository; }
    public AIService aiService() { return aiService; }
    public ProfitCalculator profitCalculator() { return profitCalculator; }
    public FeedPlanner feedPlanner() { return feedPlanner; }
    public TaskEngine taskEngine() { return taskEngine; }
    public RoadmapService roadmapService() { return roadmapService; }
    public HealthGuide healthGuide() { return healthGuide; }
    public FinanceTracker financeTracker() { return financeTracker; }
    public Dashboard dashboard() { return dashboard; }
    public FarmAssistant farmAssistant() { return farmAssistant; }
}
