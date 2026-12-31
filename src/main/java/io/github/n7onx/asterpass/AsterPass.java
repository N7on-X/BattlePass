package io.github.n7onx.asterpass;

import io.github.n7onx.asterpass.gui.MenuConfig;
import io.github.n7onx.asterpass.commands.BattlePassTabCompleter;
import io.github.n7onx.asterpass.utils.ConfigurationFiles;
import io.github.n7onx.asterpass.listeners.MissionProgressListener;
import io.github.n7onx.asterpass.placeholders.BattlePassExpansion;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;
import io.github.n7onx.asterpass.managers.*;
import io.github.n7onx.asterpass.commands.BattlePassCommand;
import io.github.n7onx.asterpass.listeners.EventManager;
import io.github.n7onx.asterpass.tasks.BattlePassTask;
import io.github.n7onx.asterpass.tasks.CoinsDistributionTask;
import org.bukkit.scheduler.BukkitRunnable;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.time.LocalDateTime;

public class AsterPass extends JavaPlugin {

    private DatabaseManager databaseManager;
    private ConfigManager configManager;
    private PlayerDataManager playerDataManager;
    private MissionManager missionManager;
    private RewardManager rewardManager;
    private GuiManager guiManager;
    private MessageManager messageManager;
    private EventManager eventManager;
    private ShopManager shopManager;
    private CoinsDistributionTask coinsDistributionTask;
    private CustomItemManager customItemManager;
    private SoundManager soundManager;
    private RewardEditorManager rewardEditorManager;
    private BattlePassExpansion placeholderExpansion;
    private MissionEditorManager missionEditorManager;
    private SeasonRotationManager seasonRotationManager;
    private XPEventManager xpEventManager;

    private volatile boolean stopping;
    private volatile long lifecycleGeneration;
    private BattlePassTask periodicTask;
    private Updater updater;
    private final Money money = new Money();
    private MenuConfig menuConfig;
    private PremiumShop premiumShop;
    private final PremiumAccess premiumAccess = new PremiumAccess(this);
    private DailyRewardClaims dailyRewardClaims;

    @Override
    public void onEnable() {
        stopping = false;
        long generation = ++lifecycleGeneration;
        try {
            boolean firstStart = !new File(getDataFolder(), "config.yml").exists();
            saveDefaultConfig();
            saveResourceIfNotExists("missions.yml");
            saveResourceIfNotExists("messages.yml");
            saveResourceIfNotExists("BattlePassFREE.yml");
            saveResourceIfNotExists("BattlePassPREMIUM.yml");
            saveResourceIfNotExists("shop.yml");
            saveResourceIfNotExists("menus.yml");
            createWeeklyQuests(firstStart);

            SeasonRotationManager.recoverFilesBeforeStartup(this);
            ConfigurationFiles.validateManagedFiles(getDataFolder());

            updater = new Updater(this, getFile());
            configManager = new ConfigManager(this);
            messageManager = new MessageManager(this);
            menuConfig = new MenuConfig(this);

            seasonRotationManager = new SeasonRotationManager(this);

            configManager.reload();

            xpEventManager = new XPEventManager(this);

            databaseManager = new DatabaseManager(this);
            playerDataManager = new PlayerDataManager(this, databaseManager);
            rewardManager = new RewardManager(this, configManager);
            missionManager = new MissionManager(this, configManager, databaseManager, playerDataManager);
            shopManager = new ShopManager(this);
            premiumShop = new PremiumShop(this, money);
            dailyRewardClaims = new DailyRewardClaims(this);
            customItemManager = new CustomItemManager(this);
            soundManager = new SoundManager(this, customItemManager);
            guiManager = new GuiManager(this, playerDataManager, missionManager, rewardManager, messageManager, configManager);
            rewardEditorManager = new RewardEditorManager(this);
            missionEditorManager = new MissionEditorManager(this);

            databaseManager.initialize().thenRun(() -> {
                if (!isLifecycleActive(generation)) return;
                getServer().getScheduler().runTask(this, () -> {
                    if (!isLifecycleActive(generation)) return;
                    try {
                        rewardManager.loadRewards();
                        missionManager.initialize();
                        waitForMissions(generation);
                    } catch (RuntimeException failure) { failStartup(generation, failure); }
                });
            }).exceptionally(ex -> {
                failStartup(generation, ex);
                return null;
            });
        } catch (RuntimeException failure) {
            stopping = true;
            lifecycleGeneration++;
            getLogger().severe("AsterPass could not start: " + failure.getMessage());
            getServer().getPluginManager().disablePlugin(this);
        }
    }

