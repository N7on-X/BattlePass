package io.github.n7onx.asterpass.managers;

import io.github.n7onx.asterpass.AsterPass;
import io.github.n7onx.asterpass.models.PlayerData;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

/** Hands out Premium, ends it when its time is over, and follows the permission that includes it. */
public class PremiumAccess {

    public static final String PERMISSION = "asterpass.premium";

    private final AsterPass plugin;

    public PremiumAccess(AsterPass plugin) {
        this.plugin = plugin;
    }

    /** How long Premium lasts from the moment a player gets it, or 0 for the rest of the season. */
    public int days() {
        return Math.max(0, plugin.getConfig().getInt("premium.duration-days", 30));
    }

    /** Premium that is still running is extended. The caller saves the player. */
    public void grant(PlayerData data) {
        data.grantPremium(days(), System.currentTimeMillis());
    }

    /** Runs every second. */
    public void refreshAll() {
        for (Player player : Bukkit.getOnlinePlayers()) refresh(player);
    }

    public void refresh(Player player) {
        PlayerData data = plugin.getPlayerDataManager().getPlayerData(player.getUniqueId());
        if (data == null) return;
        data.premiumByPermission = player.hasPermission(PERMISSION);
        if (!data.isPremiumExpired(System.currentTimeMillis()) || plugin.getMissionManager().isProgressPaused()) return;
        data.removePremium();
        plugin.getPlayerDataManager().markForSave(player.getUniqueId());
        if (data.premiumByPermission) return;
        player.sendMessage(plugin.getMessageManager().getPrefix() + plugin.getMessageManager().getMessage("messages.premium.expired"));
    }

    /** What the menus call the length of a new pass. */
    public String length() {
        int days = days();
        return days == 0 ? plugin.getMessageManager().getMessage("time.until-season-end")
                : plugin.getMessageManager().getMessage("time.premium-days", "%days%", days);
    }

    public String timeLeft(PlayerData data) {
        if (!data.hasPremium()) return plugin.getMessageManager().getMessage("time.no-premium");
        if (data.premiumByPermission) return plugin.getMessageManager().getMessage("time.premium-by-permission");
        return data.premiumUntil == 0 ? plugin.getMissionManager().getTimeUntilSeasonEnd()
                : plugin.getMissionManager().formatTimeLeft(data.premiumUntil - System.currentTimeMillis());
    }
}
