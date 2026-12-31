package io.github.n7onx.asterpass.managers;

import net.milkbowl.vault.economy.Economy;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.plugin.RegisteredServiceProvider;

/** The server's money, through Vault. Every call works without Vault or an economy plugin. */
public class Money {

    /** Looked up on each use: economy plugins may register after AsterPass has started. */
    public boolean isAvailable() {
        return Bukkit.getPluginManager().getPlugin("Vault") != null && Provider.find() != null;
    }

    public double balance(OfflinePlayer player) {
        return isAvailable() ? Provider.find().getBalance(player) : 0;
    }

    public boolean withdraw(OfflinePlayer player, double amount) {
        if (!isAvailable() || !(amount >= 0)) return false;
        Economy economy = Provider.find();
        return amount == 0 || economy.has(player, amount) && economy.withdrawPlayer(player, amount).transactionSuccess();
    }

    public boolean deposit(OfflinePlayer player, double amount) {
        if (!isAvailable() || !(amount > 0)) return false;
        return Provider.find().depositPlayer(player, amount).transactionSuccess();
    }

    public String format(double amount) {
        return isAvailable() ? Provider.find().format(amount) : String.format("%,.0f", amount);
    }

    /** Kept apart so that Vault's classes are only loaded when Vault is installed. */
    private static final class Provider {
        static Economy find() {
            RegisteredServiceProvider<Economy> registration = Bukkit.getServicesManager().getRegistration(Economy.class);
            return registration == null ? null : registration.getProvider();
        }
    }
}
