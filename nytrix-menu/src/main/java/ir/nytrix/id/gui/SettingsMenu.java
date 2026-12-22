package ir.nytrix.id.gui;

import ir.nytrix.id.NytrixIdPlugin;
import ir.nytrix.id.model.PlayerProfile;
import ir.nytrix.id.service.CustomizationService.Setting;
import ir.nytrix.id.util.Ph;
import org.bukkit.entity.Player;

import java.util.Map;

/** Privacy settings and GUI preferences. Owner only. */
public final class SettingsMenu extends Menu {

    private final PlayerProfile profile;

    public SettingsMenu(NytrixIdPlugin plugin, Player viewer, PlayerProfile profile, Menu parent) {
        super(plugin, viewer, parent);
        this.profile = profile;
    }

    @Override
    protected String id() {
        return "settings";
    }

    @Override
    protected void render() {
        Map<String, String> ph = plugin.info().forProfile(profile, viewer);
        place("visibility", ph, click -> {
            feedback(plugin.customization().setVisibility(viewer, profile, profile.visibility().next()));
            refresh();
        });
        if (plugin.settings().featFriends) {
            toggle("friend-requests", profile.acceptRequests(), Setting.FRIEND_REQUESTS);
        }
        toggle("show-stats", profile.showStats(), Setting.SHOW_STATS);
        if (plugin.settings().featShowcase) {
            toggle("show-showcase", profile.showShowcase(), Setting.SHOW_SHOWCASE);
        }
        toggle("show-online", profile.showOnline(), Setting.SHOW_ONLINE);
        toggle("gui-sounds", profile.guiSounds(), Setting.GUI_SOUNDS);
        navButtons();
    }

    private void toggle(String key, boolean enabled, Setting setting) {
        Map<String, String> ph = Ph.of("state", plugin.messages().text(enabled ? "gui.enabled" : "gui.disabled"));
        place(key, ph, builder -> builder.glow(enabled), click -> {
            feedback(plugin.customization().toggle(viewer, profile, setting));
            refresh();
        });
    }
}
