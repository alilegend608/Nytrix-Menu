package ir.nytrix.id.gui;

import ir.nytrix.id.NytrixIdPlugin;
import ir.nytrix.id.model.PlayerProfile;
import ir.nytrix.id.model.StatisticDefinition;
import ir.nytrix.id.util.Formats;
import ir.nytrix.id.util.Ph;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** Statistics that really exist for the profile, respecting the owner's privacy setting. */
public final class StatisticsMenu extends PaginatedMenu<StatisticDefinition> {

    private final PlayerProfile target;

    public StatisticsMenu(NytrixIdPlugin plugin, Player viewer, PlayerProfile target, Menu parent) {
        super(plugin, viewer, parent);
        this.target = target;
        Player online = Bukkit.getPlayer(target.uuid());
        if (online != null) {
            plugin.statistics().collect(online, target); // fresh values for online players
        }
    }

    @Override
    protected String id() {
        return "statistics";
    }

    @Override
    protected Map<String, String> titlePlaceholders() {
        return Ph.of("player", target.name(), "name", target.name());
    }

    @Override
    protected List<StatisticDefinition> entries() {
        if (!plugin.settings().featStatistics || !plugin.access().canSeeStats(viewer, target)) {
            return List.of();
        }
        return plugin.statistics().visibleFor(target);
    }

    @Override
    protected ItemStack renderEntry(StatisticDefinition def) {
        long raw = target.stat(def.key());
        Map<String, String> ph = Ph.of(
                "name", def.name(),
                "value", plugin.statistics().format(def, raw),
                "raw", Formats.number(raw));
        List<String> lore = new ArrayList<>();
        for (String line : def.lore()) {
            lore.add(Ph.apply(line, ph));
        }
        return ItemBuilder.of(def.icon()).name(def.name()).lore(lore).build();
    }

    @Override
    protected void onEntryClick(StatisticDefinition entry, ClickType click) {
        // Statistics are read-only.
    }
}
