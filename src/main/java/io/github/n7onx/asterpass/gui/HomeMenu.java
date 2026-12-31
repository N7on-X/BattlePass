package io.github.n7onx.asterpass.gui;

import io.github.n7onx.asterpass.AsterPass;
import io.github.n7onx.asterpass.managers.GuiManager;
import io.github.n7onx.asterpass.utils.DailyRewardCooldown;
import org.bukkit.entity.Player;

/** The first page of /apass. */
public final class HomeMenu extends Menu {

    public HomeMenu(AsterPass plugin, Player player) {
        super(plugin, player, "home", BaseHolder.MenuContext.menu(BaseHolder.MenuType.HOME));
        GuiManager menus = plugin.getGuiManager();
        Object[] values = playerValues();

        button("profile", null, values);
        button("rewards", () -> click(() -> menus.openBattlePassGUI(player, menus.currentPage(data))), values);
        button("quests", () -> click(() -> menus.openMissionsGUI(player)), values);
        if (plugin.getConfigManager().isShopEnabled()) button("shop", () -> click(() -> menus.openShopGUI(player)), values);
        button("leaderboard", () -> click(() -> menus.openLeaderboardGUI(player)), values);
        buttonAt("premium", data.hasPremium ? "premium.active" : "premium", () -> click(() -> menus.openPremiumMenu(player, false)), values);

        boolean available = DailyRewardCooldown.isAvailable(data.lastDailyReward, System.currentTimeMillis());
        buttonAt("daily-reward", available ? "daily-reward" : "daily-reward.cooldown", () -> {
            plugin.getDailyRewardClaims().claim(player);
            menus.openHomeMenu(player);
        }, "%amount%", plugin.getConfigManager().getDailyRewardXP(),
                "%time%", plugin.getMissionManager().getTimeUntilDailyReward(data.lastDailyReward));

        if (player.hasPermission("asterpass.admin")) {
            button("edit-rewards", () -> {
                if (player.hasPermission("asterpass.admin")) new RewardsEditorGui(plugin, player).open();
            });
            button("edit-quests", () -> {
                if (player.hasPermission("asterpass.admin")) plugin.getMissionEditorManager().openMissionEditor(player, 1);
            });
        }
    }
}
