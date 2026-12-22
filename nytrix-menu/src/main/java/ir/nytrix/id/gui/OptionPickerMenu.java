package ir.nytrix.id.gui;

import ir.nytrix.id.NytrixIdPlugin;
import ir.nytrix.id.config.ItemSpec;
import ir.nytrix.id.model.BadgeOption;
import ir.nytrix.id.model.PlayerProfile;
import ir.nytrix.id.service.ActionResult;
import ir.nytrix.id.service.CosmeticRegistry.ColorOption;
import ir.nytrix.id.service.CosmeticRegistry.SymbolOption;
import ir.nytrix.id.util.Ph;
import ir.nytrix.id.util.Text;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** Paginated picker for profile color, symbol and badge. Every choice is validated server-side. */
public final class OptionPickerMenu extends PaginatedMenu<OptionPickerMenu.Option> {

    public enum Type {
        COLOR("picker-color"),
        SYMBOL("picker-symbol"),
        BADGE("picker-badge");

        private final String menuId;

        Type(String menuId) {
            this.menuId = menuId;
        }
    }

    /** One selectable entry. {@code name} may contain color codes. */
    public record Option(String id, String name, Material icon, boolean locked, boolean selected, String detail) {
    }

    private final PlayerProfile target;
    private final Type type;

    public OptionPickerMenu(NytrixIdPlugin plugin, Player viewer, PlayerProfile target, Type type, Menu parent) {
        super(plugin, viewer, parent);
        this.target = target;
        this.type = type;
    }

    @Override
    protected String id() {
        return type.menuId;
    }

    @Override
    protected List<Option> entries() {
        List<Option> list = new ArrayList<>();
        switch (type) {
            case COLOR -> {
                String current = plugin.cosmetics().colorOrDefault(target.color()).id();
                for (ColorOption color : plugin.cosmetics().colors()) {
                    String tint = Text.hex(color.hex());
                    list.add(new Option(color.id(), tint + color.name(), color.icon(),
                            !plugin.cosmetics().hasAccess(viewer, color.permission()),
                            color.id().equals(current), tint + "███████"));
                }
            }
            case SYMBOL -> {
                for (SymbolOption symbol : plugin.cosmetics().symbols()) {
                    list.add(new Option(symbol.id(), "&f" + symbol.symbol() + " " + symbol.name(), symbol.icon(),
                            !plugin.cosmetics().hasAccess(viewer, symbol.permission()),
                            symbol.id().equals(target.symbol()), symbol.symbol()));
                }
            }
            case BADGE -> {
                for (BadgeOption badge : plugin.achievements().badges()) {
                    list.add(new Option(badge.id(), badge.symbol() + " " + badge.name(), badge.icon(),
                            !plugin.achievements().isBadgeUnlocked(viewer, target, badge),
                            badge.id().equals(target.badge()), badge.description()));
                }
            }
        }
        return list;
    }

    @Override
    protected ItemStack renderEntry(Option option) {
        String stateKey = option.selected() ? "gui.state-selected" : option.locked() ? "gui.state-locked" : "gui.state-available";
        Map<String, String> ph = Ph.of(
                "name", option.name(),
                "detail", option.detail(),
                "state", plugin.messages().text(stateKey));
        ItemSpec spec = plugin.menus().spec(id(), "option");
        if (spec == null) {
            return ItemBuilder.of(option.icon()).name(option.name()).glow(option.selected()).build();
        }
        return spec.builder(ph, option.icon()).glow(option.selected()).build();
    }

    @Override
    protected void onEntryClick(Option option, ClickType click) {
        ActionResult result = switch (type) {
            case COLOR -> plugin.customization().setColor(viewer, target, option.id());
            case SYMBOL -> plugin.customization().setSymbol(viewer, target, option.id());
            case BADGE -> plugin.customization().setBadge(viewer, target, option.id());
        };
        feedback(result);
        refresh();
    }

    @Override
    protected void renderExtras() {
        if (type == Type.COLOR) {
            return; // a profile always has a color
        }
        place("clear", Map.of(), click -> {
            ActionResult result = type == Type.SYMBOL
                    ? plugin.customization().setSymbol(viewer, target, null)
                    : plugin.customization().setBadge(viewer, target, null);
            feedback(result);
            refresh();
        });
    }
}
