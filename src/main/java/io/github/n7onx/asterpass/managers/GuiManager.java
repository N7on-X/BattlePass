package io.github.n7onx.asterpass.managers;

import io.github.n7onx.asterpass.AsterPass;
import io.github.n7onx.asterpass.gui.*;
import io.github.n7onx.asterpass.models.PlayerData;
import io.github.n7onx.asterpass.utils.Pagination;
import org.bukkit.entity.Player;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public class GuiManager {

    private final AsterPass plugin;
    private final PlayerDataManager playerDataManager;
    private final MissionManager missionManager;
    private final RewardManager rewardManager;
    private final MessageManager messageManager;
    private final ConfigManager configManager;

    private final Map<Integer, Integer> currentPages = new ConcurrentHashMap<>();

    public GuiManager(AsterPass plugin, PlayerDataManager playerDataManager, MissionManager missionManager,
                      RewardManager rewardManager, MessageManager messageManager, ConfigManager configManager) {
        this.plugin = plugin;
        this.playerDataManager = playerDataManager;
        this.missionManager = missionManager;
        this.rewardManager = rewardManager;
        this.messageManager = messageManager;
        this.configManager = configManager;
    }

    public void openHomeMenu(Player player) {
        if (isPlayerDataReady(player)) new HomeMenu(plugin, player).open();
    }

    /** The page of the reward track that shows the tier a player has reached. */
    public int currentPage(PlayerData data) {
        return Pagination.clampPage((data.level - 1) / tiersPerPage() + 1, rewardManager.getMaxLevel(), tiersPerPage());
    }

    /** As many as menus.yml has slots for. */
    private int tiersPerPage() {
        return plugin.getMenuConfig().tiersPerPage();
    }

    public void openBattlePassGUI(Player player, int page) {
        if (!isPlayerDataReady(player)) return;
        int shown = Pagination.clampPage(page, rewardManager.getMaxLevel(), tiersPerPage());
        new RewardsMenu(plugin, player, shown).open();
        currentPages.put(player.getEntityId(), shown);
    }

    public void openMissionsGUI(Player player) {
        if (isPlayerDataReady(player)) new QuestSelectorMenu(plugin, player).open();
    }

    /** Week 0 shows the daily quests. A week that is not open, such as after a new season, leads to the selector. */
    public void openMissionsGUI(Player player, int week) {
        if (week < 0 || week > missionManager.getUnlockedWeeks()) openMissionsGUI(player);
        else if (isPlayerDataReady(player)) new QuestsMenu(plugin, player, week).open();
    }

    public void openLeaderboardGUI(Player player) {
        if (isPlayerDataReady(player)) new LeaderboardMenu(plugin, player).open();
    }

    public void openPremiumMenu(Player player, boolean confirm) {
        if (isPlayerDataReady(player)) new PremiumMenu(plugin, player, confirm).open();
    }

    public void openShopGUI(Player player) {
        if (!isPlayerDataReady(player)) return;
        if (configManager.isShopEnabled()) new ShopMenu(plugin, player).open();
        else new HomeMenu(plugin, player).open();
    }

    private boolean isPlayerDataReady(Player player) {
        if (playerDataManager.getPlayerData(player.getUniqueId()) == null) {
            player.sendMessage(messageManager.getPrefix() +
                    messageManager.getMessage("messages.data-loading"));
            return false;
        }
        plugin.getPremiumAccess().refresh(player);
        return true;
    }

    public void clearCache() {
        currentPages.clear();
    }

    public void cleanExpiredCachePublic() {
        // This method is no longer needed with the new structure
        // but we keep it for compatibility
    }

    public Map<Integer, Integer> getCurrentPages() {
        return currentPages;
    }
}
