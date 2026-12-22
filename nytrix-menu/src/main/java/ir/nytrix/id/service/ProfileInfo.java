package ir.nytrix.id.service;

import ir.nytrix.id.NytrixIdPlugin;
import ir.nytrix.id.model.BadgeOption;
import ir.nytrix.id.model.PlayerProfile;
import ir.nytrix.id.service.CosmeticRegistry.ColorOption;
import ir.nytrix.id.service.CosmeticRegistry.SymbolOption;
import ir.nytrix.id.util.Formats;
import ir.nytrix.id.util.Text;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import java.time.Instant;
import java.util.HashMap;
import java.util.Map;

/** Builds the placeholder map used by menu items. Applies the target's privacy settings. */
public final class ProfileInfo {

    private final NytrixIdPlugin plugin;

    public ProfileInfo(NytrixIdPlugin plugin) {
        this.plugin = plugin;
    }

    public String date(long epochMillis) {
        if (epochMillis <= 0) {
            return plugin.messages().text("gui.unknown");
        }
        return plugin.settings().dateFormatter.format(Instant.ofEpochMilli(epochMillis));
    }

    public Map<String, String> forProfile(PlayerProfile p, Player viewer) {
        ProfileAccess access = plugin.access();
        var messages = plugin.messages();
        boolean privileged = access.privileged(viewer, p);
        boolean stats = access.canSeeStats(viewer, p);
        boolean showcase = access.canSeeShowcase(viewer, p);
        boolean statusVisible = access.canSeeOnline(viewer, p);
        String hidden = messages.text("gui.hidden");

        Player live = Bukkit.getPlayer(p.uuid());
        ColorOption color = plugin.cosmetics().colorOrDefault(p.color());
        SymbolOption symbol = plugin.cosmetics().symbol(p.symbol());
        BadgeOption badge = plugin.achievements().badge(p.badge());
        String symbolText = symbol == null ? "" : symbol.symbol();

        Map<String, String> m = new HashMap<>();
        m.put("name", p.name());
        m.put("display_name", live != null ? Text.plain(live.displayName()) : p.name());
        m.put("symbol", symbolText.isEmpty() ? messages.text("gui.none") : symbolText);
        m.put("color", color.hex());
        m.put("color_name", color.name());
        m.put("colored_name", Text.hex(color.hex()) + (symbolText.isEmpty() ? "" : symbolText + " ") + p.name());
        m.put("rank", plugin.ranks().rank(p));
        m.put("group", plugin.ranks().group(p));

        LevelService levels = plugin.levels();
        m.put("level", String.valueOf(levels.level(p)));
        m.put("points", Formats.number(levels.points(p)));
        m.put("next_points", Formats.number(levels.pointsForNext(p)));

        m.put("playtime", stats ? plugin.statistics().formatDuration(p.stat("playtime")) : hidden);
        m.put("joined", date(p.firstJoin()));
        String onlineText = messages.text("gui.online");
        String offlineText = messages.text("gui.offline");
        m.put("status", !statusVisible ? hidden : (live != null ? onlineText : offlineText));
        m.put("last_seen", !statusVisible ? hidden : (live != null ? onlineText : date(p.lastSeen())));

        m.put("badge", badge == null ? messages.text("gui.none") : badge.symbol() + " " + badge.name());
        m.put("badge_symbol", badge == null ? "" : badge.symbol());
        m.put("friends", privileged ? String.valueOf(p.friends().size()) : hidden);
        m.put("requests", privileged ? String.valueOf(p.incoming().size()) : hidden);
        m.put("ach_done", showcase ? String.valueOf(p.completedCount()) : hidden);
        m.put("ach_total", String.valueOf(plugin.achievements().definitions().size()));
        m.put("visibility", messages.text("gui.visibility." + p.visibility().key()));
        for (String key : new String[] {"kills", "deaths", "wins", "losses"}) {
            m.put(key, stats ? Formats.number(p.stat(key)) : hidden);
        }
        return m;
    }
}
