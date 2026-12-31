package io.github.n7onx.asterpass.gui;

import io.github.n7onx.asterpass.AsterPass;
import io.github.n7onx.asterpass.managers.GuiManager;
import io.github.n7onx.asterpass.models.Reward;
import io.github.n7onx.asterpass.utils.Pagination;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.List;
import java.util.Map;
import java.util.Set;

/** The reward track: Premium above, the tiers in the middle, Free below. */
public final class RewardsMenu extends Menu {

    private static final int TIERS_PER_PAGE = 9;

    private final int page;

    public RewardsMenu(AsterPass plugin, Player player, int page) {
        super(plugin, player, "rewards", BaseHolder.MenuContext.page(BaseHolder.MenuType.BATTLE_PASS, page),
                "%page%", page, "%pages%", plugin.getRewardManager().getMaxPage());
        this.page = page;
        GuiManager menus = plugin.getGuiManager();
        Object[] values = playerValues();

        List<Integer> premium = config.slots(path("premium-slots"));
        List<Integer> tiers = config.slots(path("tier-slots"));
        List<Integer> free = config.slots(path("free-slots"));
        for (int index = 0; index < TIERS_PER_PAGE; index++) {
            int tier = Pagination.levelAt(page, TIERS_PER_PAGE, index);
            if (tier == 0 || tier > plugin.getRewardManager().getMaxLevel()) break;
            if (index < premium.size()) reward(premium.get(index), tier, true);
            if (index < tiers.size()) tier(tiers.get(index), tier);
            if (index < free.size()) reward(free.get(index), tier, false);
        }

        button("progress", null, values);
        if (page > 1) button("previous", () -> click(() -> menus.openBattlePassGUI(player, page - 1)), "%page%", page - 1);
        if (page < plugin.getRewardManager().getMaxPage()) {
            button("next", () -> click(() -> menus.openBattlePassGUI(player, page + 1)), "%page%", page + 1);
        }
        button("claim-all", () -> {
            if (ready()) plugin.getRewardManager().claimAll(player, plugin.getPlayerDataManager().getPlayerData(player.getUniqueId()));
            menus.openBattlePassGUI(player, page);
        }, values);
        if (!data.hasPremium) button("get-premium", () -> click(() -> menus.openPremiumMenu(player, false)), values);
        backButton();
    }

    private boolean ready() {
        return plugin.getPlayerDataManager().getPlayerData(player.getUniqueId()) != null && !plugin.getMissionManager().isProgressPaused();
    }

    private void tier(int slot, int tier) {
        String state = tier <= data.level ? "tier-reached" : tier == data.level + 1 ? "tier-next" : "tier-locked";
        int needed = plugin.getConfigManager().getXpForLevel(data.level);
        ItemStack icon = config.icon(path(state), null, "%tier%", tier, "%xp%", data.xp, "%xp_needed%", needed,
                "%bar%", config.progressBar(data.xp, needed));
        icon.setAmount(Math.min(tier, icon.getMaxStackSize()));
        put(slot, icon, null);
    }

    private void reward(int slot, int tier, boolean premium) {
        Map<Integer, List<Reward>> track = premium ? plugin.getRewardManager().getPremiumRewardsByLevel()
                : plugin.getRewardManager().getFreeRewardsByLevel();
        List<Reward> rewards = track.get(tier);
        if (rewards == null || rewards.isEmpty()) return;

        Set<Integer> claimed = premium ? data.claimedPremiumRewards : data.claimedFreeRewards;
        String state = claimed.contains(tier) ? "claimed"
                : premium && !data.hasPremium ? "needs-premium"
                : data.level < tier ? "locked" : "available";
        Object[] values = {"%tier%", tier, "%track%", config.text(path(premium ? "premium-name" : "free-name")),
                "%rewards%", rewards.stream().map(reward -> reward.displayName).toList()};
        Runnable action = switch (state) {
            case "available" -> () -> {
                if (ready()) {
                    plugin.getRewardManager().claimRewards(player, plugin.getPlayerDataManager().getPlayerData(player.getUniqueId()),
                            rewards, tier, premium);
                }
                plugin.getGuiManager().openBattlePassGUI(player, page);
            };
            case "needs-premium" -> () -> click(() -> plugin.getGuiManager().openPremiumMenu(player, false));
            default -> null;
        };
        put(slot, config.icon(path(state), rewardIcon(rewards), values), action);
    }

    /** The first item of a tier shows best what it holds; money and commands use their shortcut's icon. */
    private ItemStack rewardIcon(List<Reward> rewards) {
        for (Reward reward : rewards) {
            ItemStack item = reward.getItemStack();
            if (item != null) return item;
        }
        return new ItemStack(plugin.getRewardManager().getCommands().icon(rewards.get(0).command));
    }
}
