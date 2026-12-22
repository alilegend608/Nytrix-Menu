package ir.nytrix.id.service;

import ir.nytrix.id.NytrixIdPlugin;
import ir.nytrix.id.model.PlayerProfile;
import ir.nytrix.id.model.StatisticDefinition;
import ir.nytrix.id.model.StatisticDefinition.Format;
import ir.nytrix.id.model.StatisticDefinition.Source;
import ir.nytrix.id.util.Formats;
import org.bukkit.Material;
import org.bukkit.Statistic;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** Loads statistic definitions and collects values from Minecraft's own statistics. */
public final class StatisticsService {

    private final NytrixIdPlugin plugin;
    private volatile Map<String, StatisticDefinition> definitions = Map.of();

    public StatisticsService(NytrixIdPlugin plugin) {
        this.plugin = plugin;
    }

    public void reload() {
        Map<String, StatisticDefinition> loaded = new LinkedHashMap<>();
        ConfigurationSection section = plugin.configs().get("statistics.yml").getConfigurationSection("statistics");
        if (section != null) {
            for (String key : section.getKeys(false)) {
                ConfigurationSection s = section.getConfigurationSection(key);
                if (s == null) {
                    continue;
                }
                String normalized = key.toLowerCase(Locale.ROOT);
                if (!normalized.matches("[a-z0-9_]{1,32}")) {
                    plugin.getLogger().warning("Statistic key '" + key + "' is invalid and was skipped.");
                    continue;
                }
                List<Statistic> vanilla = new ArrayList<>();
                for (String name : s.getStringList("vanilla")) {
                    try {
                        Statistic statistic = Statistic.valueOf(name.trim().toUpperCase(Locale.ROOT));
                        if (statistic.getType() != Statistic.Type.UNTYPED) {
                            plugin.getLogger().warning("Statistic " + name + " needs a material/entity and is not supported.");
                            continue;
                        }
                        vanilla.add(statistic);
                    } catch (IllegalArgumentException ex) {
                        plugin.getLogger().warning("Unknown Minecraft statistic '" + name + "' in statistics.yml.");
                    }
                }
                loaded.put(normalized, new StatisticDefinition(
                        normalized,
                        s.getBoolean("enabled", true),
                        s.getString("name", normalized),
                        Formats.material(s.getString("icon"), Material.PAPER),
                        parse(Source.class, s.getString("source"), Source.EXTERNAL),
                        parse(Format.class, s.getString("format"), Format.NUMBER),
                        List.copyOf(vanilla),
                        Math.max(1L, s.getLong("divisor", 1L)),
                        s.getStringList("lore")));
            }
        }
        this.definitions = Collections.unmodifiableMap(loaded);
    }

    private static <E extends Enum<E>> E parse(Class<E> type, String value, E fallback) {
        if (value == null) {
            return fallback;
        }
        try {
            return Enum.valueOf(type, value.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException ex) {
            return fallback;
        }
    }

    public List<StatisticDefinition> definitions() {
        return new ArrayList<>(definitions.values());
    }

    public StatisticDefinition get(String key) {
        return key == null ? null : definitions.get(key.toLowerCase(Locale.ROOT));
    }

    /**
     * Definitions that can be shown for a profile. EXTERNAL statistics are only listed once a value has
     * actually been recorded, so the menu never shows invented data.
     */
    public List<StatisticDefinition> visibleFor(PlayerProfile profile) {
        List<StatisticDefinition> result = new ArrayList<>();
        for (StatisticDefinition def : definitions.values()) {
            if (!def.enabled()) {
                continue;
            }
            if (def.source() == Source.EXTERNAL && !profile.hasStat(def.key())) {
                continue;
            }
            result.add(def);
        }
        return result;
    }

    /** Reads Minecraft statistics of an online player into the profile. Main thread only. */
    public void collect(Player player, PlayerProfile profile) {
        for (StatisticDefinition def : definitions.values()) {
            if (def.source() != Source.VANILLA || def.vanilla().isEmpty()) {
                continue;
            }
            long total = 0;
            for (Statistic statistic : def.vanilla()) {
                try {
                    total += player.getStatistic(statistic);
                } catch (IllegalArgumentException ignored) {
                    // Statistic not available on this server version; skip it.
                }
            }
            profile.setStat(def.key(), total / def.divisor());
        }
    }

    public String format(StatisticDefinition def, long value) {
        return switch (def.format()) {
            case NUMBER -> Formats.number(value);
            case DURATION -> formatDuration(value);
            case DISTANCE -> Formats.distance(value);
        };
    }

    /** Formats seconds as "1d 2h 3m" using the units from messages.yml. */
    public String formatDuration(long seconds) {
        long total = Math.max(0, seconds);
        String d = plugin.messages().raw("format.day");
        String h = plugin.messages().raw("format.hour");
        String m = plugin.messages().raw("format.minute");
        String s = plugin.messages().raw("format.second");
        long days = total / 86_400;
        long hours = (total % 86_400) / 3_600;
        long minutes = (total % 3_600) / 60;
        if (days > 0) {
            return days + d + " " + hours + h + " " + minutes + m;
        }
        if (hours > 0) {
            return hours + h + " " + minutes + m;
        }
        if (minutes > 0) {
            return minutes + m;
        }
        return total + s;
    }
}
