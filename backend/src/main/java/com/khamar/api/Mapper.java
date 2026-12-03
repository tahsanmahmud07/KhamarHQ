package com.khamar.api;

import com.khamar.api.dto.AnimalDtos.*;
import com.khamar.api.dto.AuthDtos.*;
import com.khamar.api.dto.FarmDtos.*;
import com.khamar.api.dto.OperationDtos.*;
import com.khamar.config.HealthRules;
import com.khamar.domain.*;
import com.khamar.domain.enums.*;
import com.khamar.exception.InvalidInputException;
import com.khamar.exception.UnsupportedSpeciesException;
import com.khamar.feed.FeedItem;
import com.khamar.feed.FeedPlan;
import com.khamar.i18n.MessageKeys;
import com.khamar.i18n.MessageSource;
import com.khamar.service.DashboardSummary;
import com.khamar.service.FatteningTarget;
import com.khamar.service.HealthAdvice;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** Converts between domain entities/value objects and API DTO records. */
public final class Mapper {

    private final MessageSource messages;

    public Mapper(MessageSource messages) {
        this.messages = messages;
    }

    public UserDto toUserDto(User user) {
        return new UserDto(
                user.getId(),
                user.getName(),
                user.getEmail(),
                user.getLanguage().name(),
                user.getFarmIds());
    }

    public FarmDto toFarmDto(Farm farm) {
        return new FarmDto(
                farm.getId(),
                farm.getOwnerId(),
                farm.getName(),
                farm.getGoal().name(),
                farm.getBudget(),
                farm.getAnimals().size(),
                farm.getTasks().size(),
                farm.getTransactions().size());
    }

    public DashboardDto toDashboardDto(DashboardSummary summary) {
        Map<String, Long> bySpecies = new LinkedHashMap<>();
        summary.animalsBySpecies().forEach((k, v) -> bySpecies.put(k.name(), v));
        return new DashboardDto(
                bySpecies,
                summary.openTasks(),
                summary.overdueTasks(),
                summary.totalExpense(),
                summary.totalIncome(),
                summary.profit());
    }

    public Animal toAnimal(CreateAnimalRequest req, LocalDate defaultDate) {
        if (req == null) {
            throw new InvalidInputException(MessageKeys.ERROR_REQUIRED, "body");
        }
        Species species = parseEnum(req.species(), Species.class, "species");
        Goal goal = parseEnum(req.goal(), Goal.class, "goal");
        if (req.ageMonths() == null) {
            throw new InvalidInputException(MessageKeys.ERROR_REQUIRED, "ageMonths");
        }
        if (req.weightKg() == null) {
            throw new InvalidInputException(MessageKeys.ERROR_REQUIRED, "weightKg");
        }
        LocalDate acquiredOn = req.acquiredOn() != null ? req.acquiredOn() : defaultDate;
        return switch (species) {
            case COW -> new Cow(req.name(), goal, req.ageMonths(), req.weightKg(), acquiredOn);
            case GOAT -> new Goat(req.name(), goal, req.ageMonths(), req.weightKg(), acquiredOn);
            default -> throw new UnsupportedSpeciesException(species);
        };
    }

    public AnimalDto toAnimalDto(Animal animal) {
        return new AnimalDto(
                animal.getId(),
                animal.getName(),
                animal.getSpecies().name(),
                animal.getGoal().name(),
                animal.getAgeMonths(),
                animal.getWeightKg(),
                animal.getAcquiredOn());
    }

    public AnimalDetailDto toAnimalDetailDto(Animal animal, Language lang) {
        List<WeightEntryDto> weights = animal.getWeightHistory().stream()
                .map(w -> new WeightEntryDto(w.date(), w.kg()))
                .toList();
        List<HealthRecordDto> records = animal.getHealthRecords().stream()
                .map(this::toHealthRecordDto)
                .toList();
        List<VaccineDoseDto> schedule = animal.vaccineSchedule().stream()
                .map(d -> new VaccineDoseDto(
                        d.vaccineName(),
                        localize(lang, d.vaccineName()),
                        d.type().name(),
                        d.dueAtAgeMonths(),
                        d.repeatEveryMonths()))
                .toList();
        return new AnimalDetailDto(
                animal.getId(),
                animal.getName(),
                animal.getSpecies().name(),
                animal.getGoal().name(),
                animal.getAgeMonths(),
                animal.getWeightKg(),
                animal.getAcquiredOn(),
                weights,
                records,
                schedule);
    }

