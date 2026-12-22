package ir.nytrix.id.gui;

import ir.nytrix.id.NytrixIdPlugin;
import ir.nytrix.id.util.Ph;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.inventory.ItemStack;

import java.util.List;
import java.util.Map;

/**
 * Menu that lists entries over several pages. Content slots, navigation items and the empty-state item
 * are all configured in menus.yml.
 */
public abstract class PaginatedMenu<T> extends Menu {

    protected int page;

    protected PaginatedMenu(NytrixIdPlugin plugin, Player viewer, Menu parent) {
        super(plugin, viewer, parent);
    }

    protected abstract List<T> entries();

    protected abstract ItemStack renderEntry(T entry);

    protected abstract void onEntryClick(T entry, ClickType click);

    /** Additional items (tabs, shortcuts). Default: none. */
    protected void renderExtras() {
    }

    @Override
    protected final void render() {
        List<Integer> slots = slots("content-slots");
        List<T> all = entries();
        int perPage = Math.max(1, slots.size());
        int pages = Math.max(1, (all.size() + perPage - 1) / perPage);
        page = Math.max(0, Math.min(page, pages - 1));

        int start = page * perPage;
        for (int i = 0; i < slots.size() && start + i < all.size(); i++) {
            T entry = all.get(start + i);
            set(slots.get(i), renderEntry(entry), click -> onEntryClick(entry, click));
        }

        Map<String, String> ph = Ph.of(
                "page", String.valueOf(page + 1),
                "pages", String.valueOf(pages),
                "total", String.valueOf(all.size()));
        if (all.isEmpty()) {
            place("empty", ph, null);
        }
        if (page > 0) {
            place("previous", ph, click -> {
                page--;
                refresh();
            });
        }
        if (page < pages - 1) {
            place("next", ph, click -> {
                page++;
                refresh();
            });
        }
        place("page-info", ph, null);
        renderExtras();
        navButtons();
    }
}
