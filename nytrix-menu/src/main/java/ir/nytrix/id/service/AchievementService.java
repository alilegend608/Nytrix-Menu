package ir.nytrix.id.service;

import ir.nytrix.id.NytrixIdPlugin;
import ir.nytrix.id.model.AchievementDefinition;
import ir.nytrix.id.model.AchievementDefinition.Type;
import ir.nytrix.id.model.AchievementProgress;
import ir.nytrix.id.model.BadgeOption;
import ir.nytrix.id.model.PlayerProfile;
import ir.nytrix.id.model.StatisticDefinition;
import ir.nytrix.id.util.Formats;
import ir.nytrix.id.util.Ph;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Player;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** Achievement framework: definitions, progress, completion, rewards and badges. */
public final class AchievementService {

    private static final String ID_PATTERN = "[a-z0-9_-]{1,32}";

    private final NytrixIdPlugin plugin;
    private volatile Map<String, AchievementDefinition> definitions = Map.of();
    private volatile Map<String, BadgeOption> badges = Map.of();

    public AchievementService(NytrixIdPlugin plugin) {
        this.plugin = plugin;
    }

    public void reload() {
        FileConfiguration config = plugin.configs().get("achievements.yml");

        Map<String, AchievementDefinition> loaded = new LinkedHashMap<>();
        ConfigurationSection section = config.getConfigurationSection("achievements");
        if (section != null) {
            for (String rawId : section.getKeys(false)) {
                String id = rawId.toLowerCase(Locale.ROOT);
                ConfigurationSection a = section.getConfigurationSection(rawId);
                if (a == null || !id.matches(ID_PATTERN)) {
                    plugin.getLogger().warning("Achievement id '" + rawId + "' is invalid and was skipped.");
                    continue;
                }
                Type type;
                try {
                    type = Type.valueOf(a.getString("type", "MANUAL").trim().toUpperCase(Locale.ROOT));
                } catch (IllegalArgumentException ex) {
                    plugin.getLogger().warning("Achievement '" + id + "' has an unknown type and was skipped.");
                    continue;
                }
                String stat = a.getString("stat", "").toLowerCase(Locale.ROOT);
                if (type == Type.STAT && stat.isEmpty()) {
                    plugin.getLogger().warning("Achievement '" + id + "' needs a 'stat' and was skipped.");
                    continue;
                }
                long target = type == Type.MANUAL ? 1L : Math.max(1L, a.getLong("target", 1L));
                loaded.put(id, new AchievementDefinition(
                        id,
                        a.getString("name", id),
                        a.getString("description", ""),
                        Formats.material(a.getString("icon"), Material.PAPER),
                        type,
                        stat,
                        target,
                        a.getStringList("reward.commands"),
                        a.getString("reward.description", "")));
            }
        }

        Map<String, BadgeOption> loadedBadges = new LinkedHashMap<>();
        ConfigurationSection badgeSection = config.getConfigurationSection("badges");
        if (badgeSection != null) {
            for (String rawId : badgeSection.getKeys(false)) {
                String id = rawId.toLowerCase(Locale.ROOT);
                ConfigurationSection b = badgeSection.getConfigurationSection(rawId);
                if (b == null || !id.matches(ID_PATTERN)) {
                    plugin.getLogger().warning("Badge id '" + rawId + "' is invalid and was skipped.");
                    continue;
                }
                loadedBadges.put(id, new BadgeOption(
                        id,
                        b.getString("name", id),
                        b.getString("symbol", ""),
                        Formats.material(b.getString("icon"), Material.NETHER_STAR),
                        b.getString("description", ""),
                        b.getString("requires-achievement", "").toLowerCase(Locale.ROOT),
                        b.getString("permission", "")));
            }
        }
        this.definitions = Collections.unmodifiableMap(loaded);
        this.badges = Collections.unmodifiableMap(loadedBadges);
    }

    // ------------------------------------------------------------------ lookups

