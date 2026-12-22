package ir.nytrix.id.storage;

import ir.nytrix.id.model.AchievementProgress;
import ir.nytrix.id.model.FriendResult;
import ir.nytrix.id.model.PlayerProfile;
import ir.nytrix.id.model.SocialData;
import ir.nytrix.id.model.StoredIdentity;
import ir.nytrix.id.model.Visibility;

import java.io.File;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * SQLite implementation. One connection guarded by the instance monitor: SQLite serialises writers
 * anyway, and a single connection keeps resource handling trivial. All statements are prepared.
 */
public final class SqliteStorage implements Storage {

    private static final int SCHEMA_VERSION = 1;

    private static final List<String> SCHEMA = List.of(
            "CREATE TABLE IF NOT EXISTS profiles ("
                    + "uuid TEXT PRIMARY KEY, name TEXT NOT NULL, name_lower TEXT NOT NULL,"
                    + "first_join INTEGER NOT NULL DEFAULT 0, last_seen INTEGER NOT NULL DEFAULT 0,"
                    + "color TEXT NOT NULL DEFAULT '', symbol TEXT NOT NULL DEFAULT '', badge TEXT,"
                    + "visibility TEXT NOT NULL DEFAULT 'PUBLIC',"
                    + "accept_requests INTEGER NOT NULL DEFAULT 1, show_stats INTEGER NOT NULL DEFAULT 1,"
                    + "show_showcase INTEGER NOT NULL DEFAULT 1, show_online INTEGER NOT NULL DEFAULT 1,"
                    + "gui_sounds INTEGER NOT NULL DEFAULT 1,"
                    + "rank_group TEXT NOT NULL DEFAULT '', rank_prefix TEXT NOT NULL DEFAULT '')",
            "CREATE INDEX IF NOT EXISTS idx_profiles_name ON profiles(name_lower)",
            "CREATE TABLE IF NOT EXISTS stats ("
                    + "uuid TEXT NOT NULL, stat_key TEXT NOT NULL, value INTEGER NOT NULL,"
                    + "PRIMARY KEY (uuid, stat_key))",
            "CREATE TABLE IF NOT EXISTS achievements ("
                    + "uuid TEXT NOT NULL, achievement_id TEXT NOT NULL, progress INTEGER NOT NULL DEFAULT 0,"
                    + "completed_at INTEGER NOT NULL DEFAULT 0, PRIMARY KEY (uuid, achievement_id))",
            "CREATE TABLE IF NOT EXISTS showcase ("
                    + "uuid TEXT NOT NULL, slot INTEGER NOT NULL, achievement_id TEXT NOT NULL,"
                    + "PRIMARY KEY (uuid, slot))",
            "CREATE TABLE IF NOT EXISTS friends ("
                    + "uuid TEXT NOT NULL, friend_uuid TEXT NOT NULL, since INTEGER NOT NULL,"
                    + "PRIMARY KEY (uuid, friend_uuid))",
            "CREATE INDEX IF NOT EXISTS idx_friends_friend ON friends(friend_uuid)",
            "CREATE TABLE IF NOT EXISTS friend_requests ("
                    + "sender TEXT NOT NULL, receiver TEXT NOT NULL, created_at INTEGER NOT NULL,"
                    + "PRIMARY KEY (sender, receiver))",
            "CREATE INDEX IF NOT EXISTS idx_requests_receiver ON friend_requests(receiver)");

    private final File file;
    private final Logger logger;
    private Connection connection;

    public SqliteStorage(File file, Logger logger) {
        this.file = file;
        this.logger = logger;
    }

    @FunctionalInterface
    private interface SqlWork<T> {
        T run() throws SQLException;
    }

    // ------------------------------------------------------------------ lifecycle

