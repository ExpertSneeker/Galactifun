package io.github.addoncommunity.galactifun.api.items.spacesuit;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

/** Optional Bukkit service for powered equipment carried alongside a space suit. */
public interface AdditionalSpaceProtection {
    boolean suppliesOxygen(Player player);

    int resistance(Player player, SpaceSuitStat stat);

    static AdditionalSpaceProtection provider() {
        return Bukkit.getServicesManager().load(AdditionalSpaceProtection.class);
    }
}
