package io.github.n7onx.asterpass.gui;

import io.github.n7onx.asterpass.AsterPass;
import io.github.n7onx.asterpass.managers.DatabaseManager;
import io.github.n7onx.asterpass.models.PlayerData;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.SkullMeta;

import java.util.List;

/** One asynchronous result bound to its database lifecycle and exact displayed inventory. */
final class LeaderboardResults {
    private final AsterPass plugin;
    private final DatabaseManager database;
    private final Player player;
    private final Inventory gui;

    LeaderboardResults(AsterPass plugin, Player player, Inventory gui) {
        this.plugin = plugin;
        this.database = plugin.getDatabaseManager();
        this.player = player;
        this.gui = gui;
    }

    void request() {
        if (!isActive()) return;
        try {
            database.getTop10Players().whenComplete((rows, failure) -> {
                if (!isActive()) return;
                if (failure != null) { fail(failure); return; }
                List<PlayerData> snapshot;
                try { snapshot = rows.stream().limit(10).map(PlayerData::copy).toList(); }
                catch (RuntimeException invalid) { fail(invalid); return; }
                onMain(() -> render(snapshot));
            });
        } catch (RuntimeException failure) { fail(failure); }
    }

    private boolean isActive() {
        return database != null && !plugin.isStopping() && plugin.isEnabled() && plugin.getDatabaseManager() == database;
    }

    private boolean isCurrent() {
        return isActive() && player.isOnline() && player.getOpenInventory().getTopInventory() == gui;
    }

    private void onMain(Runnable action) {
        if (!isActive()) return;
        try {
            Bukkit.getScheduler().runTask(plugin, () -> { if (isCurrent()) action.run(); });
        } catch (RuntimeException rejected) {
            if (isActive()) warn(rejected);
        }
    }

    private void fail(Throwable failure) {
        if (!isActive()) return;
        warn(failure);
        onMain(this::showFailure);
    }

    private void warn(Throwable failure) {
        plugin.getLogger().warning("Could not load leaderboard: " + failure.getClass().getSimpleName() + ": " + failure.getMessage());
    }

    private void showFailure() {
        if (!isCurrent()) return;
        try {
            String message = plugin.getMessageManager().getPrefix()
                    + plugin.getMessageManager().getMessage("messages.leaderboard-unavailable");
            if (isCurrent()) player.sendMessage(message);
        } catch (RuntimeException failure) { warn(failure); }
    }

    private void render(List<PlayerData> topPlayers) {
        try { renderRows(topPlayers); }
        catch (RuntimeException failure) {
            warn(failure);
            showFailure();
        }
    }

    private void renderRows(List<PlayerData> topPlayers) {
        MenuConfig config = plugin.getMenuConfig();
        List<Integer> slots = config.slots("leaderboard.player-slots");

        for (int i = 0; i < topPlayers.size() && i < slots.size(); i++) {
            if (!isCurrent()) return;
            PlayerData topPlayer = topPlayers.get(i);
            OfflinePlayer offlinePlayer = Bukkit.getOfflinePlayer(topPlayer.uuid);
            if (!isCurrent()) return;

            String rank = i < 3 ? config.text("leaderboard.ranks." + (i + 1)) : config.text("leaderboard.ranks.other", "%rank%", i + 1);
            boolean self = topPlayer.uuid.equals(player.getUniqueId());
            ItemStack icon = config.icon("leaderboard.player", null,
                    "%rank%", rank, "%player%", offlinePlayer.getName() == null ? "Unknown" : offlinePlayer.getName(),
                    "%tier%", topPlayer.level, "%total%", topPlayer.totalLevels, "%xp%", topPlayer.xp,
                    "%status%", config.text(self ? "leaderboard.status-you" : "leaderboard.status-other"));
            if (icon.getItemMeta() instanceof SkullMeta skull) {
                skull.setOwningPlayer(offlinePlayer);
                icon.setItemMeta(skull);
            }
            if (!isCurrent()) return;
            if (slots.get(i) >= 0 && slots.get(i) < gui.getSize()) gui.setItem(slots.get(i), icon);
        }
        if (isCurrent()) player.updateInventory();
    }
}
