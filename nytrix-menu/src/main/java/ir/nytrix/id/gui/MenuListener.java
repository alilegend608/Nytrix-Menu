package ir.nytrix.id.gui;

import ir.nytrix.id.NytrixIdPlugin;
import ir.nytrix.id.util.Keys;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityPickupItemEvent;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.player.PlayerDropItemEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;

import java.util.EnumSet;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Click protection for every NYTRIX ID menu.
 *
 * <p>Every click and drag while a menu is the top inventory is cancelled. That single rule covers
 * shift-click from the player inventory, number keys, double-click "collect to cursor", drag, creative
 * clicks and clicks outside the window. Only plain left/right (and shift) clicks inside the menu are
 * forwarded to the item's action.
 */
public final class MenuListener implements Listener {

    private static final Set<ClickType> ACTION_CLICKS =
            EnumSet.of(ClickType.LEFT, ClickType.RIGHT, ClickType.SHIFT_LEFT, ClickType.SHIFT_RIGHT);

    private final NytrixIdPlugin plugin;
    private final Map<UUID, Long> lastClick = new HashMap<>();

    public MenuListener(NytrixIdPlugin plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onClick(InventoryClickEvent event) {
        Inventory top = event.getView().getTopInventory();
        if (!(top.getHolder(false) instanceof Menu menu)) {
            return;
        }
        event.setCancelled(true);

        if (!(event.getWhoClicked() instanceof Player player) || !menu.isViewer(player)) {
            return;
        }
        if (!top.equals(event.getClickedInventory()) || !ACTION_CLICKS.contains(event.getClick())) {
            return;
        }
        long now = System.currentTimeMillis();
        Long last = lastClick.get(player.getUniqueId());
        if (last != null && now - last < plugin.settings().clickCooldownMs) {
            return;
        }
        lastClick.put(player.getUniqueId(), now);
        menu.handleClick(event.getSlot(), event.getClick());
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onDrag(InventoryDragEvent event) {
        if (event.getView().getTopInventory().getHolder(false) instanceof Menu) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onClose(InventoryCloseEvent event) {
        if (event.getInventory().getHolder(false) instanceof Menu && event.getPlayer() instanceof Player player) {
            sweep(player);
        }
    }

    @EventHandler
    public void onDrop(PlayerDropItemEvent event) {
        if (Keys.isGuiItem(event.getItemDrop().getItemStack())) {
            event.getItemDrop().remove();
        }
    }

    @EventHandler
    public void onPickup(EntityPickupItemEvent event) {
        if (Keys.isGuiItem(event.getItem().getItemStack())) {
            event.setCancelled(true);
            event.getItem().remove();
        }
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        lastClick.remove(event.getPlayer().getUniqueId());
        sweep(event.getPlayer());
    }

    /** Safety net: removes any menu item that somehow ended up in a player's inventory or cursor. */
    public static void sweep(Player player) {
        ItemStack[] contents = player.getInventory().getContents();
        boolean changed = false;
        for (int i = 0; i < contents.length; i++) {
            if (Keys.isGuiItem(contents[i])) {
                player.getInventory().setItem(i, null);
                changed = true;
            }
        }
        if (Keys.isGuiItem(player.getItemOnCursor())) {
            player.setItemOnCursor(null);
            changed = true;
        }
        if (changed) {
            player.updateInventory();
        }
    }
}
