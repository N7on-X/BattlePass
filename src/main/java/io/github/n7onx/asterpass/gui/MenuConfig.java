package io.github.n7onx.asterpass.gui;

import com.google.common.collect.ImmutableMultimap;
import io.github.n7onx.asterpass.AsterPass;
import io.github.n7onx.asterpass.utils.ConfigurationFiles;
import io.github.n7onx.asterpass.utils.GradientColorParser;
import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.IntStream;

/** Reads menus.yml: the slots, icons and texts of the player menus. Missing entries use the packaged ones. */
public final class MenuConfig {

    /** Material of an entry that shows the reward or quest itself instead of a fixed icon. */
    static final String OWN_ICON = "OWN";

    private final AsterPass plugin;
    private final Set<String> warned = new HashSet<>();
    private volatile YamlConfiguration config;

    public MenuConfig(AsterPass plugin) {
        this.plugin = plugin;
        reload();
    }

    public void reload() {
        YamlConfiguration next = ConfigurationFiles.read(new File(plugin.getDataFolder(), "menus.yml"));
        try (InputStream packaged = plugin.getResource("menus.yml")) {
            if (packaged != null) {
                YamlConfiguration defaults = new YamlConfiguration();
                defaults.load(new InputStreamReader(packaged, StandardCharsets.UTF_8));
                next.setDefaults(defaults);
            }
        } catch (IOException | InvalidConfigurationException failure) {
            throw new IllegalStateException("Could not load the default menus: " + failure.getMessage(), failure);
        }
        warned.clear();
        config = next;
    }

    int size(String menu) {
        return Math.max(1, Math.min(6, config.getInt(menu + ".rows", 6))) * 9;
    }

    String text(String path, Object... values) {
        return line(config.getString(path, ""), values);
    }

    /** -1 hides the entry. */
    public int slot(String path) {
        return config.getInt(path + ".slot", -1);
    }

    List<Integer> slots(String path) {
        if ("ALL".equalsIgnoreCase(config.getString(path))) {
            return IntStream.range(0, size(path.substring(0, path.lastIndexOf('.')))).boxed().toList();
        }
        return config.getIntegerList(path);
    }

    public int tiersPerPage() {
        return Math.max(1, slots("rewards.tier-slots").size());
    }

    Set<String> keys(String path) {
        // Only what the owner's file contains: a deleted example must not come back from the packaged file.
        ConfigurationSection section = config.isSet(path) ? config.getConfigurationSection(path) : null;
        return section == null ? Set.of() : section.getKeys(false);
    }

    /** The configured icon, or a copy of {@code own} when the material is OWN. */
    ItemStack icon(String path, ItemStack own, Object... values) {
        String name = config.getString(path + ".material", "STONE").strip();
        ItemStack item = name.equalsIgnoreCase(OWN_ICON) && own != null ? own.clone() : new ItemStack(material(path, name));
        ItemMeta meta = item.getItemMeta();
        if (meta == null) return item;
        meta.setDisplayName(text(path + ".name", values));
        meta.setLore(lines(config.getStringList(path + ".lore"), values));
        int model = config.getInt(path + ".custom-model-data", 0);
        if (model > 0) meta.setCustomModelData(model);
        if (config.contains(path + ".glow")) meta.setEnchantmentGlintOverride(config.getBoolean(path + ".glow"));
        // Without its own modifiers a sword still lists its damage below the text.
        meta.setAttributeModifiers(ImmutableMultimap.of());
        meta.addItemFlags(ItemFlag.HIDE_ATTRIBUTES, ItemFlag.HIDE_ENCHANTS, ItemFlag.HIDE_UNBREAKABLE, ItemFlag.HIDE_ADDITIONAL_TOOLTIP,
                ItemFlag.HIDE_ARMOR_TRIM, ItemFlag.HIDE_DYE);
        item.setItemMeta(meta);
        return item;
    }

    Material material(String path, String name) {
        Material material = Material.matchMaterial(name);
        if (material != null && material.isItem() && !material.isAir()) return material;
        if (warned.add(path)) plugin.getLogger().warning("menus.yml: '" + name + "' at " + path + " is not an item. Using STONE.");
        return Material.STONE;
    }

    /** The icon for a quest type, such as an iron pickaxe for mining. */
    ItemStack questIcon(String type) {
        String path = "quest.icons." + type;
        return new ItemStack(material(path, config.getString(path, "PAPER")));
    }

    String progressBar(int current, int goal) {
        int length = Math.max(1, Math.min(50, config.getInt("progress-bar.length", 20)));
        int done = goal <= 0 ? length : (int) Math.max(0, Math.min(length, (long) current * length / goal));
        String symbol = config.getString("progress-bar.symbol", "|");
        return config.getString("progress-bar.done", "&a") + symbol.repeat(done)
                + config.getString("progress-bar.left", "&8") + symbol.repeat(length - done);
    }

    /** A line that names a list value is repeated for each of its entries. */
    private static List<String> lines(List<String> template, Object... values) {
        List<String> result = new ArrayList<>();
        for (String line : template) {
            boolean expanded = false;
            for (int i = 0; i + 1 < values.length; i += 2) {
                if (values[i + 1] instanceof List<?> entries && line.contains((String) values[i])) {
                    for (Object entry : entries) result.add(line(line.replace((String) values[i], String.valueOf(entry)), values));
                    expanded = true;
                }
            }
            if (!expanded) result.add(line(line, values));
        }
        return result;
    }

    private static String line(String line, Object... values) {
        for (int i = 0; i + 1 < values.length; i += 2) {
            if (!(values[i + 1] instanceof List<?>)) line = line.replace((String) values[i], String.valueOf(values[i + 1]));
        }
        return GradientColorParser.parse(line);
    }
}