    @Override
    public synchronized void init() throws StorageException {
        try {
            Class.forName("org.sqlite.JDBC");
            File parent = file.getParentFile();
            if (parent != null && !parent.exists() && !parent.mkdirs()) {
                throw new StorageException("Could not create database folder " + parent, null);
            }
            connection = DriverManager.getConnection("jdbc:sqlite:" + file.getAbsolutePath());
            try (Statement st = connection.createStatement()) {
                st.execute("PRAGMA journal_mode=WAL");
                st.execute("PRAGMA synchronous=NORMAL");
                st.execute("PRAGMA busy_timeout=5000");
                for (String ddl : SCHEMA) {
                    st.execute(ddl);
                }
                st.execute("PRAGMA user_version=" + SCHEMA_VERSION);
            }
        } catch (ClassNotFoundException | SQLException ex) {
            throw new StorageException("Could not open the SQLite database", ex);
        }
    }

    @Override
    public synchronized void close() {
        if (connection == null) {
            return;
        }
        try {
            connection.close();
        } catch (SQLException ex) {
            logger.log(Level.WARNING, "Error while closing the database", ex);
        } finally {
            connection = null;
        }
    }

    private void ensureOpen() throws StorageException {
        if (connection == null) {
            throw new StorageException("The database is closed", null);
        }
    }

    private <T> T transaction(SqlWork<T> work) throws StorageException {
        ensureOpen();
        try {
            boolean previous = connection.getAutoCommit();
            connection.setAutoCommit(false);
            try {
                T result = work.run();
                connection.commit();
                return result;
            } catch (SQLException | RuntimeException ex) {
                connection.rollback();
                throw ex;
            } finally {
                connection.setAutoCommit(previous);
            }
        } catch (SQLException ex) {
            throw new StorageException("Database transaction failed", ex);
        }
    }

    // ------------------------------------------------------------------ profiles

