package io.github.n7onx.asterpass.gui;

import io.github.n7onx.asterpass.AsterPass;
import io.github.n7onx.asterpass.models.PlayerData;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.SkullMeta;

import java.util.List;

/** One open player menu, laid out by its section in menus.yml. */
abstract class Menu {

    protected final AsterPass plugin;
    protected final Player player;
    protected final PlayerData data;
    protected final MenuConfig config;
    protected final Inventory inventory;
    private final BaseHolder holder;
    private final String id;

    Menu(AsterPass plugin, Player player, String id, BaseHolder.MenuContext context, Object... titleValues) {
        this.plugin = plugin;
        this.player = player;
        this.id = id;
        this.data = plugin.getPlayerDataManager().getPlayerData(player.getUniqueId());
        this.config = plugin.getMenuConfig();
        this.inventory = BaseGui.createInventory(config.size(id), config.text(id + ".title", titleValues), context);
        this.holder = (BaseHolder) inventory.getHolder();
        fill("frame", config.slots(id + ".frame"));
    }

    protected final String path(String key) {
        return id + "." + key;
    }

    private void fill(String key, List<Integer> slots) {
        if (slots.isEmpty()) return;
        ItemStack pane = config.icon(key, null);
        for (int slot : slots) put(slot, pane, null);
    }

    protected final void put(int slot, ItemStack item, Runnable action) {
        if (slot < 0 || slot >= inventory.getSize()) return;
        inventory.setItem(slot, item);
        holder.setAction(slot, action);
    }

    /** Places the button in its configured slot. */
    protected final void button(String key, Runnable action, Object... values) {
        buttonAt(key, key, action, values);
    }

    /** Places the button in its slot with the look of one of its states, such as a finished cooldown. */
    protected final void buttonAt(String key, String look, Runnable action, Object... values) {
        ItemStack icon = config.icon(path(look), null, values);
        if (icon.getType() == Material.PLAYER_HEAD && icon.getItemMeta() instanceof SkullMeta skull) {
            skull.setOwningPlayer(player);
            icon.setItemMeta(skull);
        }
        put(config.slot(path(key)), icon, action);
    }

    protected final void backButton() {
        button("back", () -> plugin.getGuiManager().openHomeMenu(player));
    }

    protected final void click(Runnable action) {
        player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 0.5f, 1.2f);
        action.run();
    }

    /** Values every menu may use in its texts. */
    protected final Object[] playerValues() {
        int needed = plugin.getConfigManager().getXpForLevel(data.level);
        int maxLevel = plugin.getRewardManager().getMaxLevel();
        boolean finished = data.level >= maxLevel;
        return new Object[] {
                "%player%", player.getName(),
                "%tier%", data.level,
                "%max_tier%", maxLevel,
                "%xp%", finished ? needed : data.xp,
                "%xp_needed%", needed,
                "%bar%", finished ? config.progressBar(1, 1) : config.progressBar(data.xp, needed),
                "%premium%", config.text(data.hasPremium() ? "premium-yes" : "premium-no"),
                "%premium_time%", plugin.getPremiumAccess().timeLeft(data),
                "%coins%", data.battleCoins,
                "%rewards%", plugin.getRewardManager().countAvailableRewards(data),
                "%season_time%", plugin.getMissionManager().getTimeUntilSeasonEnd(),
                "%daily_time%", plugin.getMissionManager().getTimeUntilReset()
        };
    }

    public void open() {
        for (String key : config.keys(path("extra-buttons"))) {
            String command = config.text(path("extra-buttons." + key + ".command")).strip();
            button("extra-buttons." + key, command.isEmpty() ? null : () -> {
                player.closeInventory();
                player.performCommand(command.startsWith("/") ? command.substring(1) : command);
            }, playerValues());
        }
        player.openInventory(inventory);
    }
}
