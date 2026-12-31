package io.github.n7onx.asterpass.listeners;

import io.github.n7onx.asterpass.AsterPass;
import io.github.n7onx.asterpass.gui.BaseHolder;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.inventory.Inventory;

/** Runs the buttons of the player menus. The editors have their own listeners. */
public class GuiClickListener implements Listener {

    private final AsterPass plugin;

    public GuiClickListener(AsterPass plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onInventoryClick(InventoryClickEvent event) {
        Inventory menu = event.getView().getTopInventory();
        if (!isPlayerMenu(menu) || !(event.getWhoClicked() instanceof Player player)) return;
        event.setCancelled(true);

        int slot = event.getRawSlot();
        if (!((BaseHolder) menu.getHolder()).hasAction(slot)) return;
        // Menus must not be opened while the click is still being handled. A second click in the same tick
        // finds another menu, or none, and is dropped.
        plugin.getServer().getScheduler().runTask(plugin, () -> {
            if (plugin.isStopping() || !player.isOnline() || player.getOpenInventory().getTopInventory().getHolder() != menu.getHolder()) return;
            ((BaseHolder) menu.getHolder()).click(slot);
        });
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onInventoryDrag(InventoryDragEvent event) {
        Inventory menu = event.getView().getTopInventory();
        if (isPlayerMenu(menu) && event.getRawSlots().stream().anyMatch(slot -> slot < menu.getSize())) event.setCancelled(true);
    }

    private boolean isPlayerMenu(Inventory inventory) {
        BaseHolder.MenuContext context = BaseHolder.contextOf(inventory);
        return context != null && context.type().isPlayerMenu();
    }
}
