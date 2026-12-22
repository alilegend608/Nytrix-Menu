package ir.nytrix.id.command;

import ir.nytrix.id.NytrixIdPlugin;
import ir.nytrix.id.gui.FriendsMenu;
import ir.nytrix.id.model.AchievementDefinition;
import ir.nytrix.id.model.PlayerProfile;
import ir.nytrix.id.model.StatisticDefinition;
import ir.nytrix.id.service.ProfileService;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

/** /nytrixid (alias /profile). */
public final class NytrixIdCommand implements CommandExecutor, TabCompleter {

    private static final List<String> FRIEND_SUBS = List.of("add", "accept", "reject", "cancel", "remove", "list");
    private static final List<String> ADMIN_SUBS = List.of("stat", "grant", "revoke", "save");

    private final NytrixIdPlugin plugin;

    public NytrixIdCommand(NytrixIdPlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (args.length == 0) {
            if (!(sender instanceof Player player)) {
                plugin.messages().send(sender, "players-only");
                return true;
            }
            plugin.opener().openOwn(player);
            return true;
        }
        switch (args[0].toLowerCase(Locale.ROOT)) {
            case "reload" -> reload(sender);
            case "admin" -> admin(sender, args);
            case "friend", "friends" -> friend(sender, args);
            case "item" -> item(sender);
            case "help" -> plugin.messages().sendList(sender, "help");
            case "view" -> {
                if (args.length < 2) {
                    plugin.messages().sendList(sender, "help");
                } else {
                    view(sender, args[1]);
                }
            }
            default -> view(sender, args[0]);
        }
        return true;
    }

    // ------------------------------------------------------------------ sub commands

    private void view(CommandSender sender, String name) {
        if (!(sender instanceof Player player)) {
            plugin.messages().send(sender, "players-only");
            return;
        }
        if (!ProfileService.isValidName(name)) {
            plugin.messages().send(sender, "invalid-name");
            return;
        }
        plugin.opener().openByName(player, name);
    }

    private void reload(CommandSender sender) {
        if (!sender.hasPermission("nytrixid.reload")) {
            plugin.messages().send(sender, "no-permission");
            return;
        }
        try {
            plugin.reloadAll();
            plugin.messages().send(sender, "reloaded");
        } catch (RuntimeException ex) {
            plugin.getLogger().log(java.util.logging.Level.SEVERE, "Reload failed", ex);
            plugin.messages().send(sender, "reload-failed");
        }
    }

    private void item(CommandSender sender) {
        if (!(sender instanceof Player player)) {
            plugin.messages().send(sender, "players-only");
            return;
        }
        if (!player.hasPermission("nytrixid.use")) {
            plugin.messages().send(sender, "no-permission");
            return;
        }
        if (!plugin.settings().featOpenItem) {
            plugin.messages().send(sender, "open-item-disabled");
            return;
        }
        if (!plugin.openItem().give(player) && !plugin.openItem().has(player)) {
            player.getInventory().addItem(plugin.openItem().create());
        }
        plugin.messages().send(sender, "open-item-given");
    }

