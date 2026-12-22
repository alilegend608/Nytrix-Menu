package ir.nytrix.id.integration;

import ir.nytrix.id.service.RankInfo;
import ir.nytrix.id.service.RankProvider;
import net.luckperms.api.LuckPerms;
import net.luckperms.api.LuckPermsProvider;
import net.luckperms.api.cacheddata.CachedMetaData;
import org.bukkit.entity.Player;

/**
 * Reads the primary group and prefix from LuckPerms. This class is only ever loaded when LuckPerms is
 * installed; every other class talks to it through {@link RankProvider}.
 */
public final class LuckPermsRankProvider implements RankProvider {

    private final LuckPerms api;

    public LuckPermsRankProvider() {
        this.api = LuckPermsProvider.get();
    }

    @Override
    public RankInfo resolve(Player player) {
        try {
            CachedMetaData meta = api.getPlayerAdapter(Player.class).getMetaData(player);
            String prefix = meta.getPrefix();
            String group = meta.getPrimaryGroup();
            return new RankInfo(group == null ? "" : group, prefix == null ? "" : prefix);
        } catch (RuntimeException ex) {
            return RankInfo.EMPTY;
        }
    }
}
