package ir.nytrix.id.gui;

import ir.nytrix.id.NytrixIdPlugin;
import ir.nytrix.id.config.ItemSpec;
import ir.nytrix.id.model.AchievementDefinition;
import ir.nytrix.id.model.PlayerProfile;
import ir.nytrix.id.util.Ph;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Owner mode: pick up to N completed achievements to pin and open the badge picker.
 * Visitor mode: read-only list of what the owner chose to show.
 */
public final class ShowcaseMenu extends PaginatedMenu<AchievementDefinition> {

    private final PlayerProfile target;
    private final boolean editable;

    public ShowcaseMenu(NytrixIdPlugin plugin, Player viewer, PlayerProfile target, Menu parent) {
        super(plugin, viewer, parent);
        this.target = target;
        this.editable = viewer.getUniqueId().equals(target.uuid())
                && plugin.settings().featCustomization
                && viewer.hasPermission("nytrixid.customize");
    }

    @Override
    protected String id() {
        return "showcase";
    }

    @Override
    protected Map<String, String> titlePlaceholders() {
        return Ph.of("player", target.name(), "name", target.name());
    }

    @Override
    protected List<AchievementDefinition> entries() {
        List<AchievementDefinition> result = new ArrayList<>();
        if (!plugin.settings().featShowcase) {
            return result;
        }
        if (editable) {
            for (AchievementDefinition def : plugin.achievements().definitions()) {
                if (target.isCompleted(def.id())) {
                    result.add(def);
                }
            }
        } else if (plugin.access().canSeeShowcase(viewer, target)) {
            for (String achievementId : target.showcase()) {
                AchievementDefinition def = plugin.achievements().get(achievementId);
                if (def != null && target.isCompleted(def.id())) {
                    result.add(def);
                }
            }
        }
        return result;
    }

    @Override
    protected ItemStack renderEntry(AchievementDefinition def) {
        boolean selected = target.showcase().contains(def.id());
        Map<String, String> ph = plugin.achievements().placeholders(target, def);
        ph.put("hint", editable ? plugin.messages().text("gui.click-toggle") : "");
        ItemSpec spec = plugin.menus().spec(id(), selected ? "entry-selected" : "entry");
        if (spec == null) {
            return ItemBuilder.of(def.icon()).name(def.name()).glow(selected).build();
        }
        return spec.builder(ph, def.icon()).glow(selected).build();
    }

    @Override
    protected void onEntryClick(AchievementDefinition entry, ClickType click) {
        if (!editable) {
            return;
        }
        feedback(plugin.customization().toggleShowcase(viewer, target, entry.id()));
        refresh();
    }

    @Override
    protected void renderExtras() {
        Map<String, String> ph = plugin.info().forProfile(target, viewer);
        ph.put("used", String.valueOf(target.showcase().size()));
        ph.put("max", String.valueOf(plugin.customization().showcaseLimit()));
        if (editable) {
            place("slots-info", ph, null);
            place("badges", ph, click -> new OptionPickerMenu(plugin, viewer, target, OptionPickerMenu.Type.BADGE, this).open());
        }
        place("badge-display", ph, null);
    }
}
