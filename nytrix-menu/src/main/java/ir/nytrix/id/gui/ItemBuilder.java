package ir.nytrix.id.gui;

import ir.nytrix.id.util.Text;
import net.kyori.adventure.text.Component;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.OfflinePlayer;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.SkullMeta;
import org.bukkit.persistence.PersistentDataType;

import java.util.ArrayList;
import java.util.List;

/** Fluent builder for menu items. */
public final class ItemBuilder {

    private final ItemStack item;
    private final ItemMeta meta;

    private ItemBuilder(Material material) {
        this.item = new ItemStack(material);
        this.meta = item.getItemMeta();
    }

    public static ItemBuilder of(Material material) {
        return new ItemBuilder(material);
    }

    public ItemBuilder name(String legacy) {
        meta.displayName(Text.component(legacy));
        return this;
    }

    public ItemBuilder lore(List<String> lines) {
        List<Component> components = new ArrayList<>();
        for (String line : lines) {
            components.add(Text.component(line));
        }
        meta.lore(components);
        return this;
    }

    /** Adds the enchantment glint when enabled. */
    public ItemBuilder glow(boolean enabled) {
        if (enabled) {
            meta.setEnchantmentGlintOverride(true);
        }
        return this;
    }

    public ItemBuilder modelData(int data) {
        if (data > 0) {
            meta.setCustomModelData(data);
        }
        return this;
    }

    /** Sets the skull owner; ignored for non-skull items. */
    public ItemBuilder head(OfflinePlayer owner) {
        if (meta instanceof SkullMeta skull) {
            skull.setOwningPlayer(owner);
        }
        return this;
    }

    public ItemBuilder marker(NamespacedKey key) {
        meta.getPersistentDataContainer().set(key, PersistentDataType.BYTE, (byte) 1);
        return this;
    }

    public ItemStack build() {
        meta.addItemFlags(ItemFlag.values());
        item.setItemMeta(meta);
        return item;
    }
}
