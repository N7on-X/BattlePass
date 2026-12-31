package io.github.n7onx.asterpass.gui;

import io.github.n7onx.asterpass.AsterPass;
import io.github.n7onx.asterpass.models.ShopItem;
import io.github.n7onx.asterpass.utils.GradientColorParser;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

/** The Battle Coins shop; its goods come from shop.yml. */
public final class ShopMenu extends Menu {

    public ShopMenu(AsterPass plugin, Player player) {
        super(plugin, player, "shop", BaseHolder.MenuContext.menu(BaseHolder.MenuType.SHOP));
        for (ShopItem item : plugin.getShopManager().getShopItems().values()) {
            ItemStack icon = new ItemStack(item.material);
            ItemMeta meta = icon.getItemMeta();
            meta.setDisplayName(GradientColorParser.parse(item.displayName));
            meta.setLore(item.lore.stream().map(GradientColorParser::parse).toList());
            icon.setItemMeta(meta);
            put(item.slot, icon, () -> plugin.getShopManager().purchaseItem(player, item.slot));
        }
        button("balance", null, playerValues());
        backButton();
    }
}
