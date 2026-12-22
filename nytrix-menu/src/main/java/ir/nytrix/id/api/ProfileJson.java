package ir.nytrix.id.api;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import ir.nytrix.id.NytrixIdPlugin;
import ir.nytrix.id.model.AchievementDefinition;
import ir.nytrix.id.model.AchievementProgress;
import ir.nytrix.id.model.BadgeOption;
import ir.nytrix.id.model.PlayerProfile;
import ir.nytrix.id.service.CosmeticRegistry.ColorOption;
import ir.nytrix.id.service.CosmeticRegistry.SymbolOption;
import ir.nytrix.id.util.Text;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

/**
 * JSON view of a profile for the Fabric bridge. The same privacy rules as the GUI are applied:
 * hidden data is omitted from the output, never just flagged.
 */
public final class ProfileJson {

    private ProfileJson() {
    }

    public static JsonObject build(NytrixIdPlugin plugin, Player viewer, PlayerProfile p) {
        var access = plugin.access();
        boolean self = viewer.getUniqueId().equals(p.uuid());
        boolean privileged = access.privileged(viewer, p);
        boolean live = Bukkit.getPlayer(p.uuid()) != null;

        JsonObject o = new JsonObject();
        o.addProperty("uuid", p.uuid().toString());
        o.addProperty("name", p.name());
        o.addProperty("self", self);
        o.addProperty("editable", self && plugin.settings().featCustomization);
        o.addProperty("rank", Text.plain(plugin.ranks().rank(p)));
        o.addProperty("group", plugin.ranks().group(p));
        o.addProperty("level", plugin.levels().level(p));
        o.addProperty("joined", p.firstJoin());
        if (access.canSeeOnline(viewer, p)) {
            o.addProperty("online", live);
            o.addProperty("lastSeen", p.lastSeen());
        }

        ColorOption color = plugin.cosmetics().colorOrDefault(p.color());
        JsonObject colorJson = new JsonObject();
        colorJson.addProperty("id", color.id());
        colorJson.addProperty("name", color.name());
        colorJson.addProperty("hex", color.hex());
        o.add("color", colorJson);

        SymbolOption symbol = plugin.cosmetics().symbol(p.symbol());
        if (symbol != null) {
            JsonObject symbolJson = new JsonObject();
            symbolJson.addProperty("id", symbol.id());
            symbolJson.addProperty("symbol", symbol.symbol());
            o.add("symbol", symbolJson);
        }
        BadgeOption badge = plugin.achievements().badge(p.badge());
        if (badge != null) {
            o.add("badge", badgeJson(badge));
        }
        o.addProperty("visibility", p.visibility().name());

        if (plugin.settings().featStatistics && access.canSeeStats(viewer, p)) {
            JsonObject stats = new JsonObject();
            plugin.statistics().visibleFor(p).forEach(def -> stats.addProperty(def.key(), p.stat(def.key())));
            o.add("stats", stats);
            o.addProperty("playtimeSeconds", p.stat("playtime"));
        }

        if (plugin.settings().featShowcase && access.canSeeShowcase(viewer, p)) {
            JsonArray showcase = new JsonArray();
            for (String id : p.showcase()) {
                AchievementDefinition def = plugin.achievements().get(id);
                if (def != null && p.isCompleted(def.id())) {
                    showcase.add(achievementJson(plugin, p, def));
                }
            }
            o.add("showcase", showcase);
        }

        if (privileged) {
            o.addProperty("friendCount", p.friends().size());
            o.addProperty("pendingRequests", p.incoming().size());
            JsonObject settings = new JsonObject();
            settings.addProperty("acceptRequests", p.acceptRequests());
            settings.addProperty("showStats", p.showStats());
            settings.addProperty("showShowcase", p.showShowcase());
            settings.addProperty("showOnline", p.showOnline());
            o.add("settings", settings);
        }
        if (self && plugin.settings().featAchievements) {
            JsonArray all = new JsonArray();
            for (AchievementDefinition def : plugin.achievements().definitions()) {
                all.add(achievementJson(plugin, p, def));
            }
            o.add("achievements", all);
        }
        return o;
    }

    /** Everything the player may choose, with a flag telling whether it is currently unlocked. */
    public static JsonObject options(NytrixIdPlugin plugin, Player player, PlayerProfile profile) {
        JsonObject o = new JsonObject();
        JsonArray colors = new JsonArray();
        for (ColorOption color : plugin.cosmetics().colors()) {
            JsonObject c = new JsonObject();
            c.addProperty("id", color.id());
            c.addProperty("name", color.name());
            c.addProperty("hex", color.hex());
            c.addProperty("unlocked", plugin.cosmetics().hasAccess(player, color.permission()));
            colors.add(c);
        }
        o.add("colors", colors);

        JsonArray symbols = new JsonArray();
        for (SymbolOption symbol : plugin.cosmetics().symbols()) {
            JsonObject s = new JsonObject();
            s.addProperty("id", symbol.id());
            s.addProperty("name", symbol.name());
            s.addProperty("symbol", symbol.symbol());
            s.addProperty("unlocked", plugin.cosmetics().hasAccess(player, symbol.permission()));
            symbols.add(s);
        }
        o.add("symbols", symbols);

        JsonArray badges = new JsonArray();
        for (BadgeOption badge : plugin.achievements().badges()) {
            JsonObject b = badgeJson(badge);
            b.addProperty("unlocked", plugin.achievements().isBadgeUnlocked(player, profile, badge));
            badges.add(b);
        }
        o.add("badges", badges);

        JsonArray visibilities = new JsonArray();
        for (var visibility : ir.nytrix.id.model.Visibility.values()) {
            visibilities.add(visibility.name());
        }
        o.add("visibilities", visibilities);
        o.addProperty("showcaseLimit", plugin.customization().showcaseLimit());
        return o;
    }

    private static JsonObject badgeJson(BadgeOption badge) {
        JsonObject b = new JsonObject();
        b.addProperty("id", badge.id());
        b.addProperty("name", Text.plain(badge.name()));
        b.addProperty("symbol", badge.symbol());
        b.addProperty("description", badge.description());
        b.addProperty("icon", badge.icon().name());
        return b;
    }

    private static JsonObject achievementJson(NytrixIdPlugin plugin, PlayerProfile p, AchievementDefinition def) {
        JsonObject a = new JsonObject();
        a.addProperty("id", def.id());
        a.addProperty("name", Text.plain(def.name()));
        a.addProperty("description", Text.plain(def.description()));
        a.addProperty("icon", def.icon().name());
        a.addProperty("target", def.target());
        a.addProperty("progress", Math.min(def.target(), plugin.achievements().progress(p, def)));
        AchievementProgress stored = p.achievement(def.id());
        a.addProperty("completed", stored != null && stored.completed());
        if (stored != null && stored.completed()) {
            a.addProperty("completedAt", stored.completedAt());
        }
        return a;
    }
}
