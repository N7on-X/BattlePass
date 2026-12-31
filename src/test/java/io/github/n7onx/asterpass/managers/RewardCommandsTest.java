package io.github.n7onx.asterpass.managers;

import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class RewardCommandsTest {
    private final Money money = mock(Money.class);
    private RewardCommands commands;

    @BeforeEach
    void setUp() throws Exception {
        YamlConfiguration config = new YamlConfiguration();
        config.loadFromString("""
                reward-shortcuts:
                  money: {command: VAULT, icon: GOLD_INGOT}
                  key: {command: "crate key give <player> <1> <2>", icon: TRIPWIRE_HOOK}
                  tag: {command: ""}
                """);
        commands = new RewardCommands(config, money, label -> !label.equals("missing"));
    }

    @Test
    void fillsShortcutsAndPlainCommands() {
        when(money.isAvailable()).thenReturn(true);
        assertEquals("crate key give Steve rare 2", commands.resolve("@key rare 2", "Steve").command());
        assertEquals("say Steve", commands.resolve("/say <player>", "Steve").command());
        assertEquals(500, commands.resolve("@money 500", "Steve").money());
    }

    @Test
    void refusesWhatCannotBeDelivered() {
        for (String reward : new String[] {"@key rare", "@tag legend", "@unknown 1", "missing <player>", "@money 500", "@money", "@money -5", "@money x"}) {
            RewardCommands.Action action = commands.resolve(reward, "Steve");
            assertNotNull(action.problem(), reward);
            assertNull(action.command(), reward);
        }
    }
}
