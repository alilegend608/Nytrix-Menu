package ir.nytrix.id.config;

import ir.nytrix.id.gui.ItemBuilder;
import ir.nytrix.id.util.Ph;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** One configured menu item (slot, material, name, lore). */
public record ItemSpec(int slot, Material material, String name, List<String> lore, boolean glow, int modelData) {

    public ItemBuilder builder(Map<String, String> placeholders) {
        return builder(placeholders, material);
    }

    /** Builds the item using another material (for entries whose icon comes from data). */
    public ItemBuilder builder(Map<String, String> placeholders, Material override) {
        List<String> lines = new ArrayList<>();
        for (String line : lore) {
            // A placeholder value may contain several lines separated by \n.
            for (String part : Ph.apply(line, placeholders).split("\n", -1)) {
                lines.add(part);
            }
        }
        return ItemBuilder.of(override == null ? material : override)
                .name(Ph.apply(name, placeholders))
                .lore(lines)
                .glow(glow)
                .modelData(modelData);
    }

    public ItemStack build(Map<String, String> placeholders) {
        return builder(placeholders).build();
    }
}
