package io.github.n7onx.asterpass.gui;

import io.github.n7onx.asterpass.AsterPass;
import io.github.n7onx.asterpass.managers.GuiManager;
import io.github.n7onx.asterpass.managers.MissionManager;
import io.github.n7onx.asterpass.managers.WeeklyMissions;
import io.github.n7onx.asterpass.models.Mission;
import org.bukkit.Sound;
import org.bukkit.entity.Player;

import java.util.List;

/** Quests on tabs: tab 0 holds today's quests, the others one season week each. */
public final class QuestsMenu extends Menu {

    public QuestsMenu(AsterPass plugin, Player player, int requestedTab) {
        super(plugin, player, "quests", BaseHolder.MenuContext.page(BaseHolder.MenuType.MISSIONS, tab(plugin, requestedTab) + 1));
        MissionManager missions = plugin.getMissionManager();
        GuiManager menus = plugin.getGuiManager();
        int tab = tab(plugin, requestedTab);
        List<WeeklyMissions.Week> weeks = missions.getWeeks();
        List<Mission> daily = missions.getDailyMissions();
        List<? extends Mission> shown = tab == 0 ? daily : weeks.get(tab - 1).missions();

        buttonAt("daily-tab", tab == 0 ? "daily-tab-open" : "daily-tab", () -> click(() -> menus.openMissionsGUI(player, 0)),
                "%done%", missions.getCompletedMissionsCount(data, daily), "%total%", daily.size(),
                "%time%", missions.getTimeUntilReset());
        List<Integer> tabs = config.slots(path("week-tab-slots"));
        int unlocked = missions.getUnlockedWeeks();
        for (int i = 0; i < weeks.size() && i < tabs.size(); i++) {
            WeeklyMissions.Week week = weeks.get(i);
            int number = week.number();
            boolean open = number <= unlocked;
            String look = !open ? "week-tab-locked" : tab == number ? "week-tab-open" : "week-tab";
            Runnable action = open ? () -> click(() -> menus.openMissionsGUI(player, number))
                    : () -> player.playSound(player.getLocation(), Sound.ENTITY_VILLAGER_NO, 1.0f, 1.0f);
            put(tabs.get(i), config.icon(path(look), null, "%week%", number, "%name%", week.name(),
                    "%done%", missions.getCompletedMissionsCount(data, week.missions()), "%total%", week.missions().size(),
                    "%time%", missions.getTimeUntilWeek(number)), action);
        }

        List<Integer> slots = config.slots(path("quest-slots"));
        String ends = tab == 0 ? missions.getTimeUntilReset() : missions.getTimeUntilSeasonEnd();
        for (int i = 0; i < shown.size() && i < slots.size(); i++) quest(slots.get(i), shown.get(i), ends);

        button("info", null, playerValues());
        backButton();
        if (player.hasPermission("asterpass.admin") && tab == 0) {
            button("reset-daily", () -> {
                if (!player.hasPermission("asterpass.admin")) return;
                player.closeInventory();
                missions.forceResetMissions();
            });
        }
    }

    /** The week that was open may have been removed, or locked by a new season, since the menu was shown. */
    private static int tab(AsterPass plugin, int requested) {
        return requested < 1 || requested > plugin.getMissionManager().getUnlockedWeeks() ? 0 : requested;
    }

    private void quest(int slot, Mission quest, String ends) {
        int progress = Math.min(quest.required, quest.progress(data));
        put(slot, config.icon(path(quest.isCompleted(data) ? "quest-done" : "quest"), config.questIcon(quest.type),
                "%quest%", quest.name, "%progress%", String.format("%,d", progress), "%required%", String.format("%,d", quest.required),
                "%percent%", (long) progress * 100 / quest.required, "%bar%", config.progressBar(progress, quest.required),
                "%xp%", String.format("%,d", quest.xpReward), "%time%", ends), null);
    }
}
