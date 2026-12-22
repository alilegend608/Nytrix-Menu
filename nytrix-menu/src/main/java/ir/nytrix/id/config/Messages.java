package ir.nytrix.id.config;

import ir.nytrix.id.NytrixIdPlugin;
import ir.nytrix.id.util.Ph;
import ir.nytrix.id.util.Text;
import net.kyori.adventure.text.Component;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.file.FileConfiguration;

import java.util.List;
import java.util.Map;

/** Access to messages.yml. */
public final class Messages {

    private final NytrixIdPlugin plugin;

    public Messages(NytrixIdPlugin plugin) {
        this.plugin = plugin;
    }

    private FileConfiguration file() {
        return plugin.configs().get("messages.yml");
    }

    /** Raw configured string (no prefix, placeholders not applied). */
    public String raw(String key) {
        return file().getString("messages." + key, "&cMissing message: " + key);
    }

    /** Text without prefix, with placeholders applied. Used inside GUI items. */
    public String text(String key) {
        return raw(key);
    }

    public String text(String key, Map<String, String> placeholders) {
        return Ph.apply(raw(key), placeholders);
    }

    public List<String> list(String key) {
        return file().getStringList("messages." + key);
    }

    /** Chat message with prefix. */
    public Component component(String key, Map<String, String> placeholders) {
        String prefix = file().getString("prefix", "");
        return Text.component(prefix + Ph.apply(raw(key), placeholders));
    }

    public void send(CommandSender receiver, String key, String... keyValues) {
        if (receiver == null || raw(key).isBlank()) {
            return;
        }
        receiver.sendMessage(component(key, Ph.of(keyValues)));
    }

    /** Sends every line of a list message without prefix. */
    public void sendList(CommandSender receiver, String key) {
        for (String line : list(key)) {
            receiver.sendMessage(Text.component(line));
        }
    }
}
