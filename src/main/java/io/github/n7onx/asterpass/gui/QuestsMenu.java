package io.github.n7onx.asterpass.gui;

import io.github.n7onx.asterpass.AsterPass;
import io.github.n7onx.asterpass.managers.MissionManager;
import io.github.n7onx.asterpass.models.Mission;
import io.github.n7onx.asterpass.models.WeeklyMission;
import org.bukkit.entity.Player;

import java.util.List;

/** Today's quests, or those of one season week with the Premium quests in a row of their own. */
public final class QuestsMenu extends Menu {

    public QuestsMenu(AsterPass plugin, Player player, int week) {
        super(plugin, player, week == 0 ? "daily-quests" : "week-quests",
                BaseHolder.MenuContext.page(BaseHolder.MenuType.MISSIONS, week + 2),
                "%week%", week, "%name%", week == 0 ? "" : plugin.getMissionManager().getWeeks().get(week - 1).name());
        MissionManager missions = plugin.getMissionManager();
        if (week == 0) {
            quests("quest-slots", missions.getDailyMissions(), missions.getTimeUntilReset());
            if (player.hasPermission("asterpass.admin")) {
                button("reset-daily", () -> {
                    if (!player.hasPermission("asterpass.admin")) return;
                    player.closeInventory();
                    missions.forceResetMissions();
                });
            }
        } else {
            List<WeeklyMission> quests = missions.getWeeks().get(week - 1).missions();
            List<WeeklyMission> premium = quests.stream().filter(quest -> quest.premium).toList();
            quests("quest-slots", quests.stream().filter(quest -> !quest.premium).toList(), missions.getTimeUntilSeasonEnd());
            quests("premium-quest-slots", premium, missions.getTimeUntilSeasonEnd());
            if (!premium.isEmpty()) {
                button("premium-info", data.hasPremium() ? null
                        : () -> click(() -> plugin.getGuiManager().openPremiumMenu(player, false)), playerValues());
            }
        }
        button("info", null, playerValues());
        button("back", () -> click(() -> plugin.getGuiManager().openMissionsGUI(player)));
    }

    private void quests(String slotsKey, List<? extends Mission> quests, String ends) {
        List<Integer> slots = config.slots(path(slotsKey));
        for (int i = 0; i < quests.size() && i < slots.size(); i++) quest(slots.get(i), quests.get(i), ends);
    }

    private void quest(int slot, Mission quest, String ends) {
        int progress = Math.min(quest.required, quest.progress(data));
        boolean premium = quest instanceof WeeklyMission weekly && weekly.premium;
        String look = quest.isCompleted(data) ? "quest.done" : quest.isAvailableTo(data) ? "quest" : "quest.needs-premium";
        put(slot, config.icon(look, config.questIcon(quest.type),
                "%quest%", quest.name, "%progress%", String.format("%,d", progress), "%required%", String.format("%,d", quest.required),
                "%percent%", (long) progress * 100 / quest.required, "%bar%", config.progressBar(progress, quest.required),
                "%xp%", String.format("%,d", quest.xpReward), "%time%", ends, "%track%", config.text(premium ? "premium-name" : "free-name")),
                quest.isAvailableTo(data) ? null : () -> click(() -> plugin.getGuiManager().openPremiumMenu(player, false)));
    }
}
