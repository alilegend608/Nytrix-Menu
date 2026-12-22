package ir.nytrix.id.api;

import ir.nytrix.id.NytrixIdPlugin;
import ir.nytrix.id.model.AchievementDefinition;
import ir.nytrix.id.model.PlayerProfile;
import ir.nytrix.id.model.StatisticDefinition;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import java.util.Locale;
import java.util.Optional;
import java.util.UUID;

/**
 * Public API for other plugins (for example minigames that want to record wins and losses).
 * Every method must be called from the main server thread. Statistics read from Minecraft itself
 * (source VANILLA in statistics.yml) cannot be written through the API.
 */
public final class NytrixIdApi {

    private static volatile NytrixIdPlugin plugin;

    private NytrixIdApi() {
    }

    public static void init(NytrixIdPlugin instance) {
        plugin = instance;
    }

    public static void shutdown() {
        plugin = null;
    }

    public static boolean isAvailable() {
        return plugin != null;
    }

    /** Read-only snapshot of an online player's profile. */
    public static Optional<PlayerProfile> getProfile(UUID uuid) {
        NytrixIdPlugin p = plugin;
        if (p == null || uuid == null) {
            return Optional.empty();
        }
        PlayerProfile profile = p.profiles().get(uuid);
        return profile == null ? Optional.empty() : Optional.of(profile.copy());
    }

    /** Adds to a statistic of an online player. Returns false when nothing was changed. */
    public static boolean addStat(UUID uuid, String key, long amount) {
        PlayerProfile profile = writableProfile(uuid, key);
        if (profile == null || amount <= 0) {
            return false;
        }
        profile.addStat(key.toLowerCase(Locale.ROOT), amount);
        afterChange(uuid, profile);
        return true;
    }

    /** Sets a statistic of an online player. Returns false when nothing was changed. */
    public static boolean setStat(UUID uuid, String key, long value) {
        PlayerProfile profile = writableProfile(uuid, key);
        if (profile == null || value < 0) {
            return false;
        }
        profile.setStat(key.toLowerCase(Locale.ROOT), value);
        afterChange(uuid, profile);
        return true;
    }

    /** Completes an achievement of an online player. Returns false if unknown or already completed. */
    public static boolean grantAchievement(UUID uuid, String achievementId) {
        NytrixIdPlugin p = plugin;
        Player player = uuid == null ? null : Bukkit.getPlayer(uuid);
        if (p == null || player == null) {
            return false;
        }
        PlayerProfile profile = p.profiles().get(uuid);
        AchievementDefinition def = p.achievements().get(achievementId);
        if (profile == null || def == null) {
            return false;
        }
        return p.achievements().complete(player, profile, def);
    }

    /** Opens the viewer's own profile menu. */
    public static void openProfile(Player viewer) {
        NytrixIdPlugin p = plugin;
        if (p != null && viewer != null) {
            p.opener().openOwn(viewer);
        }
    }

    private static PlayerProfile writableProfile(UUID uuid, String key) {
        NytrixIdPlugin p = plugin;
        if (p == null || uuid == null || key == null || !key.toLowerCase(Locale.ROOT).matches("[a-z0-9_]{1,32}")) {
            return null;
        }
        StatisticDefinition definition = p.statistics().get(key);
        if (definition != null && definition.source() == StatisticDefinition.Source.VANILLA) {
            return null;
        }
        return p.profiles().get(uuid);
    }

    private static void afterChange(UUID uuid, PlayerProfile profile) {
        NytrixIdPlugin p = plugin;
        Player player = Bukkit.getPlayer(uuid);
        if (p != null && player != null) {
            p.achievements().evaluate(player, profile);
        }
    }
}
