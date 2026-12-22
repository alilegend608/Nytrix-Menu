package ir.nytrix.id.gui;

import ir.nytrix.id.NytrixIdPlugin;
import ir.nytrix.id.model.PlayerProfile;
import org.bukkit.entity.Player;

import java.util.Map;

/** Hub for profile color, symbol, badge, visibility and showcase. Owner only. */
public final class CustomizationMenu extends Menu {

    private final PlayerProfile profile;

    public CustomizationMenu(NytrixIdPlugin plugin, Player viewer, PlayerProfile profile, Menu parent) {
        super(plugin, viewer, parent);
        this.profile = profile;
    }

    @Override
    protected String id() {
        return "customization";
    }

    @Override
    protected void render() {
        Map<String, String> ph = plugin.info().forProfile(profile, viewer);
        place("preview", ph, builder -> builder.head(viewer), null);
        place("color", ph, click -> new OptionPickerMenu(plugin, viewer, profile, OptionPickerMenu.Type.COLOR, this).open());
        place("symbol", ph, click -> new OptionPickerMenu(plugin, viewer, profile, OptionPickerMenu.Type.SYMBOL, this).open());
        place("badge", ph, click -> new OptionPickerMenu(plugin, viewer, profile, OptionPickerMenu.Type.BADGE, this).open());
        place("visibility", ph, click -> {
            feedback(plugin.customization().setVisibility(viewer, profile, profile.visibility().next()));
            refresh();
        });
        if (plugin.settings().featShowcase) {
            place("showcase", ph, click -> new ShowcaseMenu(plugin, viewer, profile, this).open());
        }
        navButtons();
    }
}
