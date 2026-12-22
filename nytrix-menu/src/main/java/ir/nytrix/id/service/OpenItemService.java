package ir.nytrix.id.service;

import ir.nytrix.id.NytrixIdPlugin;
import ir.nytrix.id.config.Settings;
import ir.nytrix.id.gui.ItemBuilder;
import ir.nytrix.id.util.Keys;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;

/** The configurable clickable item that opens the profile. */
public final class OpenItemService {

    private final NytrixIdPlugin plugin;

    public OpenItemService(NytrixIdPlugin plugin) {
        this.plugin = plugin;
    }

    public ItemStack create() {
        Settings s = plugin.settings();
        return ItemBuilder.of(s.openItemMaterial)
                .name(s.openItemName)
                .lore(s.openItemLore)
                .modelData(s.openItemModelData)
                .marker(Keys.openItem())
                .build();
    }

    public boolean isOpenItem(ItemStack item) {
        return Keys.has(item, Keys.openItem());
    }

    public boolean has(Player player) {
        for (ItemStack item : player.getInventory().getContents()) {
            if (isOpenItem(item)) {
                return true;
            }
        }
        return false;
    }

    /**
     * Gives the item into the configured slot when it is free.
     *
     * @return true if the player now has the item
     */
    public boolean give(Player player) {
        if (!plugin.settings().featOpenItem) {
            return false;
        }
        if (has(player)) {
            return true;
        }
        PlayerInventory inventory = player.getInventory();
        ItemStack current = inventory.getItem(plugin.settings().openItemSlot);
        if (current != null && !current.getType().isAir()) {
            return false;
        }
        inventory.setItem(plugin.settings().openItemSlot, create());
        return true;
    }
}
