package ir.nytrix.id.gui;

import ir.nytrix.id.NytrixIdPlugin;
import ir.nytrix.id.config.ItemSpec;
import ir.nytrix.id.config.MenuConfig;
import ir.nytrix.id.model.PlayerProfile;
import ir.nytrix.id.service.ActionResult;
import ir.nytrix.id.util.Keys;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.UnaryOperator;
import java.util.logging.Level;

/**
 * Base class of every menu. A menu object holds its own state (page, tab, selected target) and keeps a
 * reference to its parent, so "Back" returns to the previous menu exactly as it was left.
 * All access happens on the main thread.
 */
public abstract class Menu implements InventoryHolder {

    protected final NytrixIdPlugin plugin;
    protected final Player viewer;
    protected final Menu parent;

    private Inventory inventory;
    private final Map<Integer, ClickHandler> handlers = new HashMap<>();

    protected Menu(NytrixIdPlugin plugin, Player viewer, Menu parent) {
        this.plugin = plugin;
        this.viewer = viewer;
        this.parent = parent;
    }

    /** Menu id used as the section name in menus.yml. */
    protected abstract String id();

    /** Draws the content. Called on open and on every refresh. */
    protected abstract void render();

    protected Map<String, String> titlePlaceholders() {
        return Map.of();
    }

    // ------------------------------------------------------------------ lifecycle

    public final void open() {
        MenuConfig config = plugin.menus();
        inventory = Bukkit.createInventory(this, config.rows(id()) * 9, config.title(id(), titlePlaceholders()));
        draw();
        viewer.openInventory(inventory);
    }

    /** Redraws in place if this menu is still the one the viewer has open. */
    public final void refresh() {
        if (inventory == null) {
            return;
        }
        if (viewer.getOpenInventory().getTopInventory().getHolder(false) != this) {
            return;
        }
        draw();
        viewer.updateInventory();
    }

    /** Refreshes whatever menu the player currently has open (after asynchronous data changes). */
    public static void refreshOpen(Player player) {
        if (player.getOpenInventory().getTopInventory().getHolder(false) instanceof Menu menu) {
            menu.refresh();
        }
    }

    private void draw() {
        inventory.clear();
        handlers.clear();
        render();

        MenuConfig config = plugin.menus();
        for (int slot : config.slots(id(), "accent-slots")) {
            if (slot >= 0 && slot < inventory.getSize() && inventory.getItem(slot) == null) {
                set(slot, config.styleItem("accent"), null);
            }
        }
        if (config.fillerEnabled(id())) {
            for (int slot = 0; slot < inventory.getSize(); slot++) {
                if (inventory.getItem(slot) == null) {
                    set(slot, config.styleItem("filler"), null);
                }
            }
        }
    }

    // ------------------------------------------------------------------ click handling

    public final boolean isViewer(Player player) {
        return viewer.getUniqueId().equals(player.getUniqueId());
    }

    public final void handleClick(int slot, ClickType type) {
        ClickHandler handler = handlers.get(slot);
        if (handler == null) {
            return;
        }
        PlayerProfile profile = plugin.profiles().get(viewer.getUniqueId());
        if (profile == null || profile.guiSounds()) {
            viewer.playSound(viewer.getLocation(), Sound.UI_BUTTON_CLICK, 0.5f, 1.4f);
        }
        try {
            handler.handle(type);
        } catch (RuntimeException ex) {
            plugin.getLogger().log(Level.SEVERE, "Error while handling a click in menu '" + id() + "'", ex);
            viewer.closeInventory();
        }
    }

    // ------------------------------------------------------------------ drawing helpers

    protected final void set(int slot, ItemStack item, ClickHandler handler) {
        if (slot < 0 || slot >= inventory.getSize()) {
            return;
        }
        // Mark every menu item so stray copies can always be recognised and removed.
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            meta.getPersistentDataContainer().set(Keys.guiItem(), PersistentDataType.BYTE, (byte) 1);
            item.setItemMeta(meta);
        }
        inventory.setItem(slot, item);
        if (handler != null) {
            handlers.put(slot, handler);
        } else {
            handlers.remove(slot);
        }
    }

    /** Places a configured item. The handler may be null for purely informational items. */
    protected final void place(String key, Map<String, String> placeholders, ClickHandler handler) {
        place(key, placeholders, UnaryOperator.identity(), handler);
    }

    protected final void place(String key, Map<String, String> placeholders,
                               UnaryOperator<ItemBuilder> decorator, ClickHandler handler) {
        ItemSpec spec = plugin.menus().spec(id(), key);
        if (spec == null) {
            return;
        }
        set(spec.slot(), decorator.apply(spec.builder(placeholders)).build(), handler);
    }

    /** Back (when a parent exists) and close buttons. */
    protected final void navButtons() {
        if (parent != null) {
            place("back", Map.of(), click -> parent.open());
        }
        place("close", Map.of(), click -> viewer.closeInventory());
    }

    protected final OfflinePlayer owner(UUID uuid) {
        Player online = Bukkit.getPlayer(uuid);
        return online != null ? online : Bukkit.getOfflinePlayer(uuid);
    }

    /** Only failures are reported in chat; successes are visible in the refreshed menu. */
    protected final void feedback(ActionResult result) {
        if (result != ActionResult.OK) {
            plugin.messages().send(viewer, result.messageKey());
        }
    }

    protected final List<Integer> slots(String key) {
        return plugin.menus().slots(id(), key);
    }

    @Override
    public Inventory getInventory() {
        return inventory;
    }
}
