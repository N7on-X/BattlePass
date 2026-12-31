package io.github.n7onx.asterpass.managers;

import io.github.n7onx.asterpass.AsterPass;
import io.github.n7onx.asterpass.models.PlayerData;
import io.github.n7onx.asterpass.models.Reward;
import io.github.n7onx.asterpass.utils.ItemSerializer;
import org.bukkit.Bukkit;
import org.bukkit.Sound;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.HashMap;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;

final class RewardClaimHandler {

    private final AsterPass plugin;
    private final ConfigManager configManager;

    RewardClaimHandler(AsterPass plugin, ConfigManager configManager) {
        this.plugin = plugin;
        this.configManager = configManager;
    }

    /** Claims every reached tier, stopping when the inventory is full. */
    void claimAll(Player player, PlayerData data, Map<Integer, List<Reward>> free, Map<Integer, List<Reward>> premium) {
        MessageManager messages = plugin.getMessageManager();
        Map<String, Set<Integer>> saved = loadClaimed(player);
        if (saved == null) return;
        int claimed = 0;
        int blocked = 0;
        boolean full = false;
        for (int level = 1; level <= data.level && !full; level++) {
            for (boolean isPremium : new boolean[] {false, true}) {
                List<Reward> rewards = (isPremium ? premium : free).get(level);
                if (rewards == null || rewards.isEmpty() || isPremium && !data.hasPremium()
                        || (isPremium ? data.claimedPremiumRewards : data.claimedFreeRewards).contains(level)) continue;
                if (player.getInventory().firstEmpty() < 0) { full = true; break; }
                if (claim(player, data, rewards, level, isPremium, saved, true)) claimed++;
                else blocked++;
            }
        }
        if (claimed > 0) {
            player.sendMessage(messages.getPrefix() + messages.getMessage("messages.rewards.all-claimed", "%amount%", String.valueOf(claimed)));
            player.playSound(player.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 1.0f, 1.0f);
        }
        if (full) player.sendMessage(messages.getPrefix() + messages.getMessage("messages.rewards.inventory-full"));
        if (blocked > 0) player.sendMessage(messages.getPrefix() + messages.getMessage("messages.rewards.not-set-up"));
        if (claimed == 0 && !full && blocked == 0) {
            player.sendMessage(messages.getPrefix() + messages.getMessage("messages.rewards.nothing-to-claim"));
        }
    }

    void claimRewards(Player player, PlayerData data, List<Reward> rewards, int level, boolean isPremium) {
        claim(player, data, rewards, level, isPremium, null, false);
    }

    private Map<String, Set<Integer>> loadClaimed(Player player) {
        try {
            return plugin.getDatabaseManager().getClaimedRewards(player.getUniqueId()).join();
        } catch (Exception e) {
            player.sendMessage(plugin.getMessageManager().getPrefix() + "§cError while claiming reward. Please try again.");
            e.printStackTrace();
            return null;
        }
    }

