package io.github.n7onx.asterpass.gui;

import io.github.n7onx.asterpass.AsterPass;
import io.github.n7onx.asterpass.tasks.CoinsDistributionTask;
import org.bukkit.entity.Player;

/** The ten best players. Their heads appear once the database has answered. */
public final class LeaderboardMenu extends Menu {

    public LeaderboardMenu(AsterPass plugin, Player player) {
        super(plugin, player, "leaderboard", BaseHolder.MenuContext.menu(BaseHolder.MenuType.LEADERBOARD));
        CoinsDistributionTask coins = plugin.getCoinsDistributionTask();
        button("info", null, "%season_time%", plugin.getMissionManager().getTimeUntilSeasonEnd(),
                "%coins_time%", coins == null ? "Unknown" : coins.getTimeUntilNextDistribution());
        backButton();
    }

    @Override
    public void open() {
        super.open();
        new LeaderboardResults(plugin, player, inventory).request();
    }
}
