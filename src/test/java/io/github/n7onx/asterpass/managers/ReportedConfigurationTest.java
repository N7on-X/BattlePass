package io.github.n7onx.asterpass.managers;

import io.github.n7onx.asterpass.AsterPass;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class ReportedConfigurationTest {
    @TempDir
    Path dataFolder;

    @Test
    void worldBlacklistAndActionbarDurationsLoadAndReload() throws Exception {
        AsterPass plugin = mock(AsterPass.class);
        YamlConfiguration yaml = new YamlConfiguration();
        yaml.loadFromString("""
                missions:
                  disabled-worlds: [world_nether]
                  actionbar:
                    progress-duration: 3
                    completed-duration: 7
                """);
        when(plugin.getConfig()).thenReturn(yaml);
        when(plugin.getDataFolder()).thenReturn(dataFolder.toFile());
        for (String file : List.of("missions.yml", "messages.yml", "BattlePassFREE.yml", "BattlePassPREMIUM.yml")) {
            Files.writeString(dataFolder.resolve(file), "");
        }
        ConfigManager config = new ConfigManager(plugin);

        assertTrue(config.isMissionWorldDisabled("WORLD_NETHER"));
        assertFalse(config.isMissionWorldDisabled("world"));
        assertEquals(3, config.getActionbarProgressDuration());
        assertEquals(7, config.getActionbarCompletedDuration());

        yaml.set("missions.disabled-worlds", List.of());
        yaml.set("missions.actionbar.progress-duration", 5);
        config.reload();
        assertFalse(config.isMissionWorldDisabled("world_nether"));
        assertEquals(5, config.getActionbarProgressDuration());
    }
}
