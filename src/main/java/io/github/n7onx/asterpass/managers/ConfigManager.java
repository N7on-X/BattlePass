package io.github.n7onx.asterpass.managers;

import io.github.n7onx.asterpass.AsterPass;
import io.github.n7onx.asterpass.utils.ConfigurationFiles;
import io.github.n7onx.asterpass.utils.ExperienceProgression;
import org.bukkit.configuration.file.FileConfiguration;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

public class ConfigManager {

    private final AsterPass plugin;
    private FileConfiguration config;
    private FileConfiguration missionsConfig;
    private FileConfiguration messagesConfig;
    private FileConfiguration battlePassFreeConfig;
    private FileConfiguration battlePassPremiumConfig;

    private record XpSettings(int baseXp, double multiplier, int maxXpPerLevel) {}

    private volatile XpSettings xpSettings = new XpSettings(200, 1.0, 0);
    private int dailyMissionsCount = 7;
    private String seasonResetType = "DURATION";
    private int seasonDuration = 30;
    private int dailyRewardXP = 200;
    private List<Integer> coinsDistribution = new ArrayList<>();
    private boolean shopEnabled = true;
    private boolean resetCoinsOnSeasonEnd = true;
    private int coinsDistributionHours = 24;
    private int missionResetHours = 24;
    private boolean customItemSoundsEnabled = true;

    private int maxLevel;
    private int killCooldownMinutes = 10;
    private WeeklyMissions weeklyMissions = WeeklyMissions.NONE;
    private List<String> missionDisabledWorlds = new ArrayList<>();
    private int actionbarProgressDuration = 10;
    private int actionbarCompletedDuration = 15;

    private String databaseType;
    private String dbHost;
    private int dbPort;
    private String dbName;
    private String dbUser;
    private String dbPass;
    private String dbPrefix;
    private int dbPoolSize;

    public ConfigManager(AsterPass plugin) {
        this.plugin = plugin;
        reload();
    }

    public void reload() {
        FileConfiguration nextMissions = ConfigurationFiles.read(new File(plugin.getDataFolder(), "missions.yml"));
        FileConfiguration nextMessages = ConfigurationFiles.read(new File(plugin.getDataFolder(), "messages.yml"));
        File freeFile = new File(plugin.getDataFolder(), "BattlePassFREE.yml");
        File premiumFile = new File(plugin.getDataFolder(), "BattlePassPREMIUM.yml");
        if (!freeFile.exists()) plugin.saveResource("BattlePassFREE.yml", false);
        if (!premiumFile.exists()) plugin.saveResource("BattlePassPREMIUM.yml", false);
        FileConfiguration nextFree = ConfigurationFiles.read(freeFile);
        FileConfiguration nextPremium = ConfigurationFiles.read(premiumFile);

        FileConfiguration nextWeekly = ConfigurationFiles.read(new File(plugin.getDataFolder(), "weekly.yml"));

        config = plugin.getConfig();
        int nextXpPerLevel = Math.max(1, config.getInt("experience.xp-per-level", 200));
        double nextXpMultiplier = config.getDouble("experience.xp-multiplier", 1.0);
        if (!Double.isFinite(nextXpMultiplier) || nextXpMultiplier < 1.0) {
            if (plugin.getLogger() != null) {
                plugin.getLogger().warning("Invalid experience.xp-multiplier (" + nextXpMultiplier + "); using 1.0.");
            }
            nextXpMultiplier = 1.0;
        }
        int nextMaxXpPerLevel = config.getInt("experience.max-xp-per-level", 0);
        if (nextMaxXpPerLevel < 0) {
            if (plugin.getLogger() != null) {
                plugin.getLogger().warning("Invalid experience.max-xp-per-level (" + nextMaxXpPerLevel + "); using 0 (no cap).");
            }
            nextMaxXpPerLevel = 0;
        } else if (nextMaxXpPerLevel > 0 && nextMaxXpPerLevel < nextXpPerLevel) {
            if (plugin.getLogger() != null) {
                plugin.getLogger().warning("experience.max-xp-per-level (" + nextMaxXpPerLevel
                        + ") is lower than experience.xp-per-level (" + nextXpPerLevel + "); using " + nextXpPerLevel + ".");
            }
            nextMaxXpPerLevel = nextXpPerLevel;
        }
        xpSettings = new XpSettings(nextXpPerLevel, nextXpMultiplier, nextMaxXpPerLevel);
        seasonResetType = config.getString("season.reset-type", "DURATION");
        seasonDuration = Math.max(1, config.getInt("season.duration", 30));
        dailyRewardXP = Math.max(0, config.getInt("daily-reward.xp", 200));
        shopEnabled = config.getBoolean("shop.enabled", true);
        resetCoinsOnSeasonEnd = config.getBoolean("season.reset-coins-on-season-end", true);
        coinsDistributionHours = Math.max(1, config.getInt("battle-coins.distribution-hours", 24));
        missionResetHours = Math.max(1, config.getInt("missions.reset-hours", 24));
        customItemSoundsEnabled = config.getBoolean("custom-items.sounds-enabled", true);

        databaseType = config.getString("database.type", "SQLITE");
        dbHost = config.getString("database.host", "localhost");
        dbPort = config.getInt("database.port", 3306);
        dbName = config.getString("database.database", "battlepass");
        dbUser = config.getString("database.username", "root");
        dbPass = config.getString("database.password", "");
        dbPrefix = config.getString("database.prefix", "bp_");
        dbPoolSize = Math.max(1, config.getInt("database.pool-size", 10));

        missionDisabledWorlds = config.getStringList("missions.disabled-worlds");
        actionbarProgressDuration = Math.max(1, config.getInt("missions.actionbar.progress-duration", 10));
        actionbarCompletedDuration = Math.max(1, config.getInt("missions.actionbar.completed-duration", 15));

        coinsDistribution.clear();
        for (int i = 1; i <= 10; i++) {
            coinsDistribution.add(Math.max(0, config.getInt("battle-coins.distribution." + i, 11 - i)));
        }

        // The packaged value must not reach a config written by an older version, which counts tiers differently.
        maxLevel = config.isSet("experience.max-level") ? Math.max(1, config.getInt("experience.max-level")) : 0;
        killCooldownMinutes = Math.max(0, config.getInt("missions.same-player-kill-cooldown", 10));
        weeklyMissions = WeeklyMissions.read(nextWeekly, message -> plugin.getLogger().warning(message));

        missionsConfig = nextMissions;
        int configuredMissionsCount = missionsConfig.getInt("daily-missions-count", 7);
        if (configuredMissionsCount > 7) {
            plugin.getLogger().warning("daily-missions-count is set to " + configuredMissionsCount +
                    " but the missions GUI only shows 7 missions. Using 7.");
            configuredMissionsCount = 7;
        }
        dailyMissionsCount = Math.max(0, configuredMissionsCount);

        messagesConfig = nextMessages;
        battlePassFreeConfig = nextFree;
        battlePassPremiumConfig = nextPremium;
    }