    private void friend(CommandSender sender, String[] args) {
        if (!(sender instanceof Player player)) {
            plugin.messages().send(sender, "players-only");
            return;
        }
        if (!plugin.settings().featFriends) {
            plugin.messages().send(sender, "feature-disabled");
            return;
        }
        if (!player.hasPermission("nytrixid.friends")) {
            plugin.messages().send(sender, "no-permission");
            return;
        }
        PlayerProfile profile = plugin.profiles().get(player.getUniqueId());
        if (profile == null) {
            plugin.messages().send(sender, "profile-loading");
            return;
        }
        if (args.length < 2) {
            plugin.messages().send(sender, "friend.usage");
            return;
        }
        String sub = args[1].toLowerCase(Locale.ROOT);
        if (sub.equals("list")) {
            new FriendsMenu(plugin, player, profile, null).open();
            return;
        }
        if (args.length < 3 || !FRIEND_SUBS.contains(sub)) {
            plugin.messages().send(sender, "friend.usage");
            return;
        }
        String name = args[2];
        switch (sub) {
            case "add" -> plugin.profiles().resolve(name,
                    identity -> {
                        if (player.isOnline()) {
                            plugin.friends().sendRequest(player, identity.uuid(), identity.name());
                        }
                    },
                    () -> {
                        if (player.isOnline()) {
                            plugin.messages().send(player, "player-not-found");
                        }
                    });
            case "accept" -> withKnown(player, profile.incoming(), name, (id, n) -> plugin.friends().accept(player, id, n));
            case "reject" -> withKnown(player, profile.incoming(), name, (id, n) -> plugin.friends().reject(player, id, n));
            case "cancel" -> withKnown(player, profile.outgoing(), name, (id, n) -> plugin.friends().cancel(player, id, n));
            case "remove" -> withKnown(player, profile.friends(), name, (id, n) -> plugin.friends().remove(player, id, n));
            default -> plugin.messages().send(sender, "friend.usage");
        }
    }

    private interface IdAction {
        void run(UUID id, String name);
    }

    /** Finds a name in an already loaded friend/request list (no database access needed). */
    private void withKnown(Player player, Map<UUID, String> source, String name, IdAction action) {
        for (Map.Entry<UUID, String> entry : source.entrySet()) {
            if (entry.getValue().equalsIgnoreCase(name)) {
                action.run(entry.getKey(), entry.getValue());
                return;
            }
        }
        plugin.messages().send(player, "friend.no-request");
    }

    // ------------------------------------------------------------------ admin

    private void admin(CommandSender sender, String[] args) {
        if (!sender.hasPermission("nytrixid.admin")) {
            plugin.messages().send(sender, "no-permission");
            return;
        }
        if (args.length < 2) {
            plugin.messages().send(sender, "admin.usage");
            return;
        }
        switch (args[1].toLowerCase(Locale.ROOT)) {
            case "stat" -> adminStat(sender, args);
            case "grant" -> adminAchievement(sender, args, true);
            case "revoke" -> adminAchievement(sender, args, false);
            case "save" -> {
                plugin.saveAllNow();
                plugin.messages().send(sender, "admin.saved");
            }
            default -> plugin.messages().send(sender, "admin.usage");
        }
    }

    /** /nytrixid admin stat <add|set> <player> <key> <value> */
    private void adminStat(CommandSender sender, String[] args) {
        if (args.length < 6) {
            plugin.messages().send(sender, "admin.usage");
            return;
        }
        String mode = args[2].toLowerCase(Locale.ROOT);
        if (!mode.equals("add") && !mode.equals("set")) {
            plugin.messages().send(sender, "admin.usage");
            return;
        }
        Player target = Bukkit.getPlayerExact(args[3]);
        PlayerProfile profile = target == null ? null : plugin.profiles().get(target.getUniqueId());
        if (target == null || profile == null) {
            plugin.messages().send(sender, "admin.not-online");
            return;
        }
        String key = args[4].toLowerCase(Locale.ROOT);
        if (!key.matches("[a-z0-9_]{1,32}")) {
            plugin.messages().send(sender, "admin.bad-key");
            return;
        }
        long value;
        try {
            value = Long.parseLong(args[5]);
        } catch (NumberFormatException ex) {
            plugin.messages().send(sender, "admin.bad-number");
            return;
        }
        if (value < 0 || value > 1_000_000_000_000L) {
            plugin.messages().send(sender, "admin.bad-number");
            return;
        }
        StatisticDefinition definition = plugin.statistics().get(key);
        if (definition != null && definition.source() == StatisticDefinition.Source.VANILLA) {
            plugin.messages().send(sender, "admin.stat-readonly");
            return;
        }
        if (mode.equals("add")) {
            profile.addStat(key, value);
        } else {
            profile.setStat(key, value);
        }
        plugin.achievements().evaluate(target, profile);
        plugin.profiles().save(profile);
        plugin.messages().send(sender, "admin.stat-updated",
                "key", key, "player", target.getName(), "value", String.valueOf(profile.stat(key)));
    }

