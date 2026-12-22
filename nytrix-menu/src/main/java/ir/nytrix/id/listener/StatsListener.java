package ir.nytrix.id.listener;

import ir.nytrix.id.NytrixIdPlugin;
import ir.nytrix.id.model.PlayerProfile;
import org.bukkit.GameMode;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;

/** Counts the statistics that Minecraft itself does not provide in a usable form. */
public final class StatsListener implements Listener {

    public static final String BLOCKS_BROKEN = "blocks_broken";

    private final NytrixIdPlugin plugin;

    public StatsListener(NytrixIdPlugin plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onBlockBreak(BlockBreakEvent event) {
        if (event.getPlayer().getGameMode() == GameMode.CREATIVE) {
            return;
        }
        PlayerProfile profile = plugin.profiles().get(event.getPlayer().getUniqueId());
        if (profile != null) {
            profile.addStat(BLOCKS_BROKEN, 1);
        }
    }
}
