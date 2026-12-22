package ir.nytrix.id.api;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import ir.nytrix.id.NytrixIdPlugin;
import ir.nytrix.id.model.PlayerProfile;
import ir.nytrix.id.model.Visibility;
import ir.nytrix.id.service.ActionResult;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.plugin.messaging.Messenger;
import org.bukkit.plugin.messaging.PluginMessageListener;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.logging.Level;

/**
 * Server side of the plugin-message protocol for the future Fabric client mod.
 *
 * <p>A Paper plugin cannot see key presses. The (not yet written) Fabric mod will detect the G key on the
 * client and send {@code request_profile} or {@code open_gui} over this channel. Everything here is
 * validated again on the server, rate limited, and uses the same services as the inventory GUI.
 * Frame format: {@code writeUTF(type)} followed by {@code writeUTF(jsonBody)}.
 */
public final class FabricBridge implements PluginMessageListener {

    public static final int PROTOCOL_VERSION = 1;

    private static final int MAX_INCOMING_BYTES = 4096;
    private static final int MAX_OUTGOING_BYTES = 30_000;
    private static final int MAX_MESSAGES_PER_SECOND = 10;
    private static final Gson GSON = new Gson();

    private final NytrixIdPlugin plugin;
    private final Map<UUID, long[]> rateWindows = new HashMap<>();
    private String channel;

    public FabricBridge(NytrixIdPlugin plugin) {
        this.plugin = plugin;
    }

    public void register() {
        if (channel != null) {
            return;
        }
        String name = plugin.settings().fabricChannel;
        Messenger messenger = Bukkit.getMessenger();
        try {
            messenger.registerIncomingPluginChannel(plugin, name, this);
            messenger.registerOutgoingPluginChannel(plugin, name);
            channel = name;
        } catch (IllegalArgumentException ex) {
            plugin.getLogger().warning("Fabric bridge disabled, invalid channel '" + name + "': " + ex.getMessage());
        }
    }

    public void unregister() {
        if (channel == null) {
            return;
        }
        Messenger messenger = Bukkit.getMessenger();
        messenger.unregisterIncomingPluginChannel(plugin, channel, this);
        messenger.unregisterOutgoingPluginChannel(plugin, channel);
        channel = null;
        rateWindows.clear();
    }

    public void forget(UUID uuid) {
        rateWindows.remove(uuid);
    }

    // ------------------------------------------------------------------ incoming

    @Override
    public void onPluginMessageReceived(String receivedChannel, Player player, byte[] message) {
        if (channel == null || !channel.equals(receivedChannel)) {
            return;
        }
        if (message.length == 0 || message.length > MAX_INCOMING_BYTES || !allow(player)) {
            return;
        }
        String type;
        String body;
        try (DataInputStream in = new DataInputStream(new ByteArrayInputStream(message))) {
            type = in.readUTF();
            body = in.available() > 0 ? in.readUTF() : "{}";
        } catch (IOException ex) {
            return;
        }
        JsonObject json;
        try {
            JsonElement element = JsonParser.parseString(body);
            if (!element.isJsonObject()) {
                return;
            }
            json = element.getAsJsonObject();
        } catch (JsonParseException ex) {
            return;
        }

        try {
            dispatch(player, type, json);
        } catch (RuntimeException ex) {
            plugin.getLogger().log(Level.WARNING, "Fabric bridge error for message '" + type + "'", ex);
            sendError(player, "internal_error");
        }
    }

    private void dispatch(Player player, String type, JsonObject json) {
        switch (type) {
            case "hello" -> {
                JsonObject hello = new JsonObject();
                hello.addProperty("protocol", PROTOCOL_VERSION);
                hello.addProperty("server", plugin.getDescription().getVersion());
                JsonArray features = new JsonArray();
                features.add("profile");
                features.add("customization");
                features.add("open_gui");
                hello.add("features", features);
                send(player, "hello", hello);
            }
            case "request_profile" -> requestProfile(player, string(json, "target"));
            case "request_options" -> withOwnProfile(player, profile ->
                    send(player, "options", ProfileJson.options(plugin, player, profile)));
            case "open_gui" -> openGui(player, string(json, "target"));
            case "set_color" -> apply(player, type, profile -> plugin.customization().setColor(player, profile, string(json, "id")));
            case "set_symbol" -> apply(player, type, profile -> plugin.customization().setSymbol(player, profile, string(json, "id")));
            case "set_badge" -> apply(player, type, profile -> plugin.customization().setBadge(player, profile, string(json, "id")));
            case "set_visibility" -> apply(player, type, profile ->
                    plugin.customization().setVisibility(player, profile, Visibility.parse(string(json, "value"), null)));
            case "set_showcase" -> apply(player, type, profile -> plugin.customization().setShowcase(player, profile, stringList(json, "ids")));
            default -> sendError(player, "unknown_type");
        }
    }

