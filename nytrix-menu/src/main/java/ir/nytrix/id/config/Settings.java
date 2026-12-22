package ir.nytrix.id.config;

import ir.nytrix.id.model.Visibility;
import ir.nytrix.id.util.Formats;
import org.bukkit.Material;
import org.bukkit.configuration.file.FileConfiguration;

import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.logging.Logger;

/** Immutable, typed snapshot of config.yml. A new instance is built on every reload. */
public final class Settings {

    public final String storageType;
    public final String sqliteFile;
    public final int autosaveSeconds;
    public final int statsRefreshSeconds;

    public final boolean featStatistics;
    public final boolean featAchievements;
    public final boolean featShowcase;
    public final boolean featCustomization;
    public final boolean featFriends;
    public final boolean featOpenItem;
    public final boolean featFabric;
    public final boolean featLuckPerms;
    public final boolean featPlaceholderApi;

    public final int clickCooldownMs;
    public final boolean defaultSounds;
    public final DateTimeFormatter dateFormatter;

    public final String defaultColor;
    public final String defaultSymbol;
    public final Visibility defaultVisibility;
    public final int showcaseMax;

    public final String fallbackRank;
    public final String fallbackGroup;

    public final int pointsPerLevel;
    public final int maxLevel;
    public final double pointsPerHour;
    public final double pointsPerAchievement;
    public final double pointsPerFriend;

    public final int maxFriends;
    public final boolean notifyOnJoin;

    public final String fallbackNumber;
    public final String fallbackText;
    public final String noBadge;

    public final Material openItemMaterial;
    public final String openItemName;
    public final List<String> openItemLore;
    public final int openItemModelData;
    public final int openItemSlot;
    public final boolean openItemGiveOnJoin;
    public final boolean openItemLock;

    public final String fabricChannel;

    private Settings(FileConfiguration c, Logger log) {
        String type = c.getString("storage.type", "sqlite");
        if (!"sqlite".equalsIgnoreCase(type)) {
            log.warning("Storage type '" + type + "' is not available, using sqlite.");
        }
        this.storageType = "sqlite";
        this.sqliteFile = c.getString("storage.sqlite-file", "database/profiles.db");
        this.autosaveSeconds = Math.max(30, c.getInt("autosave-seconds", 300));
        this.statsRefreshSeconds = Math.max(5, c.getInt("stats-refresh-seconds", 30));

        this.featStatistics = c.getBoolean("features.statistics", true);
        this.featAchievements = c.getBoolean("features.achievements", true);
        this.featShowcase = c.getBoolean("features.showcase", true);
        this.featCustomization = c.getBoolean("features.customization", true);
        this.featFriends = c.getBoolean("features.friends", true);
        this.featOpenItem = c.getBoolean("features.open-item", true);
        this.featFabric = c.getBoolean("features.fabric-bridge", true);
        this.featLuckPerms = c.getBoolean("features.luckperms", true);
        this.featPlaceholderApi = c.getBoolean("features.placeholderapi", true);

        this.clickCooldownMs = Math.max(0, c.getInt("gui.click-cooldown-ms", 150));
        this.defaultSounds = c.getBoolean("gui.default-sounds", true);

        ZoneId zone = ZoneId.systemDefault();
        String zoneName = c.getString("time-zone", "");
        if (zoneName != null && !zoneName.isBlank()) {
            try {
                zone = ZoneId.of(zoneName.trim());
            } catch (Exception ex) {
                log.warning("Invalid time-zone '" + zoneName + "', using the server default.");
            }
        }
        DateTimeFormatter formatter;
        try {
            formatter = DateTimeFormatter.ofPattern(c.getString("date-format", "yyyy-MM-dd")).withZone(zone);
        } catch (IllegalArgumentException ex) {
            log.warning("Invalid date-format, using yyyy-MM-dd.");
            formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd").withZone(zone);
        }
        this.dateFormatter = formatter;

        this.defaultColor = c.getString("profile.default-color", "purple");
        this.defaultSymbol = c.getString("profile.default-symbol", "star");
        this.defaultVisibility = Visibility.parse(c.getString("profile.default-visibility"), Visibility.PUBLIC);
        this.showcaseMax = Math.max(0, Math.min(21, c.getInt("profile.showcase-max-achievements", 3)));

        this.fallbackRank = c.getString("fallback.rank", "&7Player");
        this.fallbackGroup = c.getString("fallback.group", "default");

        this.pointsPerLevel = Math.max(1, c.getInt("level.points-per-level", 100));
        this.maxLevel = Math.max(1, c.getInt("level.max-level", 100));
        this.pointsPerHour = c.getDouble("level.points.per-playtime-hour", 5);
        this.pointsPerAchievement = c.getDouble("level.points.per-achievement", 25);
        this.pointsPerFriend = c.getDouble("level.points.per-friend", 5);

        this.maxFriends = Math.max(1, c.getInt("friends.max-friends", 50));
        this.notifyOnJoin = c.getBoolean("friends.notify-on-join", true);

        this.fallbackNumber = c.getString("placeholders.fallback-number", "0");
        this.fallbackText = c.getString("placeholders.fallback-text", "-");
        this.noBadge = c.getString("placeholders.no-badge", "");

        this.openItemMaterial = Formats.material(c.getString("open-item.material"), Material.NETHER_STAR);
        this.openItemName = c.getString("open-item.name", "&5NYTRIX ID");
        this.openItemLore = c.getStringList("open-item.lore");
        this.openItemModelData = c.getInt("open-item.custom-model-data", 0);
        this.openItemSlot = Math.max(0, Math.min(35, c.getInt("open-item.slot", 8)));
        this.openItemGiveOnJoin = c.getBoolean("open-item.give-on-join", true);
        this.openItemLock = c.getBoolean("open-item.lock-slot", true);

        this.fabricChannel = c.getString("fabric.channel", "nytrixid:main");
    }

    public static Settings load(FileConfiguration config, Logger log) {
        return new Settings(config, log);
    }
}
