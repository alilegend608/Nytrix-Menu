package ir.nytrix.id.model;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * In-memory representation of one player's NYTRIX ID data.
 *
 * <p>Fields are volatile / concurrent because the profile is created on a storage thread, mutated on the
 * main thread and may be read by PlaceholderAPI from other threads. It never touches the Bukkit API.
 */
public final class PlayerProfile {

    private final UUID uuid;
    private volatile String name;
    private volatile long firstJoin;
    private volatile long lastSeen;
    private volatile String color = "";
    private volatile String symbol = "";
    private volatile String badge;
    private volatile Visibility visibility = Visibility.PUBLIC;
    private volatile boolean acceptRequests = true;
    private volatile boolean showStats = true;
    private volatile boolean showShowcase = true;
    private volatile boolean showOnline = true;
    private volatile boolean guiSounds = true;
    private volatile String group = "";
    private volatile String prefix = "";

    private final Map<String, Long> stats = new ConcurrentHashMap<>();
    private final Map<String, AchievementProgress> achievements = new ConcurrentHashMap<>();
    private final List<String> showcase = new CopyOnWriteArrayList<>();

    private volatile Map<UUID, String> friends = Map.of();
    private volatile Map<UUID, String> incoming = Map.of();
    private volatile Map<UUID, String> outgoing = Map.of();

    private volatile boolean dirty;
    private volatile boolean transientProfile;

    public PlayerProfile(UUID uuid, String name) {
        this.uuid = uuid;
        this.name = name == null ? "Unknown" : name;
    }

    // ---------------------------------------------------------------- identity

    public UUID uuid() {
        return uuid;
    }

    public String name() {
        return name;
    }

    public void setName(String name) {
        if (name != null && !name.equals(this.name)) {
            this.name = name;
            dirty = true;
        }
    }

    public long firstJoin() {
        return firstJoin;
    }

    public void setFirstJoin(long value) {
        this.firstJoin = value;
        dirty = true;
    }

    public long lastSeen() {
        return lastSeen;
    }

    public void setLastSeen(long value) {
        this.lastSeen = value;
        dirty = true;
    }

    public String group() {
        return group;
    }

    public String prefix() {
        return prefix;
    }

    public void setRank(String group, String prefix) {
        String g = group == null ? "" : group;
        String p = prefix == null ? "" : prefix;
        if (!g.equals(this.group) || !p.equals(this.prefix)) {
            this.group = g;
            this.prefix = p;
            dirty = true;
        }
    }

    // ---------------------------------------------------------------- customization

    public String color() {
        return color;
    }

    public void setColor(String color) {
        this.color = color == null ? "" : color;
        dirty = true;
    }

    public String symbol() {
        return symbol;
    }

    public void setSymbol(String symbol) {
        this.symbol = symbol == null ? "" : symbol;
        dirty = true;
    }

    /** Selected badge id or null. */
    public String badge() {
        return badge;
    }

    public void setBadge(String badge) {
        this.badge = (badge == null || badge.isEmpty()) ? null : badge;
        dirty = true;
    }

    public Visibility visibility() {
        return visibility;
    }

    public void setVisibility(Visibility visibility) {
        this.visibility = visibility == null ? Visibility.PUBLIC : visibility;
        dirty = true;
    }

    // ---------------------------------------------------------------- settings

    public boolean acceptRequests() {
        return acceptRequests;
    }

    public void setAcceptRequests(boolean value) {
        this.acceptRequests = value;
        dirty = true;
    }

    public boolean showStats() {
        return showStats;
    }

    public void setShowStats(boolean value) {
        this.showStats = value;
        dirty = true;
    }

    public boolean showShowcase() {
        return showShowcase;
    }

    public void setShowShowcase(boolean value) {
        this.showShowcase = value;
        dirty = true;
    }

    public boolean showOnline() {
        return showOnline;
    }

    public void setShowOnline(boolean value) {
        this.showOnline = value;
        dirty = true;
    }

    public boolean guiSounds() {
        return guiSounds;
    }

    public void setGuiSounds(boolean value) {
        this.guiSounds = value;
        dirty = true;
    }

    // ---------------------------------------------------------------- statistics

    public long stat(String key) {
        return stats.getOrDefault(key, 0L);
    }

    public boolean hasStat(String key) {
        return stats.containsKey(key);
    }

    public void setStat(String key, long value) {
        Long previous = stats.put(key, Math.max(0L, value));
        if (previous == null || previous != Math.max(0L, value)) {
            dirty = true;
        }
    }

    public void addStat(String key, long delta) {
        stats.merge(key, delta, (a, b) -> Math.max(0L, a + b));
        dirty = true;
    }

    public Map<String, Long> stats() {
        return Collections.unmodifiableMap(stats);
    }

    // ---------------------------------------------------------------- achievements

    public Map<String, AchievementProgress> achievements() {
        return Collections.unmodifiableMap(achievements);
    }

    public AchievementProgress achievement(String id) {
        return achievements.get(id);
    }

    public boolean isCompleted(String id) {
        AchievementProgress progress = achievements.get(id);
        return progress != null && progress.completed();
    }

    public int completedCount() {
        int count = 0;
        for (AchievementProgress progress : achievements.values()) {
            if (progress.completed()) {
                count++;
            }
        }
        return count;
    }

    public void completeAchievement(String id, long progress, long completedAt) {
        achievements.put(id, new AchievementProgress(progress, completedAt));
        dirty = true;
    }

    public void removeAchievement(String id) {
        if (achievements.remove(id) != null) {
            showcase.remove(id);
            dirty = true;
        }
    }

    // ---------------------------------------------------------------- showcase

    public List<String> showcase() {
        return Collections.unmodifiableList(showcase);
    }

    public void setShowcase(List<String> ids) {
        showcase.clear();
        showcase.addAll(ids);
        dirty = true;
    }

    // ---------------------------------------------------------------- social (not stored with the profile row)

    public Map<UUID, String> friends() {
        return friends;
    }

    public Map<UUID, String> incoming() {
        return incoming;
    }

    public Map<UUID, String> outgoing() {
        return outgoing;
    }

    public void setSocial(Map<UUID, String> friends, Map<UUID, String> incoming, Map<UUID, String> outgoing) {
        this.friends = Map.copyOf(friends);
        this.incoming = Map.copyOf(incoming);
        this.outgoing = Map.copyOf(outgoing);
    }

    // ---------------------------------------------------------------- persistence state

    public boolean isDirty() {
        return dirty;
    }

    public void markDirty() {
        dirty = true;
    }

    public void clearDirty() {
        dirty = false;
    }

    /** True when loading from storage failed; such a profile is never written back. */
    public boolean isTransientProfile() {
        return transientProfile;
    }

    public void setTransientProfile(boolean value) {
        this.transientProfile = value;
    }

    /** Deep copy used to hand a consistent snapshot to the storage thread. */
    public PlayerProfile copy() {
        PlayerProfile c = new PlayerProfile(uuid, name);
        c.firstJoin = firstJoin;
        c.lastSeen = lastSeen;
        c.color = color;
        c.symbol = symbol;
        c.badge = badge;
        c.visibility = visibility;
        c.acceptRequests = acceptRequests;
        c.showStats = showStats;
        c.showShowcase = showShowcase;
        c.showOnline = showOnline;
        c.guiSounds = guiSounds;
        c.group = group;
        c.prefix = prefix;
        c.stats.putAll(stats);
        c.achievements.putAll(achievements);
        c.showcase.addAll(showcase);
        c.friends = friends;
        c.incoming = incoming;
        c.outgoing = outgoing;
        c.transientProfile = transientProfile;
        return c;
    }
}
