package ir.nytrix.id.util;

import java.util.HashMap;
import java.util.Map;

/** Tiny placeholder helper: replaces {key} tokens in a string. */
public final class Ph {

    private Ph() {
    }

    /** Builds a mutable map from alternating key/value arguments. */
    public static Map<String, String> of(String... keyValues) {
        Map<String, String> map = new HashMap<>();
        for (int i = 0; i + 1 < keyValues.length; i += 2) {
            map.put(keyValues[i], keyValues[i + 1]);
        }
        return map;
    }

    public static String apply(String text, Map<String, String> placeholders) {
        if (text == null) {
            return "";
        }
        if (placeholders == null || placeholders.isEmpty()) {
            return text;
        }
        String result = text;
        for (Map.Entry<String, String> entry : placeholders.entrySet()) {
            String value = entry.getValue() == null ? "" : entry.getValue();
            result = result.replace("{" + entry.getKey() + "}", value);
        }
        return result;
    }
}
