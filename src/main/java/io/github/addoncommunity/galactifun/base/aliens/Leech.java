package io.github.addoncommunity.galactifun.base.aliens;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

import javax.annotation.Nonnull;

import org.bukkit.ChatColor;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.entity.Silverfish;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.persistence.PersistentDataContainer;

import io.github.addoncommunity.galactifun.Galactifun;
import io.github.addoncommunity.galactifun.api.aliens.Alien;
import io.github.mooy1.infinitylib.common.Events;
import io.github.mooy1.infinitylib.common.PersistentType;
import it.unimi.dsi.fastutil.ints.IntArrayList;
import it.unimi.dsi.fastutil.ints.IntList;

/**
 * Class for the leech, an alien of Titan. They can steal your items when attacking
 *
 * @author Seggan
 * @author Mooy1
 */
public final class Leech extends Alien<Silverfish> {

    private final NamespacedKey eatenKey = Galactifun.createKey("eaten");

    public Leech(String id, String name, double maxHealth, int spawnChance) {
        super(Silverfish.class, id, name, maxHealth, spawnChance);
        // Coreages: older builds stored eaten items on the bitten player instead of the leech, so
        // killing the leech never gave them back. Return any such items when the player joins.
        Events.registerListener(new Listener() {
            @EventHandler(priority = EventPriority.MONITOR)
            public void onJoin(PlayerJoinEvent e) {
                returnLostItems(e.getPlayer());
            }
        });
    }

    private void returnLostItems(Player p) {
        PersistentDataContainer container = p.getPersistentDataContainer();
        List<ItemStack> lost = container.get(this.eatenKey, PersistentType.ITEM_STACK_LIST);
        if (lost == null) {
            return;
        }
        container.remove(this.eatenKey);
        int returned = 0;
        for (ItemStack item : lost) {
            if (item == null || item.getType().isAir()) {
                continue;
            }
            returned++;
            p.getInventory().addItem(item).values().forEach(rest -> p.getWorld().dropItemNaturally(p.getLocation(), rest));
        }
        if (returned > 0) {
            p.sendMessage(ChatColor.YELLOW + "之前被水蛭吞掉的 " + returned + " 件物品已归还（背包放不下的掉在脚下）");
            Galactifun.instance().getLogger().info("Returned " + returned + " leech-eaten item stacks to " + p.getName());
        }
    }

    @Override
    public void onAttack(@Nonnull EntityDamageByEntityEvent e) {

        // Coreages: eat with probability leech-eat-chance (the old test was inverted).
        if (ThreadLocalRandom.current().nextDouble(100) >=
                Galactifun.instance().getConfig().getDouble("aliens.leech-eat-chance", 0, 100)) return;

        // random item
        PlayerInventory inv = ((Player) e.getEntity()).getInventory();
        IntList slots = new IntArrayList();

        ItemStack[] contents = inv.getContents();
        for (int i = 0; i < contents.length; i++) {
            if (contents[i] != null) {
                slots.add(i);
            }
        }

        if (slots.isEmpty()) {
            return;
        }

        int slot = slots.getInt(ThreadLocalRandom.current().nextInt(slots.size()));

        ItemStack item = contents[slot];

        // eat it: store on the leech (the damager), not on the bitten player, so onDeath can drop it
        LivingEntity leech = (LivingEntity) e.getDamager();
        PersistentDataContainer container = leech.getPersistentDataContainer();
        List<ItemStack> eatenItems = new ArrayList<>();
        List<ItemStack> stored = container.get(this.eatenKey, PersistentType.ITEM_STACK_LIST);
        if (stored != null) {
            eatenItems.addAll(stored);
        }
        eatenItems.add(item.clone());
        container.set(this.eatenKey, PersistentType.ITEM_STACK_LIST, eatenItems);
        // a leech carrying items must not despawn when players walk away
        leech.setRemoveWhenFarAway(false);

        inv.setItem(slot, null);

        // heal
        leech.setHealth(Math.min(maxHealth(), leech.getHealth() + 2));
    }

    @Override
    public void onDeath(@Nonnull EntityDeathEvent e) {
        e.getDrops().clear();
        List<ItemStack> eatenItems = e.getEntity().getPersistentDataContainer().get(this.eatenKey, PersistentType.ITEM_STACK_LIST);
        if (eatenItems != null) {
            e.getDrops().addAll(eatenItems);
        }
    }

}
