package ir.nytrix.id.gui;

import ir.nytrix.id.NytrixIdPlugin;
import ir.nytrix.id.config.ItemSpec;
import ir.nytrix.id.config.Settings;
import ir.nytrix.id.model.AchievementDefinition;
import ir.nytrix.id.model.PlayerProfile;
import ir.nytrix.id.service.ProfileAccess;
import ir.nytrix.id.util.Ph;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Overview of one profile: identity, rank, level, playtime, join date and showcase.
 * Used for the owner and for visitors; editing controls never appear here.
 */
public final class ProfileMenu extends Menu {

    private final PlayerProfile target;

    public ProfileMenu(NytrixIdPlugin plugin, Player viewer, PlayerProfile target, Menu parent) {
        super(plugin, viewer, parent);
        this.target = target;
    }

    @Override
    protected String id() {
        return "profile";
    }

    @Override
    protected Map<String, String> titlePlaceholders() {
        return Ph.of("name", target.name(), "player", target.name());
    }

    @Override
    protected void render() {
        boolean self = viewer.getUniqueId().equals(target.uuid());
        Settings settings = plugin.settings();
        ProfileAccess access = plugin.access();
        Map<String, String> ph = plugin.info().forProfile(target, viewer);

        place("head", ph, builder -> builder.head(owner(target.uuid())), null);
        place("rank", ph, null);
        place("level", ph, null);
        place("playtime", ph, null);
        place("joined", ph, null);
        place("status", ph, null);
        place("badge", ph, null);
        renderShowcase(ph);

        if (settings.featStatistics && access.canSeeStats(viewer, target)) {
            place("statistics", ph, click -> new StatisticsMenu(plugin, viewer, target, this).open());
        }
        if (self && settings.featAchievements) {
            place("achievements", ph, click -> new AchievementMenu(plugin, viewer, target, this).open());
        }
        if (settings.featShowcase && access.canSeeShowcase(viewer, target)) {
            place("showcase", ph, click -> new ShowcaseMenu(plugin, viewer, target, this).open());
        }
        if (!self && settings.featFriends && viewer.hasPermission("nytrixid.friends")) {
            if (plugin.profiles().get(viewer.getUniqueId()) != null
                    && plugin.profiles().get(viewer.getUniqueId()).friends().containsKey(target.uuid())) {
                place("friend-status", ph, null);
            } else {
                place("add-friend", ph, click -> plugin.friends().sendRequest(viewer, target.uuid(), target.name()));
            }
        }
        navButtons();
    }

    private void renderShowcase(Map<String, String> ph) {
        List<Integer> slots = slots("showcase-slots");
        int limit = Math.min(slots.size(), plugin.customization().showcaseLimit());
        boolean visible = plugin.settings().featShowcase && plugin.access().canSeeShowcase(viewer, target);

        List<AchievementDefinition> shown = new ArrayList<>();
        if (visible) {
            for (String achievementId : target.showcase()) {
                AchievementDefinition def = plugin.achievements().get(achievementId);
                if (def != null && target.isCompleted(def.id())) {
                    shown.add(def);
                }
            }
        }
        for (int i = 0; i < limit; i++) {
            int slot = slots.get(i);
            if (i < shown.size()) {
                AchievementDefinition def = shown.get(i);
                ItemSpec spec = plugin.menus().spec(id(), "showcase-entry");
                ItemStack item;
                if (spec != null) {
                    item = spec.builder(plugin.achievements().placeholders(target, def), def.icon()).glow(true).build();
                } else {
                    item = ItemBuilder.of(def.icon()).name(def.name()).glow(true).build();
                }
                set(slot, item, null);
            } else {
                ItemSpec spec = plugin.menus().spec(id(), visible ? "showcase-empty" : "showcase-hidden");
                if (spec != null) {
                    set(slot, spec.build(ph), null);
                }
            }
        }
    }
}
