package ir.nytrix.id.util;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;

import java.util.regex.Pattern;

/** Converts configuration strings ("&" codes and "&#rrggbb" colors) into Adventure components. */
public final class Text {

    private static final LegacyComponentSerializer LEGACY = LegacyComponentSerializer.builder()
            .character('&')
            .hexColors()
            .build();
    private static final PlainTextComponentSerializer PLAIN = PlainTextComponentSerializer.plainText();
    private static final Pattern HEX = Pattern.compile("^#[0-9a-fA-F]{6}$");

    private Text() {
    }

    /** Component with italics disabled so item names/lore do not render in italics by default. */
    public static Component component(String legacy) {
        Component parsed = LEGACY.deserialize(legacy == null ? "" : legacy.replace('§', '&'));
        return Component.empty().decoration(TextDecoration.ITALIC, false).append(parsed);
    }

    /** Plain text without any formatting. */
    public static String plain(String legacy) {
        return PLAIN.serialize(LEGACY.deserialize(legacy == null ? "" : legacy.replace('§', '&')));
    }

    public static String plain(Component component) {
        return PLAIN.serialize(component);
    }

    /** Returns the legacy color token for a "#rrggbb" value, e.g. "&#a855f7". White if invalid. */
    public static String hex(String hex) {
        if (hex == null || !HEX.matcher(hex).matches()) {
            return "&#ffffff";
        }
        return "&" + hex;
    }

    public static boolean isHex(String value) {
        return value != null && HEX.matcher(value).matches();
    }
}