    public boolean isMissionWorldDisabled(String worldName) {
        if (missionDisabledWorlds == null || worldName == null) return false;
        for (String world : missionDisabledWorlds) {
            if (world != null && world.equalsIgnoreCase(worldName)) {
                return true;
            }
        }
        return false;
    }

    public int getActionbarProgressDuration() {
        return actionbarProgressDuration;
    }

    public int getActionbarCompletedDuration() {
        return actionbarCompletedDuration;
    }

    public FileConfiguration getConfig() {
        return config;
    }

    public FileConfiguration getMissionsConfig() {
        return missionsConfig;
    }

    public FileConfiguration getMessagesConfig() {
        return messagesConfig;
    }

    public FileConfiguration getBattlePassFreeConfig() {
        return battlePassFreeConfig;
    }

    public FileConfiguration getBattlePassPremiumConfig() {
        return battlePassPremiumConfig;
    }

    public int getXpPerLevel() {
        return xpSettings.baseXp();
    }

    public double getXpMultiplier() {
        return xpSettings.multiplier();
    }

    public int getMaxXpPerLevel() {
        return xpSettings.maxXpPerLevel();
    }

    public int getXpForLevel(int level) {
        XpSettings settings = xpSettings;
        return ExperienceProgression.xpForLevel(level, settings.baseXp(), settings.multiplier(), settings.maxXpPerLevel());
    }

    public int getDailyMissionsCount() {
        return dailyMissionsCount;
    }

    /** The last tier, or 0 when an older config does not name one. */
    public int getMaxLevel() {
        return maxLevel;
    }

    public int getKillCooldownMinutes() {
        return killCooldownMinutes;
    }

    public WeeklyMissions getWeeklyMissions() {
        return weeklyMissions;
    }

    public String getSeasonResetType() {
        return seasonResetType;
    }

    public int getSeasonDuration() {
        return seasonDuration;
    }

    public int getDailyRewardXP() {
        return dailyRewardXP;
    }

    public List<Integer> getCoinsDistribution() {
        return coinsDistribution;
    }

    public boolean isShopEnabled() {
        return shopEnabled;
    }

    public boolean isResetCoinsOnSeasonEnd() {
        return resetCoinsOnSeasonEnd;
    }

    public int getCoinsDistributionHours() {
        return coinsDistributionHours;
    }

    public int getMissionResetHours() {
        return missionResetHours;
    }

    public boolean isCustomItemSoundsEnabled() {
        return customItemSoundsEnabled;
    }

    public String getDatabaseType() {
        return databaseType;
    }

    public String getDbHost() {
        return dbHost;
    }

    public int getDbPort() {
        return dbPort;
    }

    public String getDbName() {
        return dbName;
    }

    public String getDbUser() {
        return dbUser;
    }

    public String getDbPass() {
        return dbPass;
    }

    public String getDbPrefix() {
        return dbPrefix;
    }

    public int getDbPoolSize() {
        return dbPoolSize;
    }
}
