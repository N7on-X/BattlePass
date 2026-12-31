package io.github.n7onx.asterpass.managers;

import io.github.n7onx.asterpass.AsterPass;
import io.github.n7onx.asterpass.models.PlayerData;
import org.bukkit.entity.Player;

/** Sells the Premium pass for in-game money. */
public class PremiumShop {

    private final AsterPass plugin;
    private final Money money;

    public PremiumShop(AsterPass plugin, Money money) {
        this.plugin = plugin;
        this.money = money;
    }

    public double price() {
        return Math.max(0, plugin.getConfig().getDouble("premium.buy-with-money.price", 50000));
    }

    public String formattedPrice() {
        return money.format(price());
    }

    public String formattedBalance(Player player) {
        return money.format(money.balance(player));
    }

    public boolean isOpen() {
        return plugin.getConfig().getBoolean("premium.buy-with-money.enabled", true) && money.isAvailable();
    }

    /** Where Premium is sold for real money, or an empty text. */
    public String storeLink() {
        return plugin.getConfig().getString("premium.store-link", "").strip();
    }

    /** The price is the one the player confirmed; a reload in between must not charge a different amount. */
    public boolean buy(Player player, double confirmedPrice) {
        PlayerData data = plugin.getPlayerDataManager().getPlayerData(player.getUniqueId());
        if (data == null || plugin.getMissionManager().isProgressPaused()) return refuse(player, "messages.data-loading");
        if (data.hasPremium()) return refuse(player, "messages.items.already-have-premium");
        if (!isOpen() || price() != confirmedPrice) return refuse(player, "messages.premium.not-for-sale");
        if (!money.withdraw(player, confirmedPrice)) {
            return refuse(player, "messages.premium.not-enough-money", "%price%", formattedPrice(), "%balance%", formattedBalance(player));
        }
        plugin.getPremiumAccess().grant(data);
        plugin.getPlayerDataManager().markForSave(player.getUniqueId());
        plugin.getPlayerDataManager().savePlayer(player.getUniqueId());
        plugin.getLogger().info(player.getName() + " bought the Premium pass for " + formattedPrice() + ".");
        player.sendMessage(plugin.getMessageManager().getPrefix() + plugin.getMessageManager().getMessage("messages.premium.given-target"));
        return true;
    }

    private boolean refuse(Player player, String message, Object... replacements) {
        player.sendMessage(plugin.getMessageManager().getPrefix() + plugin.getMessageManager().getMessage(message, replacements));
        return false;
    }
}
