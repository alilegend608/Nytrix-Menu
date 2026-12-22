package ir.nytrix.id.service;

import ir.nytrix.id.NytrixIdPlugin;
import ir.nytrix.id.integration.LuckPermsRankProvider;
import ir.nytrix.id.model.PlayerProfile;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

/**
 * Rank and group resolution. Uses LuckPerms when installed and enabled; the result is stored in the
 * profile as a snapshot so offline profiles still show their last known rank.
 */
public final class RankService {

    private final NytrixIdPlugin plugin;
    private volatile RankProvider provider = player -> RankInfo.EMPTY;
    private volatile boolean luckPermsActive;

    public RankService(NytrixIdPlugin plugin) {
        this.plugin = plugin;
    }

    public void reload() {
        luckPermsActive = false;
        provider = player -> RankInfo.EMPTY;
        if (!plugin.settings().featLuckPerms || !Bukkit.getPluginManager().isPluginEnabled("LuckPerms")) {
            return;
        }
        try {
            provider = new LuckPermsRankProvider();
            luckPermsActive = true;
            plugin.getLogger().info("LuckPerms found: ranks and groups are read from it.");
        } catch (Throwable ex) { // LinkageError or IllegalStateException when the API is not ready
            plugin.getLogger().warning("LuckPerms is installed but its API is unavailable: " + ex.getMessage());
        }
    }

    public boolean isLuckPermsActive() {
        return luckPermsActive;
    }

    /** Copies the current rank of an online player into the profile. Main thread only. */
    public void snapshot(Player player, PlayerProfile profile) {
        RankInfo info = provider.resolve(player);
        profile.setRank(info.group(), info.prefix());
    }

    /** Display rank (legacy color codes) or the configured fallback. */
    public String rank(PlayerProfile profile) {
        String prefix = profile.prefix().replace('§', '&').trim();
        return prefix.isEmpty() ? plugin.settings().fallbackRank : prefix;
    }

    public String group(PlayerProfile profile) {
        return profile.group().isEmpty() ? plugin.settings().fallbackGroup : profile.group();
    }
}