    /** /nytrixid admin grant|revoke <player> <id> */
    private void adminAchievement(CommandSender sender, String[] args, boolean grant) {
        if (args.length < 4) {
            plugin.messages().send(sender, "admin.usage");
            return;
        }
        Player target = Bukkit.getPlayerExact(args[2]);
        PlayerProfile profile = target == null ? null : plugin.profiles().get(target.getUniqueId());
        if (target == null || profile == null) {
            plugin.messages().send(sender, "admin.not-online");
            return;
        }
        AchievementDefinition def = plugin.achievements().get(args[3]);
        if (def == null) {
            plugin.messages().send(sender, "admin.unknown-achievement");
            return;
        }
        if (grant) {
            plugin.achievements().complete(target, profile, def);
            plugin.messages().send(sender, "admin.granted", "id", def.id(), "player", target.getName());
        } else {
            plugin.achievements().revoke(profile, def.id());
            plugin.messages().send(sender, "admin.revoked", "id", def.id(), "player", target.getName());
        }
    }

    // ------------------------------------------------------------------ tab completion

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        List<String> options = new ArrayList<>();
        if (args.length == 1) {
            options.add("help");
            options.add("item");
            options.add("friend");
            if (sender.hasPermission("nytrixid.reload")) {
                options.add("reload");
            }
            if (sender.hasPermission("nytrixid.admin")) {
                options.add("admin");
            }
            addOnlineNames(options);
        } else if (args.length == 2) {
            switch (args[0].toLowerCase(Locale.ROOT)) {
                case "friend", "friends" -> options.addAll(FRIEND_SUBS);
                case "admin" -> {
                    if (sender.hasPermission("nytrixid.admin")) {
                        options.addAll(ADMIN_SUBS);
                    }
                }
                case "view" -> addOnlineNames(options);
                default -> {
                }
            }
        } else if (args.length == 3) {
            String first = args[0].toLowerCase(Locale.ROOT);
            String second = args[1].toLowerCase(Locale.ROOT);
            if ((first.equals("friend") || first.equals("friends")) && sender instanceof Player player) {
                PlayerProfile profile = plugin.profiles().get(player.getUniqueId());
                if (second.equals("add")) {
                    addOnlineNames(options);
                } else if (profile != null) {
                    switch (second) {
                        case "accept", "reject" -> options.addAll(profile.incoming().values());
                        case "cancel" -> options.addAll(profile.outgoing().values());
                        case "remove" -> options.addAll(profile.friends().values());
                        default -> {
                        }
                    }
                }
            } else if (first.equals("admin") && sender.hasPermission("nytrixid.admin")) {
                if (second.equals("stat")) {
                    options.add("add");
                    options.add("set");
                } else {
                    addOnlineNames(options);
                }
            }
        } else if (args.length == 4 && args[0].equalsIgnoreCase("admin") && sender.hasPermission("nytrixid.admin")) {
            String second = args[1].toLowerCase(Locale.ROOT);
            if (second.equals("stat")) {
                addOnlineNames(options);
            } else if (second.equals("grant") || second.equals("revoke")) {
                for (AchievementDefinition def : plugin.achievements().definitions()) {
                    options.add(def.id());
                }
            }
        } else if (args.length == 5 && args[0].equalsIgnoreCase("admin") && args[1].equalsIgnoreCase("stat")
                && sender.hasPermission("nytrixid.admin")) {
            for (StatisticDefinition def : plugin.statistics().definitions()) {
                options.add(def.key());
            }
        }

        String prefix = args[args.length - 1].toLowerCase(Locale.ROOT);
        options.removeIf(option -> !option.toLowerCase(Locale.ROOT).startsWith(prefix));
        return options;
    }

    private void addOnlineNames(List<String> options) {
        for (Player online : Bukkit.getOnlinePlayers()) {
            options.add(online.getName());
        }
    }
}
