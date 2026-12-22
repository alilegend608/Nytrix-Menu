package ir.nytrix.id;

import ir.nytrix.id.api.FabricBridge;
import ir.nytrix.id.api.NytrixIdApi;
import ir.nytrix.id.command.NytrixIdCommand;
import ir.nytrix.id.config.ConfigManager;
import ir.nytrix.id.config.MenuConfig;
import ir.nytrix.id.config.Messages;
import ir.nytrix.id.config.Settings;
import ir.nytrix.id.gui.Menu;
import ir.nytrix.id.gui.MenuListener;
import ir.nytrix.id.integration.PapiHook;
import ir.nytrix.id.listener.ConnectionListener;
import ir.nytrix.id.listener.OpenItemListener;
import ir.nytrix.id.listener.StatsListener;
import ir.nytrix.id.model.PlayerProfile;
import ir.nytrix.id.service.AchievementService;
import ir.nytrix.id.service.CosmeticRegistry;
import ir.nytrix.id.service.CustomizationService;
import ir.nytrix.id.service.FriendService;
import ir.nytrix.id.service.LevelService;
import ir.nytrix.id.service.OpenItemService;
import ir.nytrix.id.service.ProfileAccess;
import ir.nytrix.id.service.ProfileInfo;
import ir.nytrix.id.service.ProfileOpener;
import ir.nytrix.id.service.ProfileService;
import ir.nytrix.id.service.RankService;
import ir.nytrix.id.service.StatisticsService;
import ir.nytrix.id.storage.MainThread;
import ir.nytrix.id.storage.SqliteStorage;
import ir.nytrix.id.storage.Storage;
import ir.nytrix.id.storage.StorageException;
import ir.nytrix.id.storage.StorageExecutor;
import ir.nytrix.id.util.Keys;
import org.bukkit.Bukkit;
import org.bukkit.command.PluginCommand;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitTask;

import java.io.File;
import java.io.IOException;

/** NYTRIX ID - player identity and profile system. */
public final class NytrixIdPlugin extends JavaPlugin {

    private ConfigManager configs;
    private volatile Settings settings;
    private Messages messages;
    private MenuConfig menus;
    private MainThread mainThread;
    private StorageExecutor io;
    private Storage storage;
    private ProfileService profiles;
    private CosmeticRegistry cosmetics;
    private AchievementService achievements;
    private StatisticsService statistics;
    private RankService ranks;
    private LevelService levels;
    private ProfileAccess access;
    private ProfileInfo info;
    private CustomizationService customization;
    private FriendService friends;
    private ProfileOpener opener;
    private OpenItemService openItem;
    private FabricBridge fabric;
    private ConnectionListener connectionListener;

    private BukkitTask refreshTask;
    private BukkitTask autosaveTask;
    private boolean papiRegistered;

    @Override
    public void onEnable() {
        Keys.init(this);
        configs = new ConfigManager(this);
        configs.load();
        settings = Settings.load(configs.get("config.yml"), getLogger());

        messages = new Messages(this);
        menus = new MenuConfig(this);
        mainThread = new MainThread(this);

        cosmetics = new CosmeticRegistry(this);
        statistics = new StatisticsService(this);
        achievements = new AchievementService(this);
        ranks = new RankService(this);
        cosmetics.reload();
        statistics.reload();
        achievements.reload();
        ranks.reload();

        levels = new LevelService(this);
        access = new ProfileAccess();
        info = new ProfileInfo(this);
        customization = new CustomizationService(this);
        friends = new FriendService(this);
        opener = new ProfileOpener(this);
        openItem = new OpenItemService(this);
        fabric = new FabricBridge(this);

        storage = new SqliteStorage(resolveDatabaseFile(), getLogger());
        try {
            storage.init();
        } catch (StorageException ex) {
            getLogger().log(java.util.logging.Level.SEVERE, "Could not open the database, disabling NYTRIX ID.", ex);
            getServer().getPluginManager().disablePlugin(this);
            return;
        }
        io = new StorageExecutor(getLogger());
        profiles = new ProfileService(this, storage, io);

        connectionListener = new ConnectionListener(this);
        getServer().getPluginManager().registerEvents(connectionListener, this);
        getServer().getPluginManager().registerEvents(new MenuListener(this), this);
        getServer().getPluginManager().registerEvents(new OpenItemListener(this), this);
        getServer().getPluginManager().registerEvents(new StatsListener(this), this);

        PluginCommand command = getCommand("nytrixid");
        if (command != null) {
            NytrixIdCommand handler = new NytrixIdCommand(this);
            command.setExecutor(handler);
            command.setTabCompleter(handler);
        }

        if (settings.featFabric) {
            fabric.register();
        }
        registerPlaceholderApi();
        NytrixIdApi.init(this);
        startTasks();

        // Players already online (for example after a plugin reload) need their profile too.
        for (Player online : Bukkit.getOnlinePlayers()) {
            connectionListener.handleJoin(online);
        }
        getLogger().info("NYTRIX ID enabled.");
    }

