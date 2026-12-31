package io.github.n7onx.asterpass;

import io.github.n7onx.asterpass.managers.WeeklyMissions;
import io.github.n7onx.asterpass.models.Mission;
import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.EntityType;
import org.junit.jupiter.api.Test;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

/** The ready-made files must work as they are. */
class PremadeConfigTest {
    private static final Set<String> TYPES = Set.of("KILL_PLAYER", "KILL_MOB", "DAMAGE_DEALT", "DAMAGE_TAKEN", "MINE_BLOCK", "BREAK_BLOCK",
            "PLACE_BLOCK", "CRAFT_ITEM", "SMELT_ITEM", "ENCHANT_ITEM", "EAT_ITEM", "FISH_ITEM", "BREED_ANIMAL", "TAME_ANIMAL",
            "SHEAR_SHEEP", "TRADE_VILLAGER", "WALK_DISTANCE", "GAIN_XP", "PLAY_TIME");
    private static final Set<String> MATERIAL_TYPES = Set.of("MINE_BLOCK", "BREAK_BLOCK", "PLACE_BLOCK", "CRAFT_ITEM", "SMELT_ITEM",
            "ENCHANT_ITEM", "EAT_ITEM", "FISH_ITEM");

    private static YamlConfiguration load(String name) throws Exception {
        YamlConfiguration config = new YamlConfiguration();
        config.load(new InputStreamReader(PremadeConfigTest.class.getResourceAsStream("/" + name), StandardCharsets.UTF_8));
        return config;
    }

    @Test
    void fiftyTiersOnBothTracks() throws Exception {
        ConfigurationSection shortcuts = load("config.yml").getConfigurationSection("reward-shortcuts");
        for (String file : List.of("BattlePassFREE.yml", "BattlePassPREMIUM.yml")) {
            YamlConfiguration rewards = load(file);
            assertEquals(load("config.yml").getInt("experience.max-level"), rewards.getKeys(false).size());
            for (int tier = 1; tier <= 50; tier++) {
                ConfigurationSection level = rewards.getConfigurationSection("level-" + tier);
                assertNotNull(level, file + " " + tier);
                ConfigurationSection items = level.getConfigurationSection("items");
                if (items == null) checkReward(level, shortcuts);
                else for (String key : items.getKeys(false)) checkReward(items.getConfigurationSection(key), shortcuts);
            }
        }
    }

    private void checkReward(ConfigurationSection reward, ConfigurationSection shortcuts) {
        String path = reward.getCurrentPath();
        assertFalse(reward.getString("display", "").isBlank(), path);
        String command = reward.getString("command");
        if (command == null) assertNotNull(Material.getMaterial(reward.getString("material", "")), path);
        else if (command.startsWith("@")) assertTrue(shortcuts.contains(command.substring(1).split(" ")[0]), path);
        else assertTrue(command.startsWith("apass giveitem "), path);
    }

    @Test
    void fourWeeksAndFiveDailyQuestsUseKnownTargets() throws Exception {
        List<WeeklyMissions.Week> weeks = WeeklyMissions.read(load("weekly.yml"), warning -> fail(warning)).weeks();
        assertEquals(4, weeks.size());
        for (WeeklyMissions.Week week : weeks) {
            assertEquals(7, week.missions().stream().filter(mission -> !mission.premium).count());
            assertEquals(4, week.missions().stream().filter(mission -> mission.premium).count());
            for (Mission mission : week.missions()) {
                checkTarget(mission.type, mission.target);
                mission.additionalTargets.forEach(target -> checkTarget(mission.type, target));
            }
        }
        YamlConfiguration daily = load("missions.yml");
        assertEquals(5, daily.getInt("daily-missions-count"));
        ConfigurationSection pool = daily.getConfigurationSection("mission-pools");
        for (String key : pool.getKeys(false)) checkTarget(pool.getString(key + ".type"), pool.getString(key + ".target"));
        assertEquals(28, load("config.yml").getInt("season.duration"));
    }

    private void checkTarget(String type, String target) {
        assertTrue(TYPES.contains(type), type);
        if (target.equals("ANY")) return;
        if (MATERIAL_TYPES.contains(type)) assertNotNull(Material.getMaterial(target), target);
        else if (type.equals("KILL_MOB")) assertDoesNotThrow(() -> EntityType.valueOf(target));
    }

    @Test
    void menusHaveValidMaterialsAndNoOverlappingButtons() throws Exception {
        YamlConfiguration menus = load("menus.yml");
        for (String menu : List.of("home", "rewards", "quest-selector", "daily-quests", "week-quests", "premium", "shop", "leaderboard")) {
            int size = menus.getInt(menu + ".rows") * 9;
            assertEquals("ALL", menus.getString(menu + ".frame"));
            Set<Integer> content = new HashSet<>();
            for (String key : menus.getConfigurationSection(menu).getKeys(false)) {
                if (key.endsWith("-slots")) {
                    for (int slot : menus.getIntegerList(menu + "." + key)) {
                        assertTrue(slot < size && content.add(slot), menu + "." + key + " " + slot);
                    }
                }
            }
            for (String key : menus.getConfigurationSection(menu).getKeys(false)) {
                String path = menu + "." + key;
                if (menus.contains(path + ".slot")) assertTrue(menus.getInt(path + ".slot") < size && !content.contains(menus.getInt(path + ".slot")), path);
                String material = menus.getString(path + ".material");
                if (material != null && !material.equals("OWN")) assertNotNull(Material.getMaterial(material), path);
            }
        }
        assertNotEquals(menus.getInt("premium.buy.slot"), menus.getInt("premium.confirm.slot"), "a double click must not buy");
        ConfigurationSection shop = load("shop.yml").getConfigurationSection("shop-items");
        for (String key : shop.getKeys(false)) {
            assertFalse(Set.of(menus.getInt("shop.balance.slot"), menus.getInt("shop.back.slot")).contains(shop.getInt(key + ".slot")), key);
        }
    }
}
