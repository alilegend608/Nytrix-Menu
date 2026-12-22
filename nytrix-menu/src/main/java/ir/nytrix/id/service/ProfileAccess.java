package ir.nytrix.id.service;

import ir.nytrix.id.model.PlayerProfile;
import org.bukkit.entity.Player;

/** Privacy rules: decides which parts of a profile a viewer may see. */
public final class ProfileAccess {

    public static final String ADMIN_PERMISSION = "nytrixid.admin";

    /** The owner and admins see everything. */
    public boolean privileged(Player viewer, PlayerProfile target) {
        return viewer.getUniqueId().equals(target.uuid()) || viewer.hasPermission(ADMIN_PERMISSION);
    }

    public boolean canView(Player viewer, PlayerProfile target) {
        if (privileged(viewer, target)) {
            return true;
        }
        return switch (target.visibility()) {
            case PUBLIC -> true;
            case FRIENDS -> target.friends().containsKey(viewer.getUniqueId());
            case PRIVATE -> false;
        };
    }

    public boolean canSeeStats(Player viewer, PlayerProfile target) {
        return privileged(viewer, target) || target.showStats();
    }

    public boolean canSeeShowcase(Player viewer, PlayerProfile target) {
        return privileged(viewer, target) || target.showShowcase();
    }

    public boolean canSeeOnline(Player viewer, PlayerProfile target) {
        return privileged(viewer, target) || target.showOnline();
    }
}
