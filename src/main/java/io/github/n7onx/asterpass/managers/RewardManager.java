package io.github.n7onx.asterpass.managers;

import io.github.n7onx.asterpass.AsterPass;
import io.github.n7onx.asterpass.models.EditableReward;
import io.github.n7onx.asterpass.models.PlayerData;
import io.github.n7onx.asterpass.models.Reward;
import io.github.n7onx.asterpass.utils.RewardConfiguration;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Player;

import java.util.*;

public class RewardManager {

    private final AsterPass plugin;
    private final ConfigManager configManager;
    private final RewardClaimHandler claimHandler;

    private final Map<Integer, List<Reward>> freeRewardsByLevel = new HashMap<>();
    private final Map<Integer, List<Reward>> premiumRewardsByLevel = new HashMap<>();

    private RewardCommands commands;
    private int maxLevel = 54;

    public RewardManager(AsterPass plugin, ConfigManager configManager) {
        this.plugin = plugin;
        this.configManager = configManager;
        this.claimHandler = new RewardClaimHandler(plugin, configManager);
    }

    public void loadRewards() {
        FileConfiguration freeConfig = configManager.getBattlePassFreeConfig();
        FileConfiguration premiumConfig = configManager.getBattlePassPremiumConfig();
        Map<Integer, List<Reward>> nextFree = RewardConfiguration.readRuntimeRewards(freeConfig, true, plugin.getLogger()::warning);
        Map<Integer, List<Reward>> nextPremium = RewardConfiguration.readRuntimeRewards(premiumConfig, false, plugin.getLogger()::warning);
        // Written by newer versions only; older configs keep the 54 tiers, or more if their rewards go further.
        int nextMaxLevel = configManager.getMaxLevel();
        if (nextMaxLevel < 1) {
            nextMaxLevel = 54;
            for (int level : nextFree.keySet()) nextMaxLevel = Math.max(nextMaxLevel, level);
            for (int level : nextPremium.keySet()) nextMaxLevel = Math.max(nextMaxLevel, level);
        }
        int lastLevel = nextMaxLevel;
        nextFree.keySet().removeIf(level -> level > lastLevel);
        nextPremium.keySet().removeIf(level -> level > lastLevel);
        commands = new RewardCommands(configManager.getConfig(), plugin.getMoney());

        freeRewardsByLevel.clear();
        premiumRewardsByLevel.clear();
        nextFree.forEach((level, rewards) -> { if (!rewards.isEmpty()) freeRewardsByLevel.put(level, rewards); });
        nextPremium.forEach((level, rewards) -> { if (!rewards.isEmpty()) premiumRewardsByLevel.put(level, rewards); });
        maxLevel = nextMaxLevel;
    }

    public void claimRewards(Player player, PlayerData data, List<Reward> rewards,
                             int level, boolean isPremium) {
        claimHandler.claimRewards(player, data, rewards, level, isPremium);
    }

    public void claimAll(Player player, PlayerData data) {
        claimHandler.claimAll(player, data, freeRewardsByLevel, premiumRewardsByLevel);
    }

    public RewardCommands getCommands() {
        return commands;
    }

    /** Tells the owner about rewards that cannot be handed out, before a player runs into them. */
    public void reportProblems() {
        Map<String, Integer> problems = new TreeMap<>();
        for (Map<Integer, List<Reward>> track : List.of(freeRewardsByLevel, premiumRewardsByLevel)) {
            for (List<Reward> rewards : track.values()) {
                for (Reward reward : rewards) {
                    if (reward.command == null) continue;
                    String problem = commands.resolve(reward.command, "player").problem();
                    if (problem != null) problems.merge(problem, 1, Integer::sum);
                }
            }
        }
        problems.forEach((problem, count) -> plugin.getLogger().warning(count + " tier reward(s) cannot be claimed yet: " + problem + "."));
    }

    public int countAvailableRewards(PlayerData data) {
        int count = 0;
        for (int level : freeRewardsByLevel.keySet()) {
            if (data.level >= level && !data.claimedFreeRewards.contains(level)) {
                count++;
            }
        }

        if (data.hasPremium()) {
            for (int level : premiumRewardsByLevel.keySet()) {
                if (data.level >= level && !data.claimedPremiumRewards.contains(level)) {
                    count++;
                }
            }
        }

        return count;
    }

    public Map<Integer, List<Reward>> getFreeRewardsByLevel() {
        return freeRewardsByLevel;
    }

    public Map<Integer, List<Reward>> getPremiumRewardsByLevel() {
        return premiumRewardsByLevel;
    }

    public int getMaxLevel() {
        return maxLevel;
    }

    public int getMaxPage() {
        return (int) Math.ceil((double) getMaxLevel() / plugin.getMenuConfig().tiersPerPage());
    }

    public List<EditableReward> getEditableRewards(int level, boolean isPremium) {
        FileConfiguration config = isPremium ? configManager.getBattlePassPremiumConfig() : configManager.getBattlePassFreeConfig();
        return RewardConfiguration.readEditableRewards(config, level);
    }
}