    public HealthRecordDto toHealthRecordDto(HealthRecord record) {
        return new HealthRecordDto(
                record.symptom(),
                record.date(),
                record.severity().name(),
                record.note());
    }

    public FeedPlanDto toFeedPlanDto(FeedPlan plan, Language lang) {
        List<FeedItemDto> items = plan.items().stream()
                .map(i -> new FeedItemDto(i.feedName(), localize(lang, i.feedName()), i.kgPerDay()))
                .toList();
        return new FeedPlanDto(items, plan.dailyCost());
    }

    public FatteningTargetDto toFatteningTargetDto(FatteningTarget target) {
        return new FatteningTargetDto(target.daysLeft(), target.requiredDailyGainKg(), target.realistic());
    }

    public TaskDto toTaskDto(Task task, Language lang) {
        return new TaskDto(
                task.getId(),
                task.getTitle(),
                localize(lang, task.getTitle()),
                task.getDueDate(),
                task.isDone(),
                task.getAnimalId(),
                task.getType().name());
    }

    public Transaction toTransaction(CreateTransactionRequest req, LocalDate defaultDate) {
        if (req == null) {
            throw new InvalidInputException(MessageKeys.ERROR_REQUIRED, "body");
        }
        TransactionType type = parseEnum(req.type(), TransactionType.class, "type");
        TransactionCategory category = parseEnum(req.category(), TransactionCategory.class, "category");
        LocalDate date = req.date() != null ? req.date() : defaultDate;
        return new Transaction(req.amount(), type, category, date, req.animalId(), req.note());
    }

    public TransactionDto toTransactionDto(Transaction tx) {
        return new TransactionDto(
                tx.getId(),
                tx.getAmount(),
                tx.getType().name(),
                tx.getCategory().name(),
                tx.getDate(),
                tx.getAnimalId(),
                tx.getNote());
    }

    public HealthAdviceDto toHealthAdviceDto(HealthAdvice advice) {
        return new HealthAdviceDto(
                advice.matchedSymptoms(),
                advice.possibleIssues(),
                advice.firstAidSteps(),
                advice.severity().name(),
                advice.callVetNow(),
                advice.vetContactHint(),
                advice.aiExplanation(),
                advice.disclaimer());
    }

    public MetaOptionsDto toMetaOptionsDto(HealthRules healthRules, Language lang) {
        Map<String, List<OptionItemDto>> symptomsBySpecies = new LinkedHashMap<>();
        for (Species s : Species.values()) {
            if (!s.isSupported()) {
                continue;
            }
            List<OptionItemDto> items = healthRules.symptomsFor(s).stream()
                    .map(key -> new OptionItemDto(key, localize(lang, MessageKeys.SYMPTOM_PREFIX + key)))
                    .toList();
            symptomsBySpecies.put(s.name(), items);
        }
        return new MetaOptionsDto(
                enumNames(Goal.values()),
                enumNames(Species.values()),
                enumNames(TransactionCategory.values()),
                enumNames(Severity.values()),
                enumNames(Language.values()),
                enumNames(TransactionType.values()),
                enumNames(TaskType.values()),
                enumNames(DoseType.values()),
                symptomsBySpecies);
    }

    public <E extends Enum<E>> E parseEnum(String raw, Class<E> enumType, String field) {
        if (raw == null || raw.isBlank()) {
            throw new InvalidInputException(MessageKeys.ERROR_REQUIRED, field);
        }
        try {
            return Enum.valueOf(enumType, raw.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            throw new InvalidInputException(MessageKeys.ERROR_REQUIRED, field);
        }
    }

    public Map<String, BigDecimal> toCategoryMap(Map<TransactionCategory, BigDecimal> map) {
        Map<String, BigDecimal> result = new LinkedHashMap<>();
        map.forEach((k, v) -> result.put(k.name(), v));
        return result;
    }

    private List<String> enumNames(Enum<?>[] values) {
        return Arrays.stream(values).map(Enum::name).toList();
    }

    private String localize(Language lang, String key) {
        return messages.has(lang, key) ? messages.get(lang, key) : key;
    }
}
