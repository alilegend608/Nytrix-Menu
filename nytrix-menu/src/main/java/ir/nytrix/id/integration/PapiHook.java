package ir.nytrix.id.integration;

import ir.nytrix.id.NytrixIdPlugin;

/**
 * Isolates every reference to PlaceholderAPI. This class is only loaded when PlaceholderAPI is
 * installed, so the plugin runs fine without it.
 */
public final class PapiHook {

    private static NytrixExpansion expansion;

    private PapiHook() {
    }

    public static void register(NytrixIdPlugin plugin) {
        expansion = new NytrixExpansion(plugin);
        expansion.register();
    }

    public static void unregister() {
        if (expansion != null) {
            expansion.unregister();
            expansion = null;
        }
    }
}
