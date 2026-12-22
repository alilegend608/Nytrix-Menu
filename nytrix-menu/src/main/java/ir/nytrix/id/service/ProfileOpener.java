package ir.nytrix.id.service;

import ir.nytrix.id.NytrixIdPlugin;
import ir.nytrix.id.gui.MainMenu;
import ir.nytrix.id.gui.Menu;
import ir.nytrix.id.gui.ProfileMenu;
import ir.nytrix.id.model.PlayerProfile;
import org.bukkit.entity.Player;

import java.util.UUID;
import java.util.logging.Level;

/** Entry point for opening profiles from commands, the open item and the Fabric bridge. */
public final class ProfileOpener {

    private final NytrixIdPlugin plugin;

    public ProfileOpener(NytrixIdPlugin plugin) {
        this.plugin = plugin;
    }

    public void openOwn(Player viewer) {
        if (!viewer.hasPermission("nytrixid.use")) {
            plugin.messages().send(viewer, "no-permission");
            return;
        }
        PlayerProfile profile = plugin.profiles().get(viewer.getUniqueId());
        if (profile == null) {
            plugin.messages().send(viewer, "profile-loading");
            return;
        }
        plugin.statistics().collect(viewer, profile);
        plugin.achievements().evaluate(viewer, profile);
        new MainMenu(plugin, viewer, profile).open();
    }

    /** Opens another player's profile after loading it and checking permission and privacy. */
    public void openOther(Player viewer, UUID target, Menu parent) {
        if (target.equals(viewer.getUniqueId())) {
            openOwn(viewer);
            return;
        }
        if (!viewer.hasPermission("nytrixid.view")) {
            plugin.messages().send(viewer, "no-permission");
            return;
        }
        PlayerProfile cached = plugin.profiles().get(target);
        if (cached != null) {
            show(viewer, cached, parent);
            return;
        }
        plugin.mainThread().await(plugin.profiles().loadForView(target), loaded -> {
            if (!viewer.isOnline()) {
                return;
            }
            if (loaded.isPresent()) {
                show(viewer, loaded.get(), parent);
            } else {
                plugin.messages().send(viewer, "player-not-found");
            }
        }, error -> {
            plugin.getLogger().log(Level.WARNING, "Could not load profile " + target, error);
            plugin.messages().send(viewer, "internal-error");
        });
    }

    public void openByName(Player viewer, String name) {
        if (name.equalsIgnoreCase(viewer.getName())) {
            openOwn(viewer);
            return;
        }
        plugin.profiles().resolve(name,
                identity -> {
                    if (viewer.isOnline()) {
                        openOther(viewer, identity.uuid(), null);
                    }
                },
                () -> {
                    if (viewer.isOnline()) {
                        plugin.messages().send(viewer, "player-not-found");
                    }
                });
    }

    private void show(Player viewer, PlayerProfile target, Menu parent) {
        if (!plugin.access().canView(viewer, target)) {
            plugin.messages().send(viewer, "profile-private");
            return;
        }
        new ProfileMenu(plugin, viewer, target, parent).open();
    }
}
