package ir.nytrix.id.model;

import java.util.Locale;

/** Who may open a profile. */
public enum Visibility {
    PUBLIC,
    FRIENDS,
    PRIVATE;

    public Visibility next() {
        Visibility[] all = values();
        return all[(ordinal() + 1) % all.length];
    }

    public String key() {
        return name().toLowerCase(Locale.ROOT);
    }

    public static Visibility parse(String value, Visibility fallback) {
        if (value == null) {
            return fallback;
        }
        try {
            return valueOf(value.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException ex) {
            return fallback;
        }
    }
}
