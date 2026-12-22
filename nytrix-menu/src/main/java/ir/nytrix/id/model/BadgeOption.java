package ir.nytrix.id.model;

import org.bukkit.Material;

/** Badge loaded from achievements.yml. Empty strings mean "no requirement". */
public record BadgeOption(
        String id,
        String name,
        String symbol,
        Material icon,
        String description,
        String requiresAchievement,
        String permission) {
}