    private void waitForMissions(long generation) {
        new BukkitRunnable() {
            private int attempts;
            private static final int MAX_ATTEMPTS = 60;

            @Override
            public void run() {
                if (!isLifecycleActive(generation)) { cancel(); return; }
                try {
                    attempts++;
                    if (missionManager.isInitialized()) {
                        completeStartup();
                        cancel();
                    } else if (attempts >= MAX_ATTEMPTS) {
                        getLogger().severe("Failed to initialize MissionManager after 30 seconds!");
                        cancel();
                        getServer().getPluginManager().disablePlugin(AsterPass.this);
                    }
                } catch (RuntimeException failure) {
                    cancel();
                    failStartup(generation, failure);
                }
            }
        }.runTaskTimer(this, 0L, 10L);
    }

    private void completeStartup() {
        playerDataManager.loadOnlinePlayers();
        eventManager = new EventManager(this);
        getCommand("asterpass").setExecutor(new BattlePassCommand(this));
        getCommand("asterpass").setTabCompleter(new BattlePassTabCompleter());
        periodicTask = new BattlePassTask(this);
        periodicTask.runTaskTimer(this, 6000L, 1200L);
        getServer().getScheduler().runTaskTimer(this, premiumAccess::refreshAll, 20L, 20L);
        restoreCoinsDistributionTask();
        registerPlaceholders();
        updater.start();
        rewardManager.reportProblems();
        getLogger().info("✓ Battle Pass enabled successfully!");
    }

    private boolean isLifecycleActive(long generation) {
        return !stopping && lifecycleGeneration == generation && isEnabled();
    }

    private void failStartup(long generation, Throwable failure) {
        if (!isLifecycleActive(generation)) return;
        getLogger().severe("AsterPass could not start: " + failure.getMessage());
        getServer().getScheduler().runTask(this, () -> {
            if (isLifecycleActive(generation)) getServer().getPluginManager().disablePlugin(this);
        });
    }

    public boolean isStopping() { return stopping; }

    /**
     * Weekly quests are balanced for the packaged config. Next to a config from an older version, where a tier
     * may cost far less XP, they start switched off so that they cannot hand out dozens of tiers at once.
     */
    private void createWeeklyQuests(boolean firstStart) {
        File file = new File(getDataFolder(), "weekly.yml");
        if (file.exists()) return;
        saveResource("weekly.yml", false);
        if (firstStart) return;
        try {
            String text = Files.readString(file.toPath());
            Files.writeString(file.toPath(), text.replaceFirst("(?m)^enabled: true", "enabled: false"));
        } catch (IOException failure) {
            throw new IllegalStateException("Could not write weekly.yml: " + failure.getMessage(), failure);
        }
        getLogger().info("weekly.yml was added with the weekly quests switched off. Match their XP to your config.yml, "
                + "set 'enabled: true' and run /apass reload.");
    }

    private void saveResourceIfNotExists(String filename) {
        File file = new File(getDataFolder(), filename);
        if (!file.exists()) {
            saveResource(filename, false);
        }
    }

    @Override
    public void onDisable() {
        stopping = true;
        lifecycleGeneration++;
        if (updater != null) updater.stop();
        if (periodicTask != null) periodicTask.shutdown();
        if (seasonRotationManager != null) seasonRotationManager.shutdown();
        if (eventManager != null) {
            eventManager.stopCustomItemEffects();
            eventManager.stopJoinFeedback();
            eventManager.flushPlayTime();
        }
        if (xpEventManager != null) {
            xpEventManager.shutdown();
        }
        if (placeholderExpansion != null) {
            placeholderExpansion.shutdown();
            placeholderExpansion.unregister();
        }
        if (soundManager != null) {
            soundManager.shutdown();
        }
        if (coinsDistributionTask != null) {
            coinsDistributionTask.cancel();
        }
        if (playerDataManager != null) {
            playerDataManager.saveAllPlayersSync();
        }
        if (missionManager != null) {
            missionManager.shutdown();
        }
        if (databaseManager != null) {
            databaseManager.shutdown();
        }
    }

    private void restoreCoinsDistributionTask() {
        long generation = lifecycleGeneration;
        databaseManager.loadCoinsDistributionTime()
                .thenAccept(deadline -> {
                    if (isLifecycleActive(generation)) startCoinsDistributionTask(deadline);
                })
                .exceptionally(ex -> {
                    if (!isLifecycleActive(generation)) return null;
                    getLogger().severe("Could not load coins distribution time: " + ex.getMessage());
                    getServer().getScheduler().runTask(AsterPass.this, () -> {
                        if (isLifecycleActive(generation)) getServer().getPluginManager().disablePlugin(AsterPass.this);
                    });
                    return null;
                });
    }

    private void registerPlaceholders() {
        if (Bukkit.getPluginManager().getPlugin("PlaceholderAPI") != null) {
            placeholderExpansion = new BattlePassExpansion(this);
            placeholderExpansion.register();
            getLogger().info("PlaceholderAPI support enabled!");
        }
    }

