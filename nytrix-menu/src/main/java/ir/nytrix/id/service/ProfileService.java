package ir.nytrix.id.service;

import ir.nytrix.id.NytrixIdPlugin;
import ir.nytrix.id.model.PlayerProfile;
import ir.nytrix.id.model.StoredIdentity;
import ir.nytrix.id.storage.Storage;
import ir.nytrix.id.storage.StorageException;
import ir.nytrix.id.storage.StorageExecutor;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import java.util.Collection;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;
import java.util.logging.Level;
import java.util.regex.Pattern;

/**
 * Profile cache and persistence. Profiles of online players live in the cache; offline profiles are
 * loaded on demand for viewing and are never cached (so nothing leaks).
 */
public final class ProfileService {

    private static final Pattern NAME = Pattern.compile("^[A-Za-z0-9_.]{1,17}$");

    private final NytrixIdPlugin plugin;
    private final Storage storage;
    private final StorageExecutor io;
    private final Map<UUID, PlayerProfile> cache = new ConcurrentHashMap<>();

    public ProfileService(NytrixIdPlugin plugin, Storage storage, StorageExecutor io) {
        this.plugin = plugin;
        this.storage = storage;
        this.io = io;
    }

    public PlayerProfile get(UUID uuid) {
        return cache.get(uuid);
    }

    public Collection<PlayerProfile> cached() {
        return cache.values();
    }

    public PlayerProfile createDefault(UUID uuid, String name) {
        PlayerProfile profile = new PlayerProfile(uuid, name);
        var settings = plugin.settings();
        long now = System.currentTimeMillis();
        profile.setFirstJoin(now);
        profile.setLastSeen(now);
        profile.setColor(settings.defaultColor);
        profile.setSymbol(settings.defaultSymbol);
        profile.setVisibility(settings.defaultVisibility);
        profile.setGuiSounds(settings.defaultSounds);
        return profile;
    }

    /**
     * Called from AsyncPlayerPreLoginEvent, which already runs off the main thread, so blocking here is
     * fine and guarantees the profile is ready before the player joins.
     */
    public void loadOnPreLogin(UUID uuid, String name) {
        PlayerProfile profile;
        try {
            profile = storage.loadProfile(uuid).orElseGet(() -> createDefault(uuid, name));
        } catch (StorageException | RuntimeException ex) {
            plugin.getLogger().log(Level.SEVERE, "Could not load the profile of " + name
                    + ". A temporary profile is used and will NOT be saved.", ex);
            profile = createDefault(uuid, name);
            profile.setTransientProfile(true);
        }
        cache.put(uuid, profile);
    }

    /** Runs {@code then} on the main thread once the profile of an online player is available. */
    public void ensureLoaded(Player player, Consumer<PlayerProfile> then) {
        UUID uuid = player.getUniqueId();
        PlayerProfile existing = cache.get(uuid);
        if (existing != null) {
            then.accept(existing);
            return;
        }
        String name = player.getName();
        plugin.mainThread().await(io.submit(() -> storage.loadProfile(uuid)), loaded -> {
            if (!player.isOnline()) {
                return;
            }
            PlayerProfile created = loaded.orElseGet(() -> createDefault(uuid, name));
            PlayerProfile previous = cache.putIfAbsent(uuid, created);
            then.accept(previous != null ? previous : created);
        }, error -> {
            plugin.getLogger().log(Level.SEVERE, "Could not load the profile of " + name, error);
            if (!player.isOnline()) {
                return;
            }
            PlayerProfile fallback = createDefault(uuid, name);
            fallback.setTransientProfile(true);
            PlayerProfile previous = cache.putIfAbsent(uuid, fallback);
            then.accept(previous != null ? previous : fallback);
        });
    }

    // ------------------------------------------------------------------ saving

    /** Saves asynchronously. A deep copy is taken now so the storage thread never sees live data. */
    public void save(PlayerProfile profile) {
        if (profile.isTransientProfile()) {
            return;
        }
        profile.clearDirty();
        PlayerProfile snapshot = profile.copy();
        saveSnapshot(snapshot).whenComplete((ok, error) -> {
            if (error != null) {
                profile.markDirty(); // try again with the next autosave
                plugin.getLogger().log(Level.SEVERE, "Could not save the profile of " + profile.name(), error);
            }
        });
    }

    private CompletableFuture<Boolean> saveSnapshot(PlayerProfile snapshot) {
        return io.submit(() -> {
            storage.saveProfile(snapshot);
            return Boolean.TRUE;
        });
    }

    public void saveDirty() {
        for (PlayerProfile profile : cache.values()) {
            if (profile.isDirty()) {
                save(profile);
            }
        }
    }

    /** Final snapshot and removal when a player leaves. */
    public void handleQuit(Player player) {
        PlayerProfile profile = cache.remove(player.getUniqueId());
        if (profile == null) {
            return;
        }
        plugin.statistics().collect(player, profile);
        plugin.ranks().snapshot(player, profile);
        profile.setLastSeen(System.currentTimeMillis());
        if (profile.isTransientProfile()) {
            return;
        }
        profile.clearDirty();
        saveSnapshot(profile.copy()).whenComplete((ok, error) -> {
            if (error != null) {
                plugin.getLogger().log(Level.SEVERE, "Could not save the profile of " + profile.name(), error);
            }
        });
    }

    // ------------------------------------------------------------------ lookups

    /** Cached profile when the player is online, otherwise a one-off database read. */
    public CompletableFuture<Optional<PlayerProfile>> loadForView(UUID uuid) {
        PlayerProfile cached = cache.get(uuid);
        if (cached != null) {
            return CompletableFuture.completedFuture(Optional.of(cached));
        }
        return io.submit(() -> storage.loadProfile(uuid));
    }

    public static boolean isValidName(String name) {
        return name != null && NAME.matcher(name).matches();
    }

    /** Resolves a player name without ever calling a blocking Mojang lookup. */
    public void resolve(String name, Consumer<StoredIdentity> found, Runnable notFound) {
        if (!isValidName(name)) {
            notFound.run();
            return;
        }
        Player online = Bukkit.getPlayerExact(name);
        if (online != null) {
            found.accept(new StoredIdentity(online.getUniqueId(), online.getName()));
            return;
        }
        plugin.mainThread().await(io.submit(() -> storage.findByName(name)), result -> {
            if (result.isPresent()) {
                found.accept(result.get());
            } else {
                notFound.run();
            }
        }, error -> {
            plugin.getLogger().log(Level.WARNING, "Player lookup failed for " + name, error);
            notFound.run();
        });
    }

    // ------------------------------------------------------------------ shutdown

    /** Drains the storage queue, writes every cached profile synchronously and closes the database. */
    public void shutdown() {
        io.shutdownAndWait(15);
        for (PlayerProfile profile : cache.values()) {
            if (profile.isTransientProfile()) {
                continue;
            }
            try {
                storage.saveProfile(profile.copy());
            } catch (StorageException | RuntimeException ex) {
                plugin.getLogger().log(Level.SEVERE, "Could not save the profile of " + profile.name() + " on shutdown", ex);
            }
        }
        cache.clear();
        storage.close();
    }
}
