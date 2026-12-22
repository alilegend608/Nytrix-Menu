package ir.nytrix.id.model;

import org.bukkit.Material;

import java.util.List;

/** Achievement loaded from achievements.yml. */
public record AchievementDefinition(
        String id,
        String name,
        String description,
        Material icon,
        Type type,
        String stat,
        long target,
        List<String> rewardCommands,
        String rewardText) {

    public enum Type {
        /** Progress equals a statistic value. */
        STAT,
        /** Progress equals the number of friends. */
        FRIENDS,
        /** Completed only through the API or an admin command. */
        MANUAL
    }
}
