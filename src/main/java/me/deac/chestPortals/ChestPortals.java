package me.deac.chestPortals;

import org.bukkit.*;
import org.bukkit.block.Block;
import org.bukkit.block.Chest;
import org.bukkit.entity.ItemFrame;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryMoveItemEvent;
import org.bukkit.event.inventory.InventoryType;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.java.JavaPlugin;

public final class ChestPortals extends JavaPlugin implements Listener {

    private final NamespacedKey destinationKey = new NamespacedKey(this, "cportal_destination");

    @Override
    public void onEnable() {
        getServer().getPluginManager().registerEvents(this, this);
    }

    @EventHandler
    public void HopperInsertItem(InventoryMoveItemEvent event) {
        //long startTime = System.nanoTime();

        if (event.getDestination().getType() != InventoryType.CHEST) return; // If not a chest
        ItemStack movedItem = event.getItem();
        Location location = event.getDestination().getLocation();
        if ( location == null ) return; // Idk why this is needed, kinda annoying

        ItemFrame sourceFrame = location.clone().add(0.5,-0.03125,0.5).getNearbyEntitiesByType( ItemFrame.class, 0.01,
                itemFrame -> !itemFrame.getItem().getType().isAir()
        ).stream().findFirst().orElse(null);
        if ( sourceFrame == null ) return; // If there isn't a frame below the chest

        int[] destPositionArr = sourceFrame.getPersistentDataContainer().get( destinationKey, PersistentDataType.INTEGER_ARRAY ); // Used for fast method

        boolean fastUsed = false;
        Block destBlock = null;
        // "Fast" method, more optimised
        if ( destPositionArr != null && destPositionArr.length == 3 ) { // If PDC data is valid {x,y,z}

            Location destination = new Location(location.getWorld(), destPositionArr[0], destPositionArr[1], destPositionArr[2]);
            if (destination.getBlock().getType() == Material.CHEST) { // If position in PDC is a chest
                if ( destination.clone().add(0.5,1.03125,0.5).getNearbyEntitiesByType(ItemFrame.class, 0.01,
                        itemFrame ->
                                itemFrame.getItem().getType() == sourceFrame.getItem().getType()
                                && itemFrame.getUniqueId() != sourceFrame.getUniqueId()
                ).stream().findFirst().orElse(null) != null ) { // If there is a matching frame above this destination chest
                    destBlock = destination.getBlock();
                    fastUsed = true;
                }
            }
        }

        // "Slow" method, likely first use
        if ( !fastUsed ) { // Only done if the fast method can't find anything
            ItemFrame destFrame = location.getNearbyEntitiesByType(ItemFrame.class, 32,
                    itemFrame ->
                            itemFrame.getItem().getType() == sourceFrame.getItem().getType()
                            && itemFrame.getUniqueId() != sourceFrame.getUniqueId()

            ).stream().findFirst().orElse(null);
            if (destFrame == null) return; // If there isn't an end frame

            destBlock = destFrame.getLocation().subtract(0.5,1.03125,0.5).getBlock();
        }

        if ( !(destBlock.getState() instanceof Chest destChest) ) return; // If there isn't an end chest
        else if ( !fastUsed ) {
            sourceFrame.getPersistentDataContainer().set(
                    destinationKey, PersistentDataType.INTEGER_ARRAY,
                    new int[]{ destBlock.getX(), destBlock.getY(), destBlock.getZ() }
            );
        }

        event.setCancelled(true);

        Inventory source = event.getSource();
        //getLogger().info("\nCode execution took: %s ms\nMethod: %s".formatted( (System.nanoTime()-startTime)/1_000_000f , (fastUsed ? "Fast" : "Slow") ));
        Bukkit.getScheduler().runTaskLater(this, () -> { // Why tf do hoppers set the itemStack to 1x and then reset it
            int index = event.getSource().first(movedItem.getType());
            if (index == -1) return; // Could not find

            ItemStack itemStack = source.getItem(index);
            source.clear(index);
            if (itemStack == null) return; // If no item to move

            source.clear(index);
            destChest.getInventory().addItem(itemStack);
        }, 1L);
    }
}
