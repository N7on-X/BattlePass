package io.github.n7onx.asterpass.managers;

import io.github.n7onx.asterpass.AsterPass;
import io.github.n7onx.asterpass.events.BattlePassXPGainEvent;
import io.github.n7onx.asterpass.models.PlayerData;
import io.github.n7onx.asterpass.utils.DailyRewardCooldown;
import io.github.n7onx.asterpass.utils.ExperienceProgression;
import org.bukkit.Bukkit;
import org.bukkit.Sound;
import org.bukkit.entity.Player;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/** Pays the daily XP bonus. */
public class DailyRewardClaims {

    private final AsterPass plugin;
    private final Set<UUID> dailyRewardClaims = new HashSet<>();

    public DailyRewardClaims(AsterPass plugin) {
        this.plugin = plugin;
    }

    public void claim(Player player) {
        UUID uuid = player.getUniqueId();
        if (plugin.isStopping() || !player.isOnline() || !dailyRewardClaims.add(uuid)) return;
        try {
            PlayerData data = plugin.getPlayerDataManager().getPlayerData(uuid);
            if (data == null) {
                player.sendMessage(plugin.getMessageManager().getPrefix() +
                        plugin.getMessageManager().getMessage("messages.data-loading"));
                return;
            }
            long now = System.currentTimeMillis();

            if (DailyRewardCooldown.isAvailable(data.lastDailyReward, now)) {
                int xpReward = plugin.getConfigManager().getDailyRewardXP();
                long revision = data.getProgressRevision();

                BattlePassXPGainEvent xpGainEvent = new BattlePassXPGainEvent(player, BattlePassXPGainEvent.XPSource.DAILY_REWARD, xpReward);
                Bukkit.getPluginManager().callEvent(xpGainEvent);
                if (plugin.isStopping() || !player.isOnline() || plugin.getPlayerDataManager().getPlayerData(uuid) != data
                        || data.getProgressRevision() != revision
                        || !DailyRewardCooldown.isAvailable(data.lastDailyReward, now)) return;
                xpReward = xpGainEvent.isCancelled() ? 0 : Math.max(0, xpGainEvent.getAmount());

                try {
                    data.lastDailyReward = now;

                    var configManager = plugin.getConfigManager();
                    int xpPerLevel = configManager.getXpPerLevel();
                    double xpMultiplier = configManager.getXpMultiplier();
                    int maxXpPerLevel = configManager.getMaxXpPerLevel();
                    int maxLevel = plugin.getRewardManager().getMaxLevel();

                    ExperienceProgression.addWithLimitedFeedback(data, xpReward, xpPerLevel, xpMultiplier, maxXpPerLevel, maxLevel, () -> {
                        player.sendMessage(plugin.getMessageManager().getPrefix() +
                                plugin.getMessageManager().getMessage("messages.level-up",
                                        "%level%", String.valueOf(data.level)));
                        player.playSound(player.getLocation(), Sound.UI_TOAST_CHALLENGE_COMPLETE, 1.0f, 1.0f);

                        int available = plugin.getRewardManager().countAvailableRewards(data);
                        if (available > 0) {
                            player.sendMessage(plugin.getMessageManager().getPrefix() +
                                    plugin.getMessageManager().getMessage("messages.new-rewards"));
                        }
                    });
                } finally {
                    plugin.getPlayerDataManager().markForSave(uuid);
                }

                player.sendMessage(plugin.getMessageManager().getPrefix() +
                        plugin.getMessageManager().getMessage("messages.daily-reward.claimed",
                                "%amount%", String.valueOf(xpReward)));
                player.playSound(player.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 1.0f, 1.0f);
            } else {
                player.sendMessage(plugin.getMessageManager().getPrefix() +
                        plugin.getMessageManager().getMessage("messages.daily-reward.already-claimed"));
                player.playSound(player.getLocation(), Sound.ENTITY_VILLAGER_NO, 1.0f, 1.0f);
            }
        } finally {
            dailyRewardClaims.remove(uuid);
        }
    }
}