    public List<AchievementDefinition> definitions() {
        return new ArrayList<>(definitions.values());
    }

    public AchievementDefinition get(String id) {
        return id == null ? null : definitions.get(id.toLowerCase(Locale.ROOT));
    }

    public Collection<BadgeOption> badges() {
        return badges.values();
    }

    public BadgeOption badge(String id) {
        return id == null ? null : badges.get(id.toLowerCase(Locale.ROOT));
    }

    public boolean isBadgeUnlocked(Player player, PlayerProfile profile, BadgeOption badge) {
        boolean achievementOk = badge.requiresAchievement().isEmpty() || profile.isCompleted(badge.requiresAchievement());
        boolean permissionOk = badge.permission().isEmpty() || player.hasPermission(badge.permission());
        return achievementOk && permissionOk;
    }

    // ------------------------------------------------------------------ progress

    public long progress(PlayerProfile profile, AchievementDefinition def) {
        return switch (def.type()) {
            case STAT -> profile.stat(def.stat());
            case FRIENDS -> profile.friends().size();
            case MANUAL -> profile.isCompleted(def.id()) ? 1L : 0L;
        };
    }

    /** Checks all automatic achievements of an online player. Main thread only. */
    public void evaluate(Player player, PlayerProfile profile) {
        if (!plugin.settings().featAchievements) {
            return;
        }
        for (AchievementDefinition def : definitions.values()) {
            if (def.type() == Type.MANUAL || profile.isCompleted(def.id())) {
                continue;
            }
            if (progress(profile, def) >= def.target()) {
                complete(player, profile, def);
            }
        }
    }

    /** Completes an achievement (used by evaluate, the API and admin commands). */
    public boolean complete(Player player, PlayerProfile profile, AchievementDefinition def) {
        if (profile.isCompleted(def.id())) {
            return false;
        }
        profile.completeAchievement(def.id(), def.target(), System.currentTimeMillis());
        plugin.messages().send(player, "achievement.completed", "name", def.name());
        player.playSound(player.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 0.7f, 1.2f);
        for (String command : def.rewardCommands()) {
            String line = command.replace("{player}", player.getName()).replace("{uuid}", player.getUniqueId().toString());
            if (!line.isBlank()) {
                Bukkit.dispatchCommand(Bukkit.getConsoleSender(), line);
            }
        }
        plugin.profiles().save(profile);
        return true;
    }

    public boolean revoke(PlayerProfile profile, String id) {
        if (!profile.isCompleted(id)) {
            return false;
        }
        profile.removeAchievement(id);
        plugin.profiles().save(profile);
        return true;
    }

    // ------------------------------------------------------------------ display

    /** Placeholders describing one achievement for one profile (used in menus). */
    public Map<String, String> placeholders(PlayerProfile profile, AchievementDefinition def) {
        boolean done = profile.isCompleted(def.id());
        long progress = done ? def.target() : Math.min(def.target(), progress(profile, def));
        AchievementProgress stored = profile.achievement(def.id());
        String date = done && stored != null
                ? plugin.settings().dateFormatter.format(Instant.ofEpochMilli(stored.completedAt()))
                : "-";
        Map<String, String> ph = Ph.of(
                "id", def.id(),
                "name", def.name(),
                "description", def.description(),
                "progress", formatValue(def, progress),
                "target", formatValue(def, def.target()),
                "percent", String.valueOf(Formats.percent(progress, def.target())),
                "bar", Formats.bar(progress, def.target(), 20, "&d", "&8"),
                "date", date,
                "reward", def.rewardText().isBlank() ? "&8None" : def.rewardText());
        return ph;
    }

    private String formatValue(AchievementDefinition def, long value) {
        if (def.type() == Type.STAT) {
            StatisticDefinition stat = plugin.statistics().get(def.stat());
            if (stat != null) {
                return plugin.statistics().format(stat, value);
            }
        }
        return Formats.number(value);
    }
}
