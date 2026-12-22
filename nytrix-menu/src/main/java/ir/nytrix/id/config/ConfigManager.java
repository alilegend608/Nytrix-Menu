package ir.nytrix.id.config;

import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Loads the five YAML files from the plugin folder. Missing files are copied from the jar, and the
 * bundled copy is attached as defaults so missing keys fall back to sane values.
 * The whole set is swapped atomically, which makes reload safe.
 */
public final class ConfigManager {

    public static final List<String> FILES =
            List.of("config.yml", "menus.yml", "messages.yml", "achievements.yml", "statistics.yml");

    private final JavaPlugin plugin;
    private volatile Map<String, YamlConfiguration> loaded = Map.of();

    public ConfigManager(JavaPlugin plugin) {
        this.plugin = plugin;
    }

    public void load() {
        File dataFolder = plugin.getDataFolder();
        if (!dataFolder.exists() && !dataFolder.mkdirs()) {
            plugin.getLogger().warning("Could not create the plugin folder " + dataFolder);
        }
        File database = new File(dataFolder, "database");
        if (!database.exists() && !database.mkdirs()) {
            plugin.getLogger().warning("Could not create the database folder " + database);
        }

        Map<String, YamlConfiguration> next = new HashMap<>();
        for (String name : FILES) {
            File file = new File(dataFolder, name);
            if (!file.exists()) {
                plugin.saveResource(name, false);
            }
            YamlConfiguration yaml = YamlConfiguration.loadConfiguration(file);
            try (InputStream in = plugin.getResource(name)) {
                if (in != null) {
                    yaml.setDefaults(YamlConfiguration.loadConfiguration(new InputStreamReader(in, StandardCharsets.UTF_8)));
                }
            } catch (IOException ex) {
                plugin.getLogger().warning("Could not read bundled defaults for " + name + ": " + ex.getMessage());
            }
            next.put(name, yaml);
        }
        loaded = next;
    }

    public YamlConfiguration get(String name) {
        YamlConfiguration yaml = loaded.get(name);
        if (yaml == null) {
            throw new IllegalStateException("Configuration not loaded: " + name);
        }
        return yaml;
    }
}