    public void reload() {
        seasonRotationManager.recoverPendingFiles();
        ConfigurationFiles.validateManagedFiles(getDataFolder());
        reloadConfig();
        seasonRotationManager.reload();
        configManager.reload();
        messageManager.reload();
        menuConfig.reload();
        rewardManager.loadRewards();
        rewardManager.reportProblems();
        shopManager.reload();
        updater.start();
        // Page history is navigation state; the owned menus below are rebuilt from fresh configuration.
        missionManager.recalculateResetTimeOnReload();
        if (!stopping && missionManager.isInitialized()) seasonRotationManager.createDefaultSeasonFolders();

        for (Player player : Bukkit.getOnlinePlayers()) {
            var view = player.getOpenInventory();
            var context = io.github.n7onx.asterpass.gui.BaseHolder.contextOf(view.getTopInventory());
            if (context == null) continue;
            switch (context.type()) {
                case HOME, BATTLE_PASS, LEADERBOARD, MISSIONS, SHOP, PREMIUM -> {
                    player.closeInventory();
                    var closedTo = player.getOpenInventory().getTopInventory();
                    Bukkit.getScheduler().runTaskLater(this, () -> {
                        if (stopping || !player.isOnline() || player.getOpenInventory().getTopInventory() != closedTo) return;
                        switch (context.type()) {
                            case HOME -> guiManager.openHomeMenu(player);
                            case PREMIUM -> guiManager.openPremiumMenu(player, false);
                            case BATTLE_PASS -> guiManager.openBattlePassGUI(player, context.page());
                            case LEADERBOARD -> guiManager.openLeaderboardGUI(player);
                            case MISSIONS -> guiManager.openMissionsGUI(player, context.page() - 2);
                            case SHOP -> guiManager.openShopGUI(player);
                            default -> { }
                        }
                    }, 1L);
                }
                default -> { }
            }
        }
    }

    public Money getMoney() {
        return money;
    }

    public MenuConfig getMenuConfig() {
        return menuConfig;
    }

    public PremiumAccess getPremiumAccess() {
        return premiumAccess;
    }

    public PremiumShop getPremiumShop() {
        return premiumShop;
    }

    public DailyRewardClaims getDailyRewardClaims() {
        return dailyRewardClaims;
    }

    public Updater getUpdater() {
        return updater;
    }

    public DatabaseManager getDatabaseManager() {
        return databaseManager;
    }

    public ConfigManager getConfigManager() {
        return configManager;
    }

    public PlayerDataManager getPlayerDataManager() {
        return playerDataManager;
    }

    public MissionManager getMissionManager() {
        return missionManager;
    }

    public RewardManager getRewardManager() {
        return rewardManager;
    }

    public GuiManager getGuiManager() {
        return guiManager;
    }

    public MessageManager getMessageManager() {
        return messageManager;
    }

    public EventManager getEventManager() {
        return eventManager;
    }

    public MissionEditorManager getMissionEditorManager() {
        return missionEditorManager;
    }

    public ShopManager getShopManager() {
        return shopManager;
    }

    public CoinsDistributionTask getCoinsDistributionTask() {
        return coinsDistributionTask;
    }

    public void setCoinsDistributionTask(CoinsDistributionTask task) {
        this.coinsDistributionTask = task;
    }

    public void startCoinsDistributionTask(LocalDateTime savedTime) {
        if (stopping) return;
        if (!Bukkit.isPrimaryThread()) {
            long generation = lifecycleGeneration;
            Bukkit.getScheduler().runTask(this, () -> {
                if (lifecycleGeneration == generation) startCoinsDistributionTask(savedTime);
            });
            return;
        }

        LocalDateTime nextTime = savedTime;
        if (coinsDistributionTask != null) {
            if (nextTime == null) nextTime = coinsDistributionTask.getNextDistribution();
            coinsDistributionTask.cancel();
        }

        CoinsDistributionTask task = new CoinsDistributionTask(this);
        if (nextTime != null) {
            task.setNextDistribution(nextTime);
        } else {
            task.resetDistributionTime();
        }

        coinsDistributionTask = task;
        task.runTaskTimer(this, 200L, 1200L);
    }

    public CustomItemManager getCustomItemManager() {
        return customItemManager;
    }

    public SoundManager getSoundManager() {
        return soundManager;
    }

    public MissionProgressListener getMissionProgressListener() {
        if (eventManager != null) {
            return eventManager.getMissionProgressListener();
        }
        return null;
    }

    public RewardEditorManager getRewardEditorManager() {
        return rewardEditorManager;
    }

    public SeasonRotationManager getSeasonRotationManager() {
        return seasonRotationManager;
    }

    public XPEventManager getXpEventManager() {
        return xpEventManager;
    }
}
