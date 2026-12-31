package io.github.n7onx.asterpass.gui;

import io.github.n7onx.asterpass.AsterPass;
import io.github.n7onx.asterpass.managers.GuiManager;
import io.github.n7onx.asterpass.managers.PremiumShop;
import org.bukkit.Sound;
import org.bukkit.entity.Player;

/** Shows what Premium gives and sells it. The purchase needs a second click on a confirm button. */
public final class PremiumMenu extends Menu {

    public PremiumMenu(AsterPass plugin, Player player, boolean confirm) {
        super(plugin, player, "premium", BaseHolder.MenuContext.menu(BaseHolder.MenuType.PREMIUM));
        GuiManager menus = plugin.getGuiManager();
        PremiumShop shop = plugin.getPremiumShop();
        Object[] values = {"%price%", shop.formattedPrice(), "%balance%", shop.formattedBalance(player), "%link%", shop.storeLink(),
                "%length%", plugin.getPremiumAccess().length(), "%premium_time%", plugin.getPremiumAccess().timeLeft(data),
                "%season_time%", plugin.getMissionManager().getTimeUntilSeasonEnd()};

        if (data.hasPremium()) {
            button("owned", null, values);
        } else if (confirm) {
            double price = shop.price();
            button("info", null, values);
            button("confirm", () -> {
                boolean bought = shop.buy(player, price);
                player.playSound(player.getLocation(), bought ? Sound.UI_TOAST_CHALLENGE_COMPLETE : Sound.ENTITY_VILLAGER_NO, 1.0f, 1.0f);
                menus.openPremiumMenu(player, false);
            }, values);
            button("cancel", () -> click(() -> menus.openPremiumMenu(player, false)), values);
        } else {
            button("info", null, values);
            if (shop.isOpen()) button("buy", () -> click(() -> menus.openPremiumMenu(player, true)), values);
            if (!shop.storeLink().isEmpty()) {
                button("store", () -> {
                    player.closeInventory();
                    player.sendMessage(plugin.getMessageManager().getPrefix()
                            + plugin.getMessageManager().getMessage("messages.premium.store", "%link%", shop.storeLink()));
                }, values);
            }
        }
        backButton();
    }
}
