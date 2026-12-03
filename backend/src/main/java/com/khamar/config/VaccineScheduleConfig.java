package com.khamar.config;

import com.khamar.domain.VaccineDose;
import com.khamar.domain.enums.DoseType;
import com.khamar.domain.enums.Species;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * Care schedule (vaccines, deworming, breeding checks) from {@code config/vaccine-schedule.properties}.
 * <pre>
 * cow.doses=fmd,deworming
 * cow.fmd.name=vaccine.fmd              (i18n key)
 * cow.fmd.type=VACCINE                  (DoseType)
 * cow.fmd.due-at-age-months=4
 * cow.fmd.repeat-every-months=6         (optional)
 * </pre>
 * The whole file is parsed and validated on creation (fail fast).
 */
public final class VaccineScheduleConfig {

    public static final String RESOURCE = "config/vaccine-schedule.properties";

    private final Map<Species, List<VaccineDose>> doses = new EnumMap<>(Species.class);

    public VaccineScheduleConfig(AppConfig config) {
        for (Species species : Species.values()) {
            if (!species.isSupported()) {
                doses.put(species, List.of());
                continue;
            }
            List<VaccineDose> list = new ArrayList<>();
            for (String id : config.requireList(species.configKey() + ".doses")) {
                String base = species.configKey() + "." + id + ".";
                Integer repeat = config.find(base + "repeat-every-months").isPresent()
                        ? config.requireInt(base + "repeat-every-months")
                        : null;
                list.add(new VaccineDose(
                        config.require(base + "name"),
                        config.requireEnum(base + "type", DoseType.class),
                        config.requireInt(base + "due-at-age-months"),
                        repeat));
            }
            doses.put(species, List.copyOf(list));
        }
    }

    /** @return the shared default schedule, loaded once from the classpath. */
    public static VaccineScheduleConfig defaults() {
        return Holder.DEFAULTS;
    }

    /** @return the schedule for the species (empty for unsupported species). */
    public List<VaccineDose> dosesFor(Species species) {
        return doses.getOrDefault(species, List.of());
    }

    private static final class Holder {
        private static final VaccineScheduleConfig DEFAULTS = new VaccineScheduleConfig(AppConfig.load(RESOURCE));
    }
}
