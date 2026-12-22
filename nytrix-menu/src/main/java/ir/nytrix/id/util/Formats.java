package ir.nytrix.id.util;

import org.bukkit.Material;

import java.text.NumberFormat;
import java.util.Locale;

/** Small formatting helpers shared by menus and placeholders. */
public final class Formats {

    private Formats() {
    }

    public static String number(long value) {
        return NumberFormat.getIntegerInstance(Locale.US).format(value);
    }

    public static int percent(long value, long max) {
        if (max <= 0) {
            return 100;
        }
        long clamped = Math.max(0, Math.min(value, max));
        return (int) (clamped * 100L / max);
    }

    /** Progress bar built from legacy color codes, e.g. "&d▌▌▌&8▌▌". */
    public static String bar(long value, long max, int length, String filledColor, String emptyColor) {
        int filled = max <= 0 ? length : (int) Math.round((double) Math.max(0, Math.min(value, max)) / max * length);
        filled = Math.max(0, Math.min(length, filled));
        return filledColor + "▌".repeat(filled) + emptyColor + "▌".repeat(length - filled);
    }

    /** Distance stored in centimetres. */
    public static String distance(long centimetres) {
        if (centimetres >= 100_000L) {
            return String.format(Locale.US, "%.2f km", centimetres / 100_000.0);
        }
        return String.format(Locale.US, "%d m", centimetres / 100L);
    }

    /** Resolves a material name, falling back when it is unknown or not an item. */
    public static Material material(String name, Material fallback) {
        if (name == null || name.isBlank()) {
            return fallback;
        }
        Material material = Material.matchMaterial(name.trim());
        if (material == null || material.isAir() || !material.isItem()) {
            return fallback;
        }
        return material;
    }
}
