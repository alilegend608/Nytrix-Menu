package ir.nytrix.id.service;

import ir.nytrix.id.NytrixIdPlugin;
import ir.nytrix.id.model.AchievementDefinition;
import ir.nytrix.id.model.BadgeOption;
import ir.nytrix.id.model.PlayerProfile;
import ir.nytrix.id.model.Visibility;
import ir.nytrix.id.service.CosmeticRegistry.ColorOption;
import ir.nytrix.id.service.CosmeticRegistry.SymbolOption;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * The single place where customization and settings are changed. Every selection is validated here,
 * on the server, whether it comes from the GUI or from the Fabric bridge.
 */
public final class CustomizationService {

    public enum Setting {
        FRIEND_REQUESTS,
        SHOW_STATS,
        SHOW_SHOWCASE,
        SHOW_ONLINE,
        GUI_SOUNDS
    }

    private final NytrixIdPlugin plugin;

    public CustomizationService(NytrixIdPlugin plugin) {
        this.plugin = plugin;
    }

    /** Returns a failure result, or null when the player may edit this profile. */
    private ActionResult guard(Player player, PlayerProfile profile, boolean customization) {
        if (!player.getUniqueId().equals(profile.uuid())) {
            return ActionResult.INVALID;
        }
        if (customization) {
            if (!plugin.settings().featCustomization) {
                return ActionResult.DISABLED;
            }
            if (!player.hasPermission("nytrixid.customize")) {
                return ActionResult.NO_PERMISSION;
            }
        } else if (!player.hasPermission("nytrixid.use")) {
            return ActionResult.NO_PERMISSION;
        }
        return null;
    }

    public ActionResult setColor(Player player, PlayerProfile profile, String id) {
        ActionResult denied = guard(player, profile, true);
        if (denied != null) {
            return denied;
        }
        ColorOption option = plugin.cosmetics().color(id);
        if (option == null) {
            return ActionResult.INVALID;
        }
        if (!plugin.cosmetics().hasAccess(player, option.permission())) {
            return ActionResult.LOCKED;
        }
        profile.setColor(option.id());
        plugin.profiles().save(profile);
        return ActionResult.OK;
    }

    /** A null or blank id removes the symbol. */
    public ActionResult setSymbol(Player player, PlayerProfile profile, String id) {
        ActionResult denied = guard(player, profile, true);
        if (denied != null) {
            return denied;
        }
        if (id == null || id.isBlank()) {
            profile.setSymbol("");
        } else {
            SymbolOption option = plugin.cosmetics().symbol(id);
            if (option == null) {
                return ActionResult.INVALID;
            }
            if (!plugin.cosmetics().hasAccess(player, option.permission())) {
                return ActionResult.LOCKED;
            }
            profile.setSymbol(option.id());
        }
        plugin.profiles().save(profile);
        return ActionResult.OK;
    }

    /** A null or blank id removes the badge. */
    public ActionResult setBadge(Player player, PlayerProfile profile, String id) {
        ActionResult denied = guard(player, profile, true);
        if (denied != null) {
            return denied;
        }
        if (id == null || id.isBlank()) {
            profile.setBadge(null);
        } else {
            BadgeOption badge = plugin.achievements().badge(id);
            if (badge == null) {
                return ActionResult.INVALID;
            }
            if (!plugin.achievements().isBadgeUnlocked(player, profile, badge)) {
                return ActionResult.LOCKED;
            }
            profile.setBadge(badge.id());
        }
        plugin.profiles().save(profile);
        return ActionResult.OK;
    }

    public ActionResult setVisibility(Player player, PlayerProfile profile, Visibility visibility) {
        ActionResult denied = guard(player, profile, false);
        if (denied != null) {
            return denied;
        }
        if (visibility == null) {
            return ActionResult.INVALID;
        }
        profile.setVisibility(visibility);
        plugin.profiles().save(profile);
        return ActionResult.OK;
    }

    /** Maximum number of pinned achievements: configured limit, capped by the available menu slots. */
    public int showcaseLimit() {
        int slots = plugin.menus().slots("profile", "showcase-slots").size();
        return Math.min(plugin.settings().showcaseMax, slots);
    }

    public ActionResult toggleShowcase(Player player, PlayerProfile profile, String achievementId) {
        ActionResult denied = guard(player, profile, true);
        if (denied != null) {
            return denied;
        }
        if (!plugin.settings().featShowcase) {
            return ActionResult.DISABLED;
        }
        AchievementDefinition def = plugin.achievements().get(achievementId);
        if (def == null || !profile.isCompleted(def.id())) {
            return ActionResult.INVALID;
        }
        List<String> selected = new ArrayList<>(profile.showcase());
        if (!selected.remove(def.id())) {
            if (selected.size() >= showcaseLimit()) {
                return ActionResult.LIMIT;
            }
            selected.add(def.id());
        }
        profile.setShowcase(selected);
        plugin.profiles().save(profile);
        return ActionResult.OK;
    }

    /** Replaces the whole showcase selection (used by the Fabric bridge). */
    public ActionResult setShowcase(Player player, PlayerProfile profile, List<String> ids) {
        ActionResult denied = guard(player, profile, true);
        if (denied != null) {
            return denied;
        }
        if (!plugin.settings().featShowcase) {
            return ActionResult.DISABLED;
        }
        Set<String> unique = new LinkedHashSet<>();
        for (String id : ids) {
            AchievementDefinition def = plugin.achievements().get(id == null ? null : id.toLowerCase(Locale.ROOT));
            if (def == null || !profile.isCompleted(def.id())) {
                return ActionResult.INVALID;
            }
            unique.add(def.id());
        }
        if (unique.size() > showcaseLimit()) {
            return ActionResult.LIMIT;
        }
        profile.setShowcase(new ArrayList<>(unique));
        plugin.profiles().save(profile);
        return ActionResult.OK;
    }

    public ActionResult toggle(Player player, PlayerProfile profile, Setting setting) {
        ActionResult denied = guard(player, profile, false);
        if (denied != null) {
            return denied;
        }
        switch (setting) {
            case FRIEND_REQUESTS -> profile.setAcceptRequests(!profile.acceptRequests());
            case SHOW_STATS -> profile.setShowStats(!profile.showStats());
            case SHOW_SHOWCASE -> profile.setShowShowcase(!profile.showShowcase());
            case SHOW_ONLINE -> profile.setShowOnline(!profile.showOnline());
            case GUI_SOUNDS -> profile.setGuiSounds(!profile.guiSounds());
        }
        plugin.profiles().save(profile);
        return ActionResult.OK;
    }
}
