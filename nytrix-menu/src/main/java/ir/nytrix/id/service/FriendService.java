package ir.nytrix.id.service;

import ir.nytrix.id.NytrixIdPlugin;
import ir.nytrix.id.gui.Menu;
import ir.nytrix.id.model.FriendResult;
import ir.nytrix.id.model.PlayerProfile;
import ir.nytrix.id.storage.StorageExecutor.Task;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import java.util.UUID;
import java.util.logging.Level;

/**
 * Friend system. Rules are enforced inside a database transaction (see SqliteStorage) so duplicate
 * requests, limits and offline players are handled atomically; this class only reports and refreshes.
 */
public final class FriendService {

    private enum Action {
        SEND,
        ACCEPT,
        REJECT,
        CANCEL,
        REMOVE
    }

    private final NytrixIdPlugin plugin;

    public FriendService(NytrixIdPlugin plugin) {
        this.plugin = plugin;
    }

    private boolean allowed(Player player) {
        if (!plugin.settings().featFriends) {
            plugin.messages().send(player, "feature-disabled");
            return false;
        }
        if (!player.hasPermission("nytrixid.friends")) {
            plugin.messages().send(player, "no-permission");
            return false;
        }
        return true;
    }

    public void sendRequest(Player sender, UUID target, String targetName) {
        if (!allowed(sender)) {
            return;
        }
        UUID from = sender.getUniqueId();
        int max = plugin.settings().maxFriends;
        run(sender, target, targetName, Action.SEND, () -> plugin.storage().sendRequest(from, target, max));
    }

    public void accept(Player receiver, UUID sender, String senderName) {
        if (!allowed(receiver)) {
            return;
        }
        UUID me = receiver.getUniqueId();
        int max = plugin.settings().maxFriends;
        run(receiver, sender, senderName, Action.ACCEPT, () -> plugin.storage().acceptRequest(me, sender, max));
    }

    /** Rejects an incoming request. */
    public void reject(Player receiver, UUID sender, String senderName) {
        if (!allowed(receiver)) {
            return;
        }
        UUID me = receiver.getUniqueId();
        run(receiver, sender, senderName, Action.REJECT, () -> plugin.storage().removeRequest(sender, me));
    }

    /** Cancels an outgoing request. */
    public void cancel(Player sender, UUID receiver, String receiverName) {
        if (!allowed(sender)) {
            return;
        }
        UUID me = sender.getUniqueId();
        run(sender, receiver, receiverName, Action.CANCEL, () -> plugin.storage().removeRequest(me, receiver));
    }

    public void remove(Player player, UUID friend, String friendName) {
        if (!allowed(player)) {
            return;
        }
        UUID me = player.getUniqueId();
        run(player, friend, friendName, Action.REMOVE, () -> plugin.storage().removeFriend(me, friend));
    }

    private void run(Player actor, UUID other, String otherName, Action action, Task<FriendResult> task) {
        UUID actorId = actor.getUniqueId();
        plugin.mainThread().await(plugin.io().submit(task),
                result -> report(actorId, other, otherName, action, result),
                error -> {
                    plugin.getLogger().log(Level.SEVERE, "Friend action " + action + " failed", error);
                    Player online = Bukkit.getPlayer(actorId);
                    if (online != null) {
                        plugin.messages().send(online, "friend.error");
                    }
                });
    }

    private void report(UUID actorId, UUID otherId, String otherName, Action action, FriendResult result) {
        Player actor = Bukkit.getPlayer(actorId);
        Player other = Bukkit.getPlayer(otherId);
        var messages = plugin.messages();

        switch (result) {
            case SENT -> {
                messages.send(actor, "friend.request-sent", "player", otherName);
                if (actor != null) {
                    messages.send(other, "friend.request-received", "player", actor.getName());
                }
            }
            case ACCEPTED -> {
                messages.send(actor, "friend.now-friends", "player", otherName);
                if (actor != null) {
                    messages.send(other, "friend.now-friends", "player", actor.getName());
                }
            }
            case REQUEST_REMOVED -> {
                if (action == Action.REJECT) {
                    messages.send(actor, "friend.request-rejected", "player", otherName);
                    if (actor != null) {
                        messages.send(other, "friend.request-rejected-notify", "player", actor.getName());
                    }
                } else {
                    messages.send(actor, "friend.request-cancelled", "player", otherName);
                }
            }
            case FRIEND_REMOVED -> {
                messages.send(actor, "friend.friend-removed", "player", otherName);
                if (actor != null) {
                    messages.send(other, "friend.friend-removed-notify", "player", actor.getName());
                }
            }
            default -> messages.send(actor, "friend." + result.key(), "player", otherName);
        }
        refreshSocial(actorId);
        refreshSocial(otherId);
    }

    /** Reloads friends and requests of an online player from the database. */
    public void refreshSocial(UUID uuid) {
        PlayerProfile profile = plugin.profiles().get(uuid);
        if (profile == null) {
            return; // offline players have no cache; they load fresh data on join
        }
        plugin.mainThread().await(plugin.io().submit(() -> plugin.storage().loadSocial(uuid)), social -> {
            profile.setSocial(social.friends(), social.incoming(), social.outgoing());
            Player online = Bukkit.getPlayer(uuid);
            if (online != null) {
                plugin.achievements().evaluate(online, profile);
                Menu.refreshOpen(online);
            }
        }, error -> plugin.getLogger().log(Level.WARNING, "Could not refresh friends of " + uuid, error));
    }
}
