package ir.nytrix.id.listener;

import ir.nytrix.id.NytrixIdPlugin;
import ir.nytrix.id.gui.MenuListener;
import ir.nytrix.id.model.PlayerProfile;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.AsyncPlayerPreLoginEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;

import java.util.UUID;

/** Loads profiles before the player joins and saves them when the player leaves. */
public final class ConnectionListener implements Listener {

    private final NytrixIdPlugin plugin;

    public ConnectionListener(NytrixIdPlugin plugin) {
        this.plugin = plugin;
    }

    /** Runs off the main thread; only the database and the profile cache are touched here. */
    @EventHandler(priority = EventPriority.MONITOR)
    public void onPreLogin(AsyncPlayerPreLoginEvent event) {
        if (event.getLoginResult() != AsyncPlayerPreLoginEvent.Result.ALLOWED) {
            return;
        }
        plugin.profiles().loadOnPreLogin(event.getUniqueId(), event.getName());
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        handleJoin(event.getPlayer());
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        Player player = event.getPlayer();
        plugin.profiles().handleQuit(player);
        plugin.fabric().forget(player.getUniqueId());
    }

    /** Also used for players who are already online when the plugin is enabled. */
    public void handleJoin(Player player) {
        plugin.profiles().ensureLoaded(player, profile -> afterLoad(player, profile));
    }

    private void afterLoad(Player player, PlayerProfile profile) {
        if (!player.isOnline()) {
            return;
        }
        long now = System.currentTimeMillis();
        profile.setName(player.getName());
        if (profile.firstJoin() <= 0) {
            profile.setFirstJoin(now);
        }
        profile.setLastSeen(now);
        plugin.statistics().collect(player, profile);
        plugin.ranks().snapshot(player, profile);
        plugin.achievements().evaluate(player, profile);

        MenuListener.sweep(player);
        if (plugin.settings().openItemGiveOnJoin) {
            plugin.openItem().give(player);
        }

        if (plugin.settings().featFriends) {
            if (!profile.incoming().isEmpty()) {
                plugin.messages().send(player, "friend.pending", "count", String.valueOf(profile.incoming().size()));
            }
            if (plugin.settings().notifyOnJoin && profile.showOnline()) {
                for (UUID friendId : profile.friends().keySet()) {
                    Player friend = Bukkit.getPlayer(friendId);
                    if (friend != null) {
                        plugin.messages().send(friend, "friend.joined", "player", player.getName());
                    }
                }
            }
        }
        plugin.profiles().save(profile);
    }
}
