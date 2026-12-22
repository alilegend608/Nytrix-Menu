package ir.nytrix.id.service;

import ir.nytrix.id.NytrixIdPlugin;
import ir.nytrix.id.config.Settings;
import ir.nytrix.id.model.PlayerProfile;

/** Identity level derived from real data (playtime, achievements, friends). Nothing is stored. */
public final class LevelService {

    private final NytrixIdPlugin plugin;

    public LevelService(NytrixIdPlugin plugin) {
        this.plugin = plugin;
    }

    public long points(PlayerProfile profile) {
        Settings s = plugin.settings();
        double hours = profile.stat("playtime") / 3600.0;
        double total = hours * s.pointsPerHour
                + profile.completedCount() * s.pointsPerAchievement
                + profile.friends().size() * s.pointsPerFriend;
        return Math.max(0L, (long) total);
    }

    public int level(PlayerProfile profile) {
        Settings s = plugin.settings();
        long level = 1 + points(profile) / s.pointsPerLevel;
        return (int) Math.min(s.maxLevel, level);
    }

    /** Points needed to reach the next level (equals current points at max level). */
    public long pointsForNext(PlayerProfile profile) {
        Settings s = plugin.settings();
        int level = level(profile);
        if (level >= s.maxLevel) {
            return points(profile);
        }
        return (long) level * s.pointsPerLevel;
    }
}
