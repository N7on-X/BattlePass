package io.github.n7onx.asterpass.managers;

import io.github.n7onx.asterpass.models.PlayerData;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class WeeklyMissionsTest {
    private final List<String> warnings = new ArrayList<>();

    private WeeklyMissions read(String yaml) throws Exception {
        YamlConfiguration config = new YamlConfiguration();
        config.loadFromString(yaml);
        return WeeklyMissions.read(config, warnings::add);
    }

    @Test
    void weeksOpenOneByOneAndStayOpen() throws Exception {
        WeeklyMissions weekly = read("""
                weeks:
                  1: {quests: {a: {type: KILL_MOB, target: ZOMBIE, amount: 1500, name: "Kill <amount>", xp: 900}}}
                  2: {quests: {a: {type: play_time, premium: true}}}
                """);
        LocalDateTime start = LocalDateTime.of(2026, 1, 1, 18, 30);

        assertEquals(0, weekly.unlockedWeeks(null, start));
        assertEquals(1, weekly.unlockedWeeks(start, start));
        assertEquals(1, weekly.unlockedWeeks(start, start.plusDays(7).minusSeconds(1)));
        assertEquals(2, weekly.unlockedWeeks(start, start.plusDays(7)));
        assertEquals(2, weekly.unlockedWeeks(start, start.plusDays(300)));
        assertEquals(start.plusDays(7), weekly.opensAt(2, start));
        assertEquals("Kill 1,500", weekly.weeks().get(0).missions().get(0).name);
        assertEquals("PLAY_TIME", weekly.weeks().get(1).missions().get(0).type);
        assertNotEquals(weekly.weeks().get(0).missions().get(0).progressKey(), weekly.weeks().get(1).missions().get(0).progressKey());
        PlayerData player = new PlayerData(java.util.UUID.randomUUID());
        assertTrue(weekly.weeks().get(0).missions().get(0).isAvailableTo(player));
        assertFalse(weekly.weeks().get(1).missions().get(0).isAvailableTo(player));
        player.premiumGranted = true;
        assertTrue(weekly.weeks().get(1).missions().get(0).isAvailableTo(player));
        assertTrue(warnings.isEmpty());
    }

    @Test
    void reportsGapsAndQuestsWithoutTypeAndCanBeSwitchedOff() throws Exception {
        WeeklyMissions weekly = read("weeks:\n  1: {quests: {a: {target: ANY}}}\n  3: {quests: {}}\n");
        assertEquals(1, weekly.weeks().size());
        assertTrue(weekly.weeks().get(0).missions().isEmpty());
        assertEquals(2, warnings.size());
        assertSame(WeeklyMissions.NONE, read("enabled: false\nweeks:\n  1: {quests: {}}\n"));
        assertEquals(0, WeeklyMissions.NONE.unlockedWeeks(LocalDateTime.now(), LocalDateTime.now()));
    }
}
