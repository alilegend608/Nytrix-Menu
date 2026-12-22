package ir.nytrix.id.model;

import org.bukkit.Material;
import org.bukkit.Statistic;

import java.util.List;

/** Statistic loaded from statistics.yml. */
public record StatisticDefinition(
        String key,
        boolean enabled,
        String name,
        Material icon,
        Source source,
        Format format,
        List<Statistic> vanilla,
        long divisor,
        List<String> lore) {

    public enum Source {
        /** Read from Minecraft's own statistics. */
        VANILLA,
        /** Counted by NYTRIX ID itself. */
        TRACKED,
        /** Only shown after another plugin or an admin has recorded a value. */
        EXTERNAL
    }

    public enum Format {
        NUMBER,
        /** Value in seconds. */
        DURATION,
        /** Value in centimetres. */
        DISTANCE
    }
}