    private void requestProfile(Player player, String target) {
        if (isSelf(player, target)) {
            withOwnProfile(player, profile -> {
                plugin.statistics().collect(player, profile);
                sendProfile(player, profile);
            });
            return;
        }
        if (!player.hasPermission("nytrixid.view")) {
            sendError(player, "no_permission");
            return;
        }
        UUID uuid = parseUuid(target);
        if (uuid != null) {
            loadAndSend(player, uuid);
        } else {
            plugin.profiles().resolve(target, identity -> loadAndSend(player, identity.uuid()), () -> {
                if (player.isOnline()) {
                    sendError(player, "not_found");
                }
            });
        }
    }

    private void openGui(Player player, String target) {
        if (isSelf(player, target)) {
            plugin.opener().openOwn(player);
            return;
        }
        UUID uuid = parseUuid(target);
        if (uuid != null) {
            plugin.opener().openOther(player, uuid, null);
        } else {
            plugin.opener().openByName(player, target);
        }
    }

    private void loadAndSend(Player viewer, UUID uuid) {
        PlayerProfile cached = plugin.profiles().get(uuid);
        if (cached != null) {
            sendProfile(viewer, cached);
            return;
        }
        plugin.mainThread().await(plugin.profiles().loadForView(uuid), loaded -> {
            if (!viewer.isOnline()) {
                return;
            }
            if (loaded.isPresent()) {
                sendProfile(viewer, loaded.get());
            } else {
                sendError(viewer, "not_found");
            }
        }, error -> {
            plugin.getLogger().log(Level.WARNING, "Fabric bridge could not load " + uuid, error);
            if (viewer.isOnline()) {
                sendError(viewer, "internal_error");
            }
        });
    }

    private void withOwnProfile(Player player, java.util.function.Consumer<PlayerProfile> action) {
        PlayerProfile profile = plugin.profiles().get(player.getUniqueId());
        if (profile == null) {
            sendError(player, "loading");
            return;
        }
        action.accept(profile);
    }

    private void apply(Player player, String action, Function<PlayerProfile, ActionResult> operation) {
        withOwnProfile(player, profile -> {
            ActionResult result = operation.apply(profile);
            JsonObject json = new JsonObject();
            json.addProperty("action", action);
            json.addProperty("ok", result == ActionResult.OK);
            json.addProperty("code", result.code());
            send(player, "result", json);
            if (result == ActionResult.OK) {
                sendProfile(player, profile);
            }
        });
    }

    // ------------------------------------------------------------------ outgoing

    private void sendProfile(Player viewer, PlayerProfile profile) {
        if (!plugin.access().canView(viewer, profile)) {
            sendError(viewer, "private");
            return;
        }
        send(viewer, "profile", ProfileJson.build(plugin, viewer, profile));
    }

    private void sendError(Player player, String code) {
        JsonObject json = new JsonObject();
        json.addProperty("code", code);
        send(player, "error", json);
    }

    private void send(Player player, String type, JsonObject body) {
        if (channel == null || !player.isOnline()) {
            return;
        }
        try {
            ByteArrayOutputStream bytes = new ByteArrayOutputStream();
            try (DataOutputStream out = new DataOutputStream(bytes)) {
                out.writeUTF(type);
                out.writeUTF(GSON.toJson(body));
            }
            byte[] payload = bytes.toByteArray();
            if (payload.length > MAX_OUTGOING_BYTES) {
                plugin.getLogger().warning("Fabric bridge payload '" + type + "' is too large (" + payload.length + " bytes).");
                return;
            }
            player.sendPluginMessage(plugin, channel, payload);
        } catch (IOException | RuntimeException ex) {
            plugin.getLogger().log(Level.WARNING, "Could not send a Fabric bridge message", ex);
        }
    }

    // ------------------------------------------------------------------ helpers

    private boolean allow(Player player) {
        long now = System.currentTimeMillis();
        long[] window = rateWindows.computeIfAbsent(player.getUniqueId(), id -> new long[] {now, 0L});
        if (now - window[0] >= 1000L) {
            window[0] = now;
            window[1] = 0L;
        }
        window[1]++;
        return window[1] <= MAX_MESSAGES_PER_SECOND;
    }

    private static boolean isSelf(Player player, String target) {
        return target == null || target.isBlank()
                || target.equalsIgnoreCase(player.getName())
                || target.equalsIgnoreCase(player.getUniqueId().toString());
    }

    private static UUID parseUuid(String value) {
        if (value == null || value.length() != 36) {
            return null;
        }
        try {
            return UUID.fromString(value);
        } catch (IllegalArgumentException ex) {
            return null;
        }
    }

    /** Reads a short string field; returns null when missing, not a string or too long. */
    private static String string(JsonObject json, String key) {
        JsonElement element = json.get(key);
        if (element == null || !element.isJsonPrimitive() || !element.getAsJsonPrimitive().isString()) {
            return null;
        }
        String value = element.getAsString();
        return value.length() > 64 ? null : value;
    }

    private static List<String> stringList(JsonObject json, String key) {
        List<String> values = new ArrayList<>();
        JsonElement element = json.get(key);
        if (element == null || !element.isJsonArray()) {
            return values;
        }
        for (JsonElement item : element.getAsJsonArray()) {
            if (values.size() >= 32) {
                break;
            }
            if (item.isJsonPrimitive() && item.getAsJsonPrimitive().isString() && item.getAsString().length() <= 64) {
                values.add(item.getAsString());
            }
        }
        return values;
    }
}
