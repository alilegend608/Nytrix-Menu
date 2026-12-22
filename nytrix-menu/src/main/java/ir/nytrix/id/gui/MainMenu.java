package ir.nytrix.id.gui;

import ir.nytrix.id.NytrixIdPlugin;
import ir.nytrix.id.config.Settings;
import ir.nytrix.id.model.PlayerProfile;
import org.bukkit.entity.Player;

import java.util.Map;

/** Hub menu of the viewer's own profile. */
public final class MainMenu extends Menu {

    private final PlayerProfile profile;

    public MainMenu(NytrixIdPlugin plugin, Player viewer, PlayerProfile profile) {
        super(plugin, viewer, null);
        this.profile = profile;
    }

    @Override
    protected String id() {
        return "main";
    }

    @Override
    protected void render() {
        Settings settings = plugin.settings();
        Map<String, String> ph = plugin.info().forProfile(profile, viewer);

        place("head", ph, builder -> builder.head(viewer),
                click -> new ProfileMenu(plugin, viewer, profile, this).open());
        if (settings.featStatistics) {
            place("statistics", ph, click -> new StatisticsMenu(plugin, viewer, profile, this).open());
        }
        if (settings.featAchievements) {
            place("achievements", ph, click -> new AchievementMenu(plugin, viewer, profile, this).open());
        }
        if (settings.featShowcase) {
            place("showcase", ph, click -> new ShowcaseMenu(plugin, viewer, profile, this).open());
        }
        if (settings.featFriends && viewer.hasPermission("nytrixid.friends")) {
            place("friends", ph, click -> new FriendsMenu(plugin, viewer, profile, this).open());
        }
        if (settings.featCustomization && viewer.hasPermission("nytrixid.customize")) {
            place("customization", ph, click -> new CustomizationMenu(plugin, viewer, profile, this).open());
        }
        place("settings", ph, click -> new SettingsMenu(plugin, viewer, profile, this).open());
        navButtons();
    }
}
