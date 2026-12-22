package ir.nytrix.id.service;

import ir.nytrix.id.NytrixIdPlugin;
import ir.nytrix.id.util.Formats;
import ir.nytrix.id.util.Text;
import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Player;

import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/** Profile colors and symbols from config.yml. */
public final class CosmeticRegistry {

    public record ColorOption(String id, String name, String hex, Material icon, String permission) {
    }

    public record SymbolOption(String id, String symbol, String name, Material icon, String permission) {
    }

    private static final ColorOption BUILT_IN = new ColorOption("purple", "Purple", "#a855f7", Material.PURPLE_DYE, "");

    private final NytrixIdPlugin plugin;
    private volatile Map<String, ColorOption> colors = Map.of();
    private volatile Map<String, SymbolOption> symbols = Map.of();

    public CosmeticRegistry(NytrixIdPlugin plugin) {
        this.plugin = plugin;
    }

    public void reload() {
        FileConfiguration config = plugin.configs().get("config.yml");

        Map<String, ColorOption> newColors = new LinkedHashMap<>();
        ConfigurationSection colorSection = config.getConfigurationSection("profile.colors");
        if (colorSection != null) {
            for (String id : colorSection.getKeys(false)) {
                ConfigurationSection s = colorSection.getConfigurationSection(id);
                if (s == null) {
                    continue;
                }
                String hex = s.getString("hex", "");
                if (!Text.isHex(hex)) {
                    plugin.getLogger().warning("Color '" + id + "' has an invalid hex value and was skipped.");
                    continue;
                }
                newColors.put(id, new ColorOption(id, s.getString("name", id), hex,
                        Formats.material(s.getString("material"), Material.PURPLE_DYE), s.getString("permission", "")));
            }
        }
        if (newColors.isEmpty()) {
            newColors.put(BUILT_IN.id(), BUILT_IN);
        }

        Map<String, SymbolOption> newSymbols = new LinkedHashMap<>();
        ConfigurationSection symbolSection = config.getConfigurationSection("profile.symbols");
        if (symbolSection != null) {
            for (String id : symbolSection.getKeys(false)) {
                ConfigurationSection s = symbolSection.getConfigurationSection(id);
                if (s == null) {
                    continue;
                }
                String symbol = s.getString("symbol", "");
                if (symbol.isBlank() || symbol.length() > 4) {
                    plugin.getLogger().warning("Symbol '" + id + "' is empty or too long and was skipped.");
                    continue;
                }
                newSymbols.put(id, new SymbolOption(id, symbol, s.getString("name", id),
                        Formats.material(s.getString("material"), Material.NETHER_STAR), s.getString("permission", "")));
            }
        }
        this.colors = Collections.unmodifiableMap(newColors);
        this.symbols = Collections.unmodifiableMap(newSymbols);
    }

    public Collection<ColorOption> colors() {
        return colors.values();
    }

    public Collection<SymbolOption> symbols() {
        return symbols.values();
    }

    public ColorOption color(String id) {
        return id == null ? null : colors.get(id);
    }

    public SymbolOption symbol(String id) {
        return id == null ? null : symbols.get(id);
    }

    /** The player's color, or the configured default when the stored id no longer exists. */
    public ColorOption colorOrDefault(String id) {
        ColorOption option = color(id);
        if (option != null) {
            return option;
        }
        option = colors.get(plugin.settings().defaultColor);
        return option != null ? option : colors.values().iterator().next();
    }

    public boolean hasAccess(Player player, String permission) {
        return permission == null || permission.isBlank() || player.hasPermission(permission);
    }
}
