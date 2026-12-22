package ir.nytrix.id.gui;

import ir.nytrix.id.NytrixIdPlugin;
import ir.nytrix.id.config.ItemSpec;
import ir.nytrix.id.model.PlayerProfile;
import ir.nytrix.id.util.Ph;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

/** Friends list, incoming requests and sent requests. Owner only. */
public final class FriendsMenu extends PaginatedMenu<FriendsMenu.Entry> {

    public enum Tab {
        FRIENDS,
        INCOMING,
        OUTGOING
    }

    public record Entry(UUID uuid, String name, boolean online) {
    }

    private final PlayerProfile profile;
    private Tab tab = Tab.FRIENDS;

    public FriendsMenu(NytrixIdPlugin plugin, Player viewer, PlayerProfile profile, Menu parent) {
        super(plugin, viewer, parent);
        this.profile = profile;
    }

    @Override
    protected String id() {
        return "friends";
    }

    private Map<UUID, String> source(Tab which) {
        return switch (which) {
            case FRIENDS -> profile.friends();
            case INCOMING -> profile.incoming();
            case OUTGOING -> profile.outgoing();
        };
    }

    /** A friend counts as online only if they are online and have not hidden their status. */
    private boolean isVisiblyOnline(UUID uuid) {
        if (Bukkit.getPlayer(uuid) == null) {
            return false;
        }
        PlayerProfile other = plugin.profiles().get(uuid);
        return other == null || other.showOnline();
    }

    @Override
    protected List<Entry> entries() {
        if (!plugin.settings().featFriends) {
            return List.of();
        }
        List<Entry> list = new ArrayList<>();
        for (Map.Entry<UUID, String> e : source(tab).entrySet()) {
            list.add(new Entry(e.getKey(), e.getValue(), tab == Tab.FRIENDS && isVisiblyOnline(e.getKey())));
        }
        list.sort(Comparator.comparing(Entry::online).reversed()
                .thenComparing(entry -> entry.name().toLowerCase(Locale.ROOT)));
        return list;
    }

    @Override
    protected ItemStack renderEntry(Entry entry) {
        String key = switch (tab) {
            case FRIENDS -> "entry-friend";
            case INCOMING -> "entry-incoming";
            case OUTGOING -> "entry-outgoing";
        };
        Map<String, String> ph = Ph.of(
                "name", entry.name(),
                "status", plugin.messages().text(entry.online() ? "gui.online" : "gui.offline"));
        ItemSpec spec = plugin.menus().spec(id(), key);
        if (spec == null) {
            return ItemBuilder.of(Material.PLAYER_HEAD).name("&f" + entry.name()).head(owner(entry.uuid())).build();
        }
        return spec.builder(ph).head(owner(entry.uuid())).build();
    }

    @Override
    protected void onEntryClick(Entry entry, ClickType click) {
        switch (tab) {
            case FRIENDS -> {
                if (click == ClickType.SHIFT_RIGHT) {
                    plugin.friends().remove(viewer, entry.uuid(), entry.name());
                } else if (click == ClickType.LEFT) {
                    plugin.opener().openOther(viewer, entry.uuid(), this);
                }
            }
            case INCOMING -> {
                if (click == ClickType.LEFT || click == ClickType.SHIFT_LEFT) {
                    plugin.friends().accept(viewer, entry.uuid(), entry.name());
                } else if (click == ClickType.RIGHT || click == ClickType.SHIFT_RIGHT) {
                    plugin.friends().reject(viewer, entry.uuid(), entry.name());
                }
            }
            case OUTGOING -> {
                if (click == ClickType.RIGHT || click == ClickType.SHIFT_RIGHT) {
                    plugin.friends().cancel(viewer, entry.uuid(), entry.name());
                }
            }
        }
    }

    @Override
    protected void renderExtras() {
        tabButton("tab-friends", Tab.FRIENDS);
        tabButton("tab-incoming", Tab.INCOMING);
        tabButton("tab-outgoing", Tab.OUTGOING);
    }

    private void tabButton(String key, Tab which) {
        Map<String, String> ph = Ph.of("count", String.valueOf(source(which).size()));
        place(key, ph, builder -> builder.glow(tab == which), click -> {
            tab = which;
            page = 0;
            refresh();
        });
    }
}
