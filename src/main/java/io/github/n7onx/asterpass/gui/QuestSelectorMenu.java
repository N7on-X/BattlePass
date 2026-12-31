package io.github.n7onx.asterpass.gui;

import io.github.n7onx.asterpass.AsterPass;
import io.github.n7onx.asterpass.managers.GuiManager;
import io.github.n7onx.asterpass.managers.MissionManager;
import io.github.n7onx.asterpass.managers.WeeklyMissions;
import org.bukkit.Sound;
import org.bukkit.entity.Player;

import java.util.List;

/** Leads to the daily quests and to the quests of each week. */
public final class QuestSelectorMenu extends Menu {

    public QuestSelectorMenu(AsterPass plugin, Player player) {
        super(plugin, player, "quest-selector", BaseHolder.MenuContext.page(BaseHolder.MenuType.MISSIONS, 1));
        MissionManager missions = plugin.getMissionManager();
        GuiManager menus = plugin.getGuiManager();

        button("daily", () -> click(() -> menus.openMissionsGUI(player, 0)),
                "%done%", missions.getCompletedMissionsCount(data), "%total%", missions.getDailyMissions().size(),
                "%time%", missions.getTimeUntilReset());

        List<Integer> slots = config.slots(path("week-slots"));
        int unlocked = missions.getUnlockedWeeks();
        List<WeeklyMissions.Week> weeks = missions.getWeeks();
        for (int i = 0; i < weeks.size() && i < slots.size(); i++) {
            WeeklyMissions.Week week = weeks.get(i);
            int number = week.number();
            boolean open = number <= unlocked;
            Runnable action = open ? () -> click(() -> menus.openMissionsGUI(player, number))
                    : () -> player.playSound(player.getLocation(), Sound.ENTITY_VILLAGER_NO, 1.0f, 1.0f);
            put(slots.get(i), config.icon(path(open ? "week" : "week-locked"), null, "%week%", number, "%name%", week.name(),
                    "%done%", missions.getCompletedMissionsCount(data, week.missions()), "%total%", week.missions().size(),
                    "%time%", missions.getTimeUntilWeek(number)), action);
        }
        backButton();
    }
}
