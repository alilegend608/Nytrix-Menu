package ir.nytrix.id.gui;

import ir.nytrix.id.NytrixIdPlugin;
import ir.nytrix.id.config.ItemSpec;
import ir.nytrix.id.model.AchievementDefinition;
import ir.nytrix.id.model.PlayerProfile;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.inventory.ItemStack;

import java.util.List;
import java.util.Map;

/** All achievements with live progress. Only the owner can open this menu. */
public final class AchievementMenu extends PaginatedMenu<AchievementDefinition> {

    private final PlayerProfile target;

    public AchievementMenu(NytrixIdPlugin plugin, Player viewer, PlayerProfile target, Menu parent) {
        super(plugin, viewer, parent);
        this.target = target;
        plugin.achievements().evaluate(viewer, target);
    }

    @Override
    protected String id() {
        return "achievements";
    }

    @Override
    protected List<AchievementDefinition> entries() {
        if (!plugin.settings().featAchievements || !viewer.getUniqueId().equals(target.uuid())) {
            return List.of();
        }
        return plugin.achievements().definitions();
    }

    @Override
    protected ItemStack renderEntry(AchievementDefinition def) {
        boolean done = target.isCompleted(def.id());
        Map<String, String> ph = plugin.achievements().placeholders(target, def);
        ItemSpec spec = plugin.menus().spec(id(), done ? "entry-completed" : "entry-pending");
        if (spec == null) {
            return ItemBuilder.of(def.icon()).name(def.name()).glow(done).build();
        }
        return spec.builder(ph, def.icon()).glow(done).build();
    }

    @Override
    protected void onEntryClick(AchievementDefinition entry, ClickType click) {
        // Informational only; pinning happens in the Showcase menu.
    }
}
