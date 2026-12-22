package ir.nytrix.id.integration;

import ir.nytrix.id.NytrixIdPlugin;
import ir.nytrix.id.config.Settings;
import ir.nytrix.id.model.BadgeOption;
import ir.nytrix.id.model.PlayerProfile;
import ir.nytrix.id.service.CosmeticRegistry.SymbolOption;
import ir.nytrix.id.util.Text;
import me.clip.placeholderapi.expansion.PlaceholderExpansion;
import org.bukkit.OfflinePlayer;

import java.util.Locale;

/**
 * PlaceholderAPI expansion. It only reads cached data (PlaceholderAPI may call it from any thread) and
 * returns configurable fallbacks when a profile is not loaded.
 */
public final class NytrixExpansion extends PlaceholderExpansion {

    private final NytrixIdPlugin plugin;

    public NytrixExpansion(NytrixIdPlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public String getIdentifier() {
        return "nytrixid";
    }

    @Override
    public String getAuthor() {
        return "Nytrix";
    }

    @Override
    public String getVersion() {
        return plugin.getDescription().getVersion();
    }

    @Override
    public boolean persist() {
        return true;
    }

    @Override
    public String onRequest(OfflinePlayer player, String params) {
        Settings settings = plugin.settings();
        String key = params.toLowerCase(Locale.ROOT);
        PlayerProfile profile = player == null ? null : plugin.profiles().get(player.getUniqueId());

        switch (key) {
            case "level":
                return profile == null ? "1" : String.valueOf(plugin.levels().level(profile));
            case "playtime":
                return profile == null ? settings.fallbackText : plugin.statistics().formatDuration(profile.stat("playtime"));
            case "kills":
            case "deaths":
            case "wins":
            case "losses":
                return profile == null ? settings.fallbackNumber : String.valueOf(profile.stat(key));
            case "friends":
                return profile == null ? settings.fallbackNumber : String.valueOf(profile.friends().size());
            case "badge":
                return badge(profile, settings, false);
            case "badge_name":
                return badge(profile, settings, true);
            case "color":
                return profile == null ? plugin.cosmetics().colorOrDefault(settings.defaultColor).hex()
                        : plugin.cosmetics().colorOrDefault(profile.color()).hex();
            case "color_code":
                return Text.hex(profile == null ? plugin.cosmetics().colorOrDefault(settings.defaultColor).hex()
                        : plugin.cosmetics().colorOrDefault(profile.color()).hex());
            case "color_name":
                return profile == null ? settings.fallbackText : plugin.cosmetics().colorOrDefault(profile.color()).name();
            case "symbol":
                return symbol(profile, settings);
            default:
                return null; // unknown placeholder: PlaceholderAPI leaves it untouched
        }
    }

    private String badge(PlayerProfile profile, Settings settings, boolean name) {
        if (profile == null || profile.badge() == null) {
            return settings.noBadge;
        }
        BadgeOption badge = plugin.achievements().badge(profile.badge());
        if (badge == null) {
            return settings.noBadge;
        }
        return name ? Text.plain(badge.name()) : badge.symbol();
    }

    private String symbol(PlayerProfile profile, Settings settings) {
        if (profile == null) {
            return settings.fallbackText;
        }
        SymbolOption symbol = plugin.cosmetics().symbol(profile.symbol());
        return symbol == null ? settings.fallbackText : symbol.symbol();
    }
}