    @Override
    public synchronized Optional<PlayerProfile> loadProfile(UUID uuid) throws StorageException {
        ensureOpen();
        String id = uuid.toString();
        try {
            PlayerProfile profile;
            String sql = "SELECT name, first_join, last_seen, color, symbol, badge, visibility, accept_requests,"
                    + " show_stats, show_showcase, show_online, gui_sounds, rank_group, rank_prefix"
                    + " FROM profiles WHERE uuid = ?";
            try (PreparedStatement ps = connection.prepareStatement(sql)) {
                ps.setString(1, id);
                try (ResultSet rs = ps.executeQuery()) {
                    if (!rs.next()) {
                        return Optional.empty();
                    }
                    profile = new PlayerProfile(uuid, rs.getString("name"));
                    profile.setFirstJoin(rs.getLong("first_join"));
                    profile.setLastSeen(rs.getLong("last_seen"));
                    profile.setColor(rs.getString("color"));
                    profile.setSymbol(rs.getString("symbol"));
                    profile.setBadge(rs.getString("badge"));
                    profile.setVisibility(Visibility.parse(rs.getString("visibility"), Visibility.PUBLIC));
                    profile.setAcceptRequests(rs.getInt("accept_requests") != 0);
                    profile.setShowStats(rs.getInt("show_stats") != 0);
                    profile.setShowShowcase(rs.getInt("show_showcase") != 0);
                    profile.setShowOnline(rs.getInt("show_online") != 0);
                    profile.setGuiSounds(rs.getInt("gui_sounds") != 0);
                    profile.setRank(rs.getString("rank_group"), rs.getString("rank_prefix"));
                }
            }

            try (PreparedStatement ps = connection.prepareStatement("SELECT stat_key, value FROM stats WHERE uuid = ?")) {
                ps.setString(1, id);
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        profile.setStat(rs.getString(1), rs.getLong(2));
                    }
                }
            }
            try (PreparedStatement ps = connection.prepareStatement(
                    "SELECT achievement_id, progress, completed_at FROM achievements WHERE uuid = ?")) {
                ps.setString(1, id);
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        profile.completeAchievement(rs.getString(1), rs.getLong(2), rs.getLong(3));
                    }
                }
            }
            List<String> showcase = new java.util.ArrayList<>();
            try (PreparedStatement ps = connection.prepareStatement(
                    "SELECT achievement_id FROM showcase WHERE uuid = ? ORDER BY slot")) {
                ps.setString(1, id);
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        showcase.add(rs.getString(1));
                    }
                }
            }
            profile.setShowcase(showcase);

            SocialData social = loadSocialInternal(id);
            profile.setSocial(social.friends(), social.incoming(), social.outgoing());
            profile.clearDirty();
            return Optional.of(profile);
        } catch (SQLException ex) {
            throw new StorageException("Could not load profile " + uuid, ex);
        }
    }

    @Override
    public synchronized void saveProfile(PlayerProfile profile) throws StorageException {
        String id = profile.uuid().toString();
        transaction(() -> {
            String upsert = "INSERT INTO profiles (uuid, name, name_lower, first_join, last_seen, color, symbol, badge,"
                    + " visibility, accept_requests, show_stats, show_showcase, show_online, gui_sounds, rank_group, rank_prefix)"
                    + " VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?)"
                    + " ON CONFLICT(uuid) DO UPDATE SET name=excluded.name, name_lower=excluded.name_lower,"
                    + " first_join=excluded.first_join, last_seen=excluded.last_seen, color=excluded.color,"
                    + " symbol=excluded.symbol, badge=excluded.badge, visibility=excluded.visibility,"
                    + " accept_requests=excluded.accept_requests, show_stats=excluded.show_stats,"
                    + " show_showcase=excluded.show_showcase, show_online=excluded.show_online,"
                    + " gui_sounds=excluded.gui_sounds, rank_group=excluded.rank_group, rank_prefix=excluded.rank_prefix";
            try (PreparedStatement ps = connection.prepareStatement(upsert)) {
                ps.setString(1, id);
                ps.setString(2, profile.name());
                ps.setString(3, profile.name().toLowerCase(Locale.ROOT));
                ps.setLong(4, profile.firstJoin());
                ps.setLong(5, profile.lastSeen());
                ps.setString(6, profile.color());
                ps.setString(7, profile.symbol());
                ps.setString(8, profile.badge());
                ps.setString(9, profile.visibility().name());
                ps.setInt(10, profile.acceptRequests() ? 1 : 0);
                ps.setInt(11, profile.showStats() ? 1 : 0);
                ps.setInt(12, profile.showShowcase() ? 1 : 0);
                ps.setInt(13, profile.showOnline() ? 1 : 0);
                ps.setInt(14, profile.guiSounds() ? 1 : 0);
                ps.setString(15, profile.group());
                ps.setString(16, profile.prefix());
                ps.executeUpdate();
            }

            execute("DELETE FROM stats WHERE uuid = ?", id);
            try (PreparedStatement ps = connection.prepareStatement(
                    "INSERT INTO stats (uuid, stat_key, value) VALUES (?,?,?)")) {
                for (Map.Entry<String, Long> entry : profile.stats().entrySet()) {
                    ps.setString(1, id);
                    ps.setString(2, entry.getKey());
                    ps.setLong(3, entry.getValue());
                    ps.addBatch();
                }
                ps.executeBatch();
            }

            execute("DELETE FROM achievements WHERE uuid = ?", id);
            try (PreparedStatement ps = connection.prepareStatement(
                    "INSERT INTO achievements (uuid, achievement_id, progress, completed_at) VALUES (?,?,?,?)")) {
                for (Map.Entry<String, AchievementProgress> entry : profile.achievements().entrySet()) {
                    ps.setString(1, id);
                    ps.setString(2, entry.getKey());
                    ps.setLong(3, entry.getValue().progress());
                    ps.setLong(4, entry.getValue().completedAt());
                    ps.addBatch();
                }
                ps.executeBatch();
            }

            execute("DELETE FROM showcase WHERE uuid = ?", id);
            try (PreparedStatement ps = connection.prepareStatement(
                    "INSERT INTO showcase (uuid, slot, achievement_id) VALUES (?,?,?)")) {
                int slot = 0;
                for (String achievementId : profile.showcase()) {
                    ps.setString(1, id);
                    ps.setInt(2, slot++);
                    ps.setString(3, achievementId);
                    ps.addBatch();
                }
                ps.executeBatch();
            }
            return null;
        });
    }

    @Override
    public synchronized Optional<StoredIdentity> findByName(String name) throws StorageException {
        ensureOpen();
        String sql = "SELECT uuid, name FROM profiles WHERE name_lower = ? ORDER BY last_seen DESC LIMIT 1";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setString(1, name.toLowerCase(Locale.ROOT));
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    UUID uuid = parseUuid(rs.getString(1));
                    if (uuid != null) {
                        return Optional.of(new StoredIdentity(uuid, rs.getString(2)));
                    }
                }
                return Optional.empty();
            }
        } catch (SQLException ex) {
            throw new StorageException("Could not look up player " + name, ex);
        }
    }

    // ------------------------------------------------------------------ social

    @Override
    public synchronized SocialData loadSocial(UUID uuid) throws StorageException {
        ensureOpen();
        try {
            return loadSocialInternal(uuid.toString());
        } catch (SQLException ex) {
            throw new StorageException("Could not load friends of " + uuid, ex);
        }
    }

    private SocialData loadSocialInternal(String id) throws SQLException {
        Map<UUID, String> friends = readNames(
                "SELECT f.friend_uuid, p.name FROM friends f LEFT JOIN profiles p ON p.uuid = f.friend_uuid WHERE f.uuid = ?", id);
        Map<UUID, String> incoming = readNames(
                "SELECT r.sender, p.name FROM friend_requests r LEFT JOIN profiles p ON p.uuid = r.sender WHERE r.receiver = ?", id);
        Map<UUID, String> outgoing = readNames(
                "SELECT r.receiver, p.name FROM friend_requests r LEFT JOIN profiles p ON p.uuid = r.receiver WHERE r.sender = ?", id);
        return new SocialData(friends, incoming, outgoing);
    }

    private Map<UUID, String> readNames(String sql, String id) throws SQLException {
        Map<UUID, String> result = new HashMap<>();
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setString(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    UUID uuid = parseUuid(rs.getString(1));
                    if (uuid != null) {
                        String name = rs.getString(2);
                        result.put(uuid, name == null ? "Unknown" : name);
                    }
                }
            }
        }
        return result;
    }

    @Override
    public synchronized FriendResult sendRequest(UUID from, UUID to, int maxFriends) throws StorageException {
        if (from.equals(to)) {
            return FriendResult.SELF;
        }
        String a = from.toString();
        String b = to.toString();
        return transaction(() -> {
            if (!exists("SELECT 1 FROM profiles WHERE uuid = ?", b)) {
                return FriendResult.UNKNOWN_PLAYER;
            }
            if (exists("SELECT 1 FROM friends WHERE uuid = ? AND friend_uuid = ?", a, b)) {
                return FriendResult.ALREADY_FRIENDS;
            }
            if (exists("SELECT 1 FROM friend_requests WHERE sender = ? AND receiver = ?", a, b)) {
                return FriendResult.DUPLICATE;
            }
            // The other player already asked us: treat our request as an acceptance.
            if (exists("SELECT 1 FROM friend_requests WHERE sender = ? AND receiver = ?", b, a)) {
                return acceptInternal(a, b, maxFriends);
            }
            if (!exists("SELECT 1 FROM profiles WHERE uuid = ? AND accept_requests = 1", b)) {
                return FriendResult.DISABLED;
            }
            if (count("SELECT COUNT(*) FROM friends WHERE uuid = ?", a) >= maxFriends) {
                return FriendResult.LIMIT_SELF;
            }
            if (count("SELECT COUNT(*) FROM friends WHERE uuid = ?", b) >= maxFriends) {
                return FriendResult.LIMIT_TARGET;
            }
            execute("INSERT INTO friend_requests (sender, receiver, created_at) VALUES (?,?,?)",
                    a, b, String.valueOf(System.currentTimeMillis()));
            return FriendResult.SENT;
        });
    }

    @Override
    public synchronized FriendResult acceptRequest(UUID receiver, UUID sender, int maxFriends) throws StorageException {
        String r = receiver.toString();
        String s = sender.toString();
        return transaction(() -> acceptInternal(r, s, maxFriends));
    }

    private FriendResult acceptInternal(String receiver, String sender, int maxFriends) throws SQLException {
        if (!exists("SELECT 1 FROM friend_requests WHERE sender = ? AND receiver = ?", sender, receiver)) {
            return FriendResult.NO_REQUEST;
        }
        if (exists("SELECT 1 FROM friends WHERE uuid = ? AND friend_uuid = ?", receiver, sender)) {
            execute("DELETE FROM friend_requests WHERE (sender = ? AND receiver = ?) OR (sender = ? AND receiver = ?)",
                    sender, receiver, receiver, sender);
            return FriendResult.ALREADY_FRIENDS;
        }
        if (count("SELECT COUNT(*) FROM friends WHERE uuid = ?", receiver) >= maxFriends) {
            return FriendResult.LIMIT_SELF;
        }
        if (count("SELECT COUNT(*) FROM friends WHERE uuid = ?", sender) >= maxFriends) {
            return FriendResult.LIMIT_TARGET;
        }
        execute("DELETE FROM friend_requests WHERE (sender = ? AND receiver = ?) OR (sender = ? AND receiver = ?)",
                sender, receiver, receiver, sender);
        String now = String.valueOf(System.currentTimeMillis());
        execute("INSERT OR IGNORE INTO friends (uuid, friend_uuid, since) VALUES (?,?,?)", receiver, sender, now);
        execute("INSERT OR IGNORE INTO friends (uuid, friend_uuid, since) VALUES (?,?,?)", sender, receiver, now);
        return FriendResult.ACCEPTED;
    }

    @Override
    public synchronized FriendResult removeRequest(UUID sender, UUID receiver) throws StorageException {
        String s = sender.toString();
        String r = receiver.toString();
        return transaction(() -> {
            if (!exists("SELECT 1 FROM friend_requests WHERE sender = ? AND receiver = ?", s, r)) {
                return FriendResult.NO_REQUEST;
            }
            execute("DELETE FROM friend_requests WHERE sender = ? AND receiver = ?", s, r);
            return FriendResult.REQUEST_REMOVED;
        });
    }

    @Override
    public synchronized FriendResult removeFriend(UUID a, UUID b) throws StorageException {
        String x = a.toString();
        String y = b.toString();
        return transaction(() -> {
            if (!exists("SELECT 1 FROM friends WHERE uuid = ? AND friend_uuid = ?", x, y)) {
                return FriendResult.NOT_FRIENDS;
            }
            execute("DELETE FROM friends WHERE (uuid = ? AND friend_uuid = ?) OR (uuid = ? AND friend_uuid = ?)",
                    x, y, y, x);
            return FriendResult.FRIEND_REMOVED;
        });
    }

    // ------------------------------------------------------------------ helpers

    private boolean exists(String sql, String... args) throws SQLException {
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            bind(ps, args);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    private int count(String sql, String arg) throws SQLException {
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setString(1, arg);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt(1) : 0;
            }
        }
    }

    private void execute(String sql, String... args) throws SQLException {
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            bind(ps, args);
            ps.executeUpdate();
        }
    }

    private static void bind(PreparedStatement ps, String... args) throws SQLException {
        for (int i = 0; i < args.length; i++) {
            ps.setString(i + 1, args[i]);
        }
    }

    private static UUID parseUuid(String value) {
        if (value == null) {
            return null;
        }
        try {
            return UUID.fromString(value);
        } catch (IllegalArgumentException ex) {
            return null;
        }
    }
}