    @Override
    public void onDisable() {
        stopTasks();
        NytrixIdApi.shutdown();
        closeAllMenus();
        if (fabric != null) {
            fabric.unregister();
        }
        if (papiRegistered) {
            try {
                PapiHook.unregister();
            } catch (Throwable ignored) {
                // PlaceholderAPI may already be gone during shutdown.
            }
            papiRegistered = false;
        }
        if (profiles != null) {
            for (Player online : Bukkit.getOnlinePlayers()) {
                PlayerProfile profile = profiles.get(online.getUniqueId());
                if (profile != null) {
                    statistics.collect(online, profile);
                    ranks.snapshot(online, profile);
                    profile.setLastSeen(System.currentTimeMillis());
                }
            }
            profiles.shutdown();
        } else if (storage != null) {
            storage.close();
        }
    }

    // ------------------------------------------------------------------ reload and tasks

    /** Re-reads every configuration file. Open menus are closed first so no stale layout survives. */
    public void reloadAll() {
        closeAllMenus();
        stopTasks();
        configs.load();
        settings = Settings.load(configs.get("config.yml"), getLogger());
        cosmetics.reload();
        statistics.reload();
        achievements.reload();
        ranks.reload();
        fabric.unregister();
        if (settings.featFabric) {
            fabric.register();
        }
        startTasks();
        getLogger().info("Configuration reloaded.");
    }

    private void startTasks() {
        long refreshTicks = settings.statsRefreshSeconds * 20L;
        long saveTicks = settings.autosaveSeconds * 20L;
        refreshTask = getServer().getScheduler().runTaskTimer(this, this::refreshOnline, refreshTicks, refreshTicks);
        autosaveTask = getServer().getScheduler().runTaskTimer(this, this::autosave, saveTicks, saveTicks);
    }

    private void stopTasks() {
        if (refreshTask != null) {
            refreshTask.cancel();
            refreshTask = null;
        }
        if (autosaveTask != null) {
            autosaveTask.cancel();
            autosaveTask = null;
        }
    }

    /** Refreshes statistics, rank snapshot and achievements of online players (main thread). */
    private void refreshOnline() {
        for (Player online : getServer().getOnlinePlayers()) {
            PlayerProfile profile = profiles.get(online.getUniqueId());
            if (profile == null) {
                continue;
            }
            statistics.collect(online, profile);
            ranks.snapshot(online, profile);
            achievements.evaluate(online, profile);
        }
    }

    private void autosave() {
        for (Player online : getServer().getOnlinePlayers()) {
            PlayerProfile profile = profiles.get(online.getUniqueId());
            if (profile != null && profile.isDirty()) {
                profiles.save(profile);
            }
        }
    }

    /** Forces a refresh and save of every online player (used by /nytrixid admin save). */
    public void saveAllNow() {
        refreshOnline();
        for (Player online : getServer().getOnlinePlayers()) {
            PlayerProfile profile = profiles.get(online.getUniqueId());
            if (profile != null) {
                profiles.save(profile);
            }
        }
    }

    private void closeAllMenus() {
        for (Player online : Bukkit.getOnlinePlayers()) {
            if (online.getOpenInventory().getTopInventory().getHolder(false) instanceof Menu) {
                online.closeInventory();
            }
        }
    }

    // ------------------------------------------------------------------ setup helpers

    /** Keeps the database file inside the plugin folder even if the configured path is odd. */
    private File resolveDatabaseFile() {
        File folder = getDataFolder();
        File fallback = new File(folder, "database/profiles.db");
        try {
            File candidate = new File(folder, settings.sqliteFile).getCanonicalFile();
            if (candidate.getPath().startsWith(folder.getCanonicalPath() + File.separator)) {
                return candidate;
            }
            getLogger().warning("storage.sqlite-file must stay inside the plugin folder, using the default path.");
        } catch (IOException ex) {
            getLogger().warning("Invalid storage.sqlite-file, using the default path: " + ex.getMessage());
        }
        return fallback;
    }

    private void registerPlaceholderApi() {
        if (!settings.featPlaceholderApi || !Bukkit.getPluginManager().isPluginEnabled("PlaceholderAPI")) {
            return;
        }
        try {
            PapiHook.register(this);
            papiRegistered = true;
            getLogger().info("PlaceholderAPI found: %nytrixid_...% placeholders registered.");
        } catch (Throwable ex) {
            getLogger().warning("Could not register PlaceholderAPI placeholders: " + ex.getMessage());
        }
    }

    // ------------------------------------------------------------------ accessors

    public ConfigManager configs() {
        return configs;
    }

    public Settings settings() {
        return settings;
    }

    public Messages messages() {
        return messages;
    }

    public MenuConfig menus() {
        return menus;
    }

    public MainThread mainThread() {
        return mainThread;
    }

    public StorageExecutor io() {
        return io;
    }

    public Storage storage() {
        return storage;
    }

    public ProfileService profiles() {
        return profiles;
    }

    public CosmeticRegistry cosmetics() {
        return cosmetics;
    }

    public AchievementService achievements() {
        return achievements;
    }

    public StatisticsService statistics() {
        return statistics;
    }

    public RankService ranks() {
        return ranks;
    }

    public LevelService levels() {
        return levels;
    }

    public ProfileAccess access() {
        return access;
    }

    public ProfileInfo info() {
        return info;
    }

    public CustomizationService customization() {
        return customization;
    }

    public FriendService friends() {
        return friends;
    }

    public ProfileOpener opener() {
        return opener;
    }

    public OpenItemService openItem() {
        return openItem;
    }

    public FabricBridge fabric() {
        return fabric;
    }
}
