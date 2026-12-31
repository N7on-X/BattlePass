package io.github.n7onx.asterpass.managers;

import io.github.n7onx.asterpass.AsterPass;
import io.github.n7onx.asterpass.events.BattlePassXPGainEvent;
import io.github.n7onx.asterpass.models.Mission;
import io.github.n7onx.asterpass.models.PlayerData;
import io.github.n7onx.asterpass.utils.ExperienceProgression;
import org.bukkit.Bukkit;
import org.bukkit.Sound;
import org.bukkit.entity.Player;

import java.util.*;

public class MissionProgressTracker {

    private final AsterPass plugin;
    private final MissionActionbars actionbars;
    private boolean closed;

    public MissionProgressTracker(AsterPass plugin) {
        this.plugin = plugin;
        this.actionbars = new MissionActionbars(plugin);
    }

    public void trackProgress(Player player, String type, String target, int amount, List<Mission> missions) {
        trackProgress(player, type, Collections.singletonList(target), amount, missions);
    }

    public void trackProgress(Player player, String type, Collection<String> targets, int amount, List<Mission> missions) {
        if (closed || amount <= 0 || !player.isOnline()) return;

        PlayerData data = plugin.getPlayerDataManager().getPlayerData(player.getUniqueId());
        if (data == null || missions.isEmpty() || targets.isEmpty()) return;

        UUID playerUUID = player.getUniqueId();
        long revision = data.getProgressRevision();
        boolean stoppingAtEntry = plugin.isStopping();
        MessageManager messageManager = plugin.getMessageManager();

        for (Mission mission : missions) {
            if (!ownsProgress(player, data, revision, stoppingAtEntry)) return;
            if (!mission.type.equals(type) || !mission.isAvailableTo(data)) continue;

            boolean matches = false;
            for (String actionTarget : targets) {
                if (mission.isValidTarget(actionTarget)) {
                    matches = true;
                    break;
                }
            }
            if (!matches) continue;

            String missionKey = mission.progressKey();
            Map<String, Integer> progress = mission.progressMap(data);

            int currentProgress = mission.progress(data);

            if (currentProgress >= mission.required) {
                continue;
            }

            int newProgress = (int) Math.min((long) currentProgress + amount, mission.required);
            newProgress = Math.max(0, newProgress);
            progress.put(missionKey, newProgress);
            // Publish the dirty revision before the XP hook or presentation can save/reset this player.
            plugin.getPlayerDataManager().markForSave(playerUUID);

            if (newProgress >= mission.required && currentProgress < mission.required) {
                int eventMultiplier = plugin.getXpEventManager().getMultiplier();
                int xpToAdd = (int) Math.min(Integer.MAX_VALUE, (long) mission.xpReward * eventMultiplier);

                BattlePassXPGainEvent xpGainEvent = new BattlePassXPGainEvent(player, BattlePassXPGainEvent.XPSource.MISSION, xpToAdd);
                Bukkit.getPluginManager().callEvent(xpGainEvent);
                if (!ownsProgress(player, data, revision, stoppingAtEntry)
                        || progress.getOrDefault(missionKey, 0) != newProgress) return;
                xpToAdd = xpGainEvent.isCancelled() ? 0 : Math.max(0, xpGainEvent.getAmount());

                if (xpToAdd > 0) {
                    try {
                        checkLevelUp(player, data, xpToAdd);
                    } finally {
                        if (plugin.getPlayerDataManager().getPlayerData(playerUUID) == data) {
                            plugin.getPlayerDataManager().markForSave(playerUUID);
                        }
                    }
                }

                if (!ownsProgress(player, data, revision, stoppingAtEntry)) return;

                String xpText = String.valueOf(xpToAdd);
                if (eventMultiplier > 1) {
                    xpText = xpToAdd + " (" + eventMultiplier + "x)";
                }

                player.sendMessage(messageManager.getPrefix() + messageManager.getMessage("messages.mission.completed",
                        "%mission%", mission.name,
                        "%reward_xp%", xpText));
                if (!ownsProgress(player, data, revision, stoppingAtEntry)) return;
                player.playSound(player.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 1.0f, 1.0f);

                if (!ownsProgress(player, data, revision, stoppingAtEntry)) return;
                showCompletedActionbar(player, mission.name);
            } else {
                showProgressActionbar(player, mission.name, newProgress, mission.required);
            }
        }
    }

    private boolean ownsProgress(Player player, PlayerData data, long revision, boolean stoppingAtEntry) {
        // Already-stopping entry is the controlled final play-time flush, before tracker shutdown.
        return !closed && player.isOnline() && data.getProgressRevision() == revision
                && plugin.getPlayerDataManager().getPlayerData(player.getUniqueId()) == data
                && (stoppingAtEntry || !plugin.isStopping());
    }

    public void resetProgress(boolean newSeason) {
        if (closed) return;
        for (PlayerData data : plugin.getPlayerDataManager().getPlayerCache().values()) {
            data.invalidateProgress();
            data.missionProgress.clear();
            if (newSeason) data.weeklyProgress.clear();
        }
        actionbars.clearAll();
    }

    private void checkLevelUp(Player player, PlayerData data, int amount) {
        MessageManager messageManager = plugin.getMessageManager();
        ConfigManager configManager = plugin.getConfigManager();
        int xpPerLevel = configManager.getXpPerLevel();
        double xpMultiplier = configManager.getXpMultiplier();
        int maxXpPerLevel = configManager.getMaxXpPerLevel();
        int maxLevel = plugin.getRewardManager().getMaxLevel();

        ExperienceProgression.addWithLimitedFeedback(data, amount, xpPerLevel, xpMultiplier, maxXpPerLevel, maxLevel, () -> {
            player.sendMessage(messageManager.getPrefix() + messageManager.getMessage("messages.level-up",
                    "%level%", String.valueOf(data.level)));
            player.playSound(player.getLocation(), Sound.UI_TOAST_CHALLENGE_COMPLETE, 1.0f, 1.0f);

            int available = plugin.getRewardManager().countAvailableRewards(data);
            if (available > 0) {
                player.sendMessage(messageManager.getPrefix() + messageManager.getMessage("messages.new-rewards"));
            }
        });
    }

    private void showProgressActionbar(Player player, String missionName, int current, int required) {
        actionbars.progress(player, missionName, current, required);
    }

    private void showCompletedActionbar(Player player, String missionName) {
        actionbars.completed(player, missionName);
    }

    public void clearPlayerActionbars(UUID uuid) {
        if (closed) return;
        PlayerData data = plugin.getPlayerDataManager().getPlayerData(uuid);
        if (data != null) data.invalidateProgress();
        actionbars.clearPlayer(uuid);
    }

    public void shutdown() {
        closed = true;
        actionbars.clearAll();
    }

    public int getCompletedMissionsCount(PlayerData data, List<? extends Mission> missions) {
        return (int) missions.stream().filter(mission -> mission.isCompleted(data)).count();
    }
}
