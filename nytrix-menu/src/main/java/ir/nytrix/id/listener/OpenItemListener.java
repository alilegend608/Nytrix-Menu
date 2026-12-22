package ir.nytrix.id.listener;

import ir.nytrix.id.NytrixIdPlugin;
import ir.nytrix.id.gui.Menu;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.player.PlayerDropItemEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerRespawnEvent;
import org.bukkit.event.player.PlayerSwapHandItemsEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;

/** Opens the profile when the configured item is right-clicked and keeps the item in its slot. */
public final class OpenItemListener implements Listener {

    private final NytrixIdPlugin plugin;

    public OpenItemListener(NytrixIdPlugin plugin) {
        this.plugin = plugin;
    }

    private boolean isOpenItem(ItemStack item) {
        return plugin.openItem().isOpenItem(item);
    }

    private boolean locked() {
        return plugin.settings().featOpenItem && plugin.settings().openItemLock;
    }

    @EventHandler
    public void onInteract(PlayerInteractEvent event) {
        if (event.getHand() != EquipmentSlot.HAND) {
            return;
        }
        Action action = event.getAction();
        if (action != Action.RIGHT_CLICK_AIR && action != Action.RIGHT_CLICK_BLOCK) {
            return;
        }
        if (!isOpenItem(event.getItem())) {
            return;
        }
        event.setCancelled(true);
        if (plugin.settings().featOpenItem) {
            plugin.opener().openOwn(event.getPlayer());
        }
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onClick(InventoryClickEvent event) {
        if (!locked() || event.getView().getTopInventory().getHolder(false) instanceof Menu) {
            return; // menus are protected by MenuListener
        }
        if (isOpenItem(event.getCurrentItem()) || isOpenItem(event.getCursor())) {
            event.setCancelled(true);
            return;
        }
        if (event.getWhoClicked() instanceof Player player) {
            if (event.getHotbarButton() >= 0 && isOpenItem(player.getInventory().getItem(event.getHotbarButton()))) {
                event.setCancelled(true);
            } else if (event.getClick() == ClickType.SWAP_OFFHAND && isOpenItem(player.getInventory().getItemInOffHand())) {
                event.setCancelled(true);
            }
        }
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onDrag(InventoryDragEvent event) {
        if (locked() && isOpenItem(event.getOldCursor())) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onDrop(PlayerDropItemEvent event) {
        if (locked() && isOpenItem(event.getItemDrop().getItemStack())) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onSwap(PlayerSwapHandItemsEvent event) {
        if (locked() && (isOpenItem(event.getMainHandItem()) || isOpenItem(event.getOffHandItem()))) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onDeath(PlayerDeathEvent event) {
        event.getDrops().removeIf(this::isOpenItem);
    }

    @EventHandler
    public void onRespawn(PlayerRespawnEvent event) {
        if (!plugin.settings().openItemGiveOnJoin) {
            return;
        }
        Player player = event.getPlayer();
        Bukkit.getScheduler().runTask(plugin, () -> {
            if (player.isOnline()) {
                plugin.openItem().give(player);
            }
        });
    }
}
