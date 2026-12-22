package ir.nytrix.id.service;

import org.bukkit.entity.Player;

/** Source of rank/group information. */
public interface RankProvider {

    RankInfo resolve(Player player);
}
