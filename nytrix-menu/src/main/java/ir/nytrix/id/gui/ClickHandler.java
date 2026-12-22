package ir.nytrix.id.gui;

import org.bukkit.event.inventory.ClickType;

/** Action executed when a menu item is clicked. */
@FunctionalInterface
public interface ClickHandler {

    void handle(ClickType type);
}