    /** Hands out one tier. Nothing is marked as claimed when it returns false. */
    private boolean claim(Player player, PlayerData data, List<Reward> rewards, int level, boolean isPremium,
                          Map<String, Set<Integer>> dbClaimedData, boolean quiet) {

        MessageManager messages = plugin.getMessageManager();
        if (data == null) {
            player.sendMessage(messages.getPrefix() + messages.getMessage("messages.data-loading"));
            return false;
        }
        if (level < 1 || data.level < level || (isPremium && !data.hasPremium()) || rewards == null || rewards.isEmpty()) {
            player.sendMessage(messages.getPrefix() + messages.getMessage("messages.rewards.cannot-claim"));
            return false;
        }
        Set<Integer> claimed = isPremium ? data.claimedPremiumRewards : data.claimedFreeRewards;
        if (claimed.contains(level)) {
            player.sendMessage(messages.getPrefix() + messages.getMessage("messages.rewards.already-claimed-error"));
            return false;
        }

        if (dbClaimedData == null) dbClaimedData = loadClaimed(player);
        if (dbClaimedData == null) return false;

        Set<Integer> dbClaimedSet = isPremium ? dbClaimedData.get("premium") : dbClaimedData.get("free");

        if (dbClaimedSet != null && dbClaimedSet.contains(level)) {
            if (claimed.add(level)) plugin.getPlayerDataManager().markForSave(player.getUniqueId());
            player.sendMessage(messages.getPrefix() + messages.getMessage("messages.rewards.already-claimed-error"));
            player.playSound(player.getLocation(), Sound.ENTITY_VILLAGER_NO, 1.0f, 1.0f);
            return false;
        }

        FileConfiguration config = isPremium ? configManager.getBattlePassPremiumConfig() : configManager.getBattlePassFreeConfig();
        String levelPath = "level-" + level;
        List<Reward> plannedRewards;
        List<ItemStack> preparedItems = new ArrayList<>();
        List<RewardCommands.Action> actions = new ArrayList<>();
        try {
            plannedRewards = List.copyOf(rewards);
            for (Reward reward : plannedRewards) {
                preparedItems.add(reward.command == null ? prepareItem(reward, config, levelPath) : null);
            }
        } catch (RuntimeException failure) {
            plugin.getLogger().warning("Could not prepare " + (isPremium ? "premium" : "free") + " level " + level + ": " + failure.getMessage());
            player.sendMessage(messages.getPrefix() + "§cError while claiming reward. Please try again.");
            return false;
        }
        // Checked before the claim: a reward that cannot be delivered stays claimable instead of being lost.
        for (Reward reward : plannedRewards) {
            RewardCommands.Action action = reward.command == null ? null
                    : plugin.getRewardManager().getCommands().resolve(reward.command, player.getName());
            if (action != null && action.problem() != null) {
                plugin.getLogger().warning(player.getName() + " could not claim the " + (isPremium ? "premium" : "free")
                        + " reward of tier " + level + ": " + action.problem());
                if (!quiet) {
                    player.sendMessage(messages.getPrefix() + messages.getMessage("messages.rewards.not-set-up"));
                    player.playSound(player.getLocation(), Sound.ENTITY_VILLAGER_NO, 1.0f, 1.0f);
                }
                return false;
            }
            actions.add(action);
        }
        claimed.add(level);
        // Claims must be dirty before reward commands or feedback can save/disconnect the player.
        plugin.getPlayerDataManager().markForSave(player.getUniqueId());

        MessageManager messageManager = plugin.getMessageManager();
        StringBuilder message = new StringBuilder(messageManager.getPrefix() + messageManager.getMessage(
                isPremium ? "messages.rewards.premium-claimed" : "messages.rewards.free-claimed"));
        for (int rewardIndex = 0; rewardIndex < plannedRewards.size(); rewardIndex++) {
            Reward reward = plannedRewards.get(rewardIndex);
            if (reward.command != null) {
                RewardCommands.Action action = actions.get(rewardIndex);
                try {
                    if (action.command() != null) {
                        Bukkit.dispatchCommand(Bukkit.getConsoleSender(), action.command());
                    } else if (!plugin.getMoney().deposit(player, action.money())) {
                        plugin.getLogger().severe("The economy plugin refused to pay " + action.money() + " to " + player.getName()
                                + " for tier " + level + ". Pay it by hand.");
                    }
                } catch (Exception e) {
                    plugin.getLogger().warning("Failed to execute reward command '" + reward.command + "': " + e.getMessage());
                }
                message.append("\n").append(messageManager.getMessage("messages.rewards.command-reward",
                        "%reward%", reward.displayName));
            } else {
                ItemStack item = preparedItems.get(rewardIndex);

                int amount = item.getAmount();
                HashMap<Integer, ItemStack> leftover = player.getInventory().addItem(item);
                String itemName = reward.displayName;

                if (!leftover.isEmpty()) {
                    for (ItemStack drop : leftover.values()) {
                        player.getWorld().dropItemNaturally(player.getLocation(), drop);
                    }
                    message.append("\n").append(messageManager.getMessage("messages.rewards.item-reward-dropped",
                            "%amount%", String.valueOf(amount),
                            "%item%", itemName));
                } else {
                    message.append("\n").append(messageManager.getMessage("messages.rewards.item-reward",
                            "%amount%", String.valueOf(amount),
                            "%item%", itemName));
                }
            }
        }

        if (!quiet) {
            player.sendMessage(message.toString());
            player.playSound(player.getLocation(), Sound.ENTITY_EXPERIENCE_ORB_PICKUP, 1.0f, 1.0f);
        }
        return true;
    }

    private ItemStack prepareItem(Reward reward, FileConfiguration config, String levelPath) {
        ItemStack snapshot = reward.getItemStack();
        if (snapshot != null) {
            if (!ItemSerializer.isUsableItem(snapshot)) throw new IllegalStateException("Reward snapshot is not a usable item");
            return snapshot;
        }
        ItemStack item = null;
        if (reward.configurationPath != null) {
            item = ItemSerializer.loadItemFromConfig(config.getConfigurationSection(reward.configurationPath));
        } else if (config.contains(levelPath)) {
            ConfigurationSection levelSection = config.getConfigurationSection(levelPath);
            if (levelSection != null) {
                if (levelSection.contains("serialized-item")) {
                    item = ItemSerializer.loadItemFromConfig(levelSection);
                } else if (levelSection.contains("items")) {
                    ConfigurationSection itemsSection = levelSection.getConfigurationSection("items");
                    if (itemsSection != null) {
                        for (String key : itemsSection.getKeys(false)) {
                            ConfigurationSection itemSection = itemsSection.getConfigurationSection(key);
                            if (itemSection != null && !itemSection.contains("command")) {
                                ItemStack loadedItem = ItemSerializer.loadItemFromConfig(itemSection);
                                if (loadedItem != null && loadedItem.getType() == reward.material) {
                                    item = loadedItem;
                                    break;
                                }
                            }
                        }
                    }
                }
            }
        }

        if (item == null) {
            item = new ItemStack(reward.material, reward.amount);
        }
        if (!ItemSerializer.isUsableItem(item)) throw new IllegalStateException("Reward is not a usable item");
        return item;
    }
}
