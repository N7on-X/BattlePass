package io.github.n7onx.asterpass.managers;

import io.github.n7onx.asterpass.models.WeeklyMission;
import org.bukkit.configuration.ConfigurationSection;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;

/** The weekly quests from weekly.yml. Weeks open one after another, counted from the season start, and stay open. */
public final class WeeklyMissions {

    public record Week(int number, String name, List<WeeklyMission> missions) {}

    public static final WeeklyMissions NONE = new WeeklyMissions(7, List.of());
    private static final int MAX_KEY_LENGTH = 200;

    private final int daysPerWeek;
    private final List<Week> weeks;

    private WeeklyMissions(int daysPerWeek, List<Week> weeks) {
        this.daysPerWeek = daysPerWeek;
        this.weeks = List.copyOf(weeks);
    }

    public static WeeklyMissions read(ConfigurationSection config, Consumer<String> warning) {
        ConfigurationSection section = config.getConfigurationSection("weeks");
        if (section == null || !config.getBoolean("enabled", true)) return NONE;
        List<Week> weeks = new ArrayList<>();
        // Numbered 1, 2, 3...: a gap would leave a week that never opens.
        for (int number = 1; section.isConfigurationSection(String.valueOf(number)); number++) {
            ConfigurationSection week = section.getConfigurationSection(String.valueOf(number));
            weeks.add(new Week(number, week.getString("name", "Week " + number), readMissions(week, number, warning)));
        }
        if (weeks.size() < section.getKeys(false).size()) {
            warning.accept("weekly.yml: weeks must be numbered 1, 2, 3 and so on without a gap. Loaded " + weeks.size() + ".");
        }
        return new WeeklyMissions(Math.max(1, config.getInt("days-per-week", 7)), weeks);
    }

    private static List<WeeklyMission> readMissions(ConfigurationSection week, int number, Consumer<String> warning) {
        List<WeeklyMission> missions = new ArrayList<>();
        ConfigurationSection quests = week.getConfigurationSection("quests");
        if (quests == null) return missions;
        for (String id : quests.getKeys(false)) {
            ConfigurationSection quest = quests.getConfigurationSection(id);
            String type = quest == null ? "" : quest.getString("type", "").toUpperCase(Locale.ROOT);
            if (type.isBlank() || id.length() > MAX_KEY_LENGTH) {
                warning.accept("weekly.yml: quest '" + id + "' of week " + number + " has no type or too long a name. Skipping.");
                continue;
            }
            int amount = Math.max(1, quest.getInt("amount", 1));
            String name = quest.getString("name", type.replace('_', ' ') + " <amount>").replace("<amount>", String.format(Locale.ROOT, "%,d", amount));
            missions.add(new WeeklyMission(number, id, name, type, quest.getString("target", "ANY"),
                    quest.getStringList("additional-targets"), amount, Math.max(0, quest.getInt("xp", 0)), quest.getBoolean("premium")));
        }
        return List.copyOf(missions);
    }

    public List<Week> weeks() {
        return weeks;
    }

    public int unlockedWeeks(LocalDateTime seasonStart, LocalDateTime now) {
        if (seasonStart == null || weeks.isEmpty()) return 0;
        long days = Math.max(0, ChronoUnit.DAYS.between(seasonStart, now));
        return (int) Math.min(weeks.size(), days / daysPerWeek + 1);
    }

    public LocalDateTime opensAt(int week, LocalDateTime seasonStart) {
        return seasonStart.plusDays((long) daysPerWeek * (week - 1));
    }
}
