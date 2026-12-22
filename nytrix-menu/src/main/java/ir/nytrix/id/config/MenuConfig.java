package ir.nytrix.id.config;

import ir.nytrix.id.NytrixIdPlugin;
import ir.nytrix.id.gui.ItemBuilder;
import ir.nytrix.id.util.Formats;
import ir.nytrix.id.util.Ph;
import ir.nytrix.id.util.Text;
import net.kyori.adventure.text.Component;
import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.inventory.ItemStack;

import java.util.List;
import java.util.Map;

/** Reads menu layouts from menus.yml. */
public final class MenuConfig {

    private final NytrixIdPlugin plugin;

    public MenuConfig(NytrixIdPlugin plugin) {
        this.plugin = plugin;
    }

    private FileConfiguration file() {
        return plugin.configs().get("menus.yml");
    }

    public int rows(String menu) {
        return Math.max(1, Math.min(6, file().getInt("menus." + menu + ".rows", 5)));
    }

    public Component title(String menu, Map<String, String> placeholders) {
        return Text.component(Ph.apply(file().getString("menus." + menu + ".title", "&5NYTRIX ID"), placeholders));
    }

    public boolean fillerEnabled(String menu) {
        return file().getBoolean("menus." + menu + ".filler", true);
    }

    public List<Integer> slots(String menu, String key) {
        return file().getIntegerList("menus." + menu + "." + key);
    }

    /** Returns the configured item or null when it is missing or disabled. */
    public ItemSpec spec(String menu, String key) {
        ConfigurationSection section = file().getConfigurationSection("menus." + menu + ".items." + key);
        if (section == null || !section.getBoolean("enabled", true)) {
            return null;
        }
        return parse(section);
    }

    /** Filler / accent pane from the "style" section. */
    public ItemStack styleItem(String key) {
        ConfigurationSection section = file().getConfigurationSection("style." + key);
        Material material = Material.BLACK_STAINED_GLASS_PANE;
        String name = " ";
        if (section != null) {
            material = Formats.material(section.getString("material"), material);
            name = section.getString("name", " ");
        }
        return ItemBuilder.of(material).name(name).build();
    }

    private ItemSpec parse(ConfigurationSection section) {
        Material material = Formats.material(section.getString("material"), Material.PAPER);
        return new ItemSpec(
                section.getInt("slot", -1),
                material,
                section.getString("name", " "),
                section.getStringList("lore"),
                section.getBoolean("glow", false),
                section.getInt("custom-model-data", 0));
    }
}
