package ir.nytrix.id.util;

import org.bukkit.NamespacedKey;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.Plugin;

/** Persistent data keys used to recognise plugin items. */
public final class Keys {

    private static NamespacedKey guiItem;
    private static NamespacedKey openItem;

    private Keys() {
    }

    public static void init(Plugin plugin) {
        guiItem = new NamespacedKey(plugin, "gui_item");
        openItem = new NamespacedKey(plugin, "open_item");
    }

    public static NamespacedKey guiItem() {
        return guiItem;
    }

    public static NamespacedKey openItem() {
        return openItem;
    }

    public static boolean has(ItemStack item, NamespacedKey key) {
        if (item == null || !item.hasItemMeta()) {
            return false;
        }
        ItemMeta meta = item.getItemMeta();
        return meta != null && meta.getPersistentDataContainer().has(key, PersistentDataType.BYTE);
    }

    public static boolean isGuiItem(ItemStack item) {
        return has(item, guiItem);
    }
}
