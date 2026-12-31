package io.github.n7onx.asterpass.listeners;

import io.github.n7onx.asterpass.AsterPass;
import io.github.n7onx.asterpass.managers.ConfigManager;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class PlayerKillCooldownTest {
    @Test
    void repeatedKillsOfOnePlayerCountOncePerCooldown() {
        AsterPass plugin = mock(AsterPass.class);
        ConfigManager config = mock(ConfigManager.class);
        when(plugin.getConfigManager()).thenReturn(config);
        when(config.getKillCooldownMinutes()).thenReturn(10);
        CombatMissionTracker tracker = new CombatMissionTracker(plugin);
        UUID killer = UUID.randomUUID();
        UUID victim = UUID.randomUUID();

        assertTrue(tracker.countsAsNewKill(killer, victim, 0));
        assertFalse(tracker.countsAsNewKill(killer, victim, 599_999));
        assertTrue(tracker.countsAsNewKill(killer, UUID.randomUUID(), 1));
        assertTrue(tracker.countsAsNewKill(victim, killer, 1));
        assertTrue(tracker.countsAsNewKill(killer, victim, 600_000));
        when(config.getKillCooldownMinutes()).thenReturn(0);
        assertTrue(tracker.countsAsNewKill(killer, victim, 600_001));
        assertTrue(tracker.countsAsNewKill(killer, victim, 600_001));
    }
}
