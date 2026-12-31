package io.github.n7onx.asterpass.managers;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.command.CommandMap;
import org.bukkit.configuration.ConfigurationSection;

import java.util.Locale;
import java.util.function.Predicate;

/**
 * Turns a reward command into what the console runs. Rewards can use shortcuts such as "@key vote 2", so the
 * command of the crate or tag plugin is written once, under reward-shortcuts in config.yml.
 */
public final class RewardCommands {

    /** What a reward does: pay money, run a command, or nothing because of the problem. */
    public record Action(String command, double money, String problem) {
        static Action failed(String problem) { return new Action(null, 0, problem); }
    }

    private static final String VAULT = "VAULT";

    private final ConfigurationSection shortcuts;
    private final Predicate<String> commandExists;
    private final Money money;

    RewardCommands(ConfigurationSection config, Money money) {
        this(config, money, RewardCommands::existsOnServer);
    }

    RewardCommands(ConfigurationSection config, Money money, Predicate<String> commandExists) {
        this.shortcuts = config == null ? null : config.getConfigurationSection("reward-shortcuts");
        this.money = money;
        this.commandExists = commandExists;
    }

    public Action resolve(String reward, String player) {
        String command = reward.strip();
        if (command.startsWith("@")) {
            String[] parts = command.substring(1).split("\\s+");
            String configured = shortcut(parts[0], "command");
            if (configured == null || configured.isBlank()) {
                return Action.failed("@" + parts[0] + " has no command. Set reward-shortcuts." + parts[0] + ".command in config.yml");
            }
            if (configured.equalsIgnoreCase(VAULT)) return pay(command, parts);
            command = configured;
            for (int i = 1; i < parts.length; i++) command = command.replace("<" + i + ">", parts[i]);
            if (command.matches(".*<\\d+>.*")) return Action.failed("'" + reward + "' is missing a value for '" + configured + "'");
        }
        if (command.startsWith("/")) command = command.substring(1);
        String label = command.split("\\s+", 2)[0];
        if (!commandExists.test(label)) return Action.failed("this server has no command '" + label + "'");
        return new Action(command.replace("<player>", player), 0, null);
    }

    private Action pay(String reward, String[] parts) {
        double amount;
        try {
            amount = parts.length == 2 ? Double.parseDouble(parts[1]) : 0;
        } catch (NumberFormatException invalid) {
            amount = 0;
        }
        if (!(amount > 0) || Double.isInfinite(amount)) return Action.failed("'" + reward + "' needs an amount above 0");
        if (!money.isAvailable()) return Action.failed("money rewards need Vault and an economy plugin");
        return new Action(null, amount, null);
    }

    /** The icon a menu shows for this command. */
    public Material icon(String reward) {
        String name = reward.startsWith("@") ? shortcut(reward.substring(1).split("\\s+")[0], "icon") : null;
        Material icon = name == null ? null : Material.matchMaterial(name);
        return icon == null || !icon.isItem() || icon.isAir() ? Material.CHEST : icon;
    }

    private String shortcut(String name, String field) {
        return shortcuts == null ? null : shortcuts.getString(name.toLowerCase(Locale.ROOT) + "." + field);
    }

    /** Assumes yes where the server does not expose its commands; a wrong refusal would block the reward. */
    private static boolean existsOnServer(String label) {
        try {
            Object map = Bukkit.getServer().getClass().getMethod("getCommandMap").invoke(Bukkit.getServer());
            return ((CommandMap) map).getCommand(label.toLowerCase(Locale.ROOT)) != null;
        } catch (ReflectiveOperationException | RuntimeException unavailable) {
            return true;
        }
    }
}
