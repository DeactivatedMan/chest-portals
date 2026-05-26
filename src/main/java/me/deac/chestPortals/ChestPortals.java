package me.deac.chestPortals;

import org.bukkit.*;
import org.bukkit.block.Block;
import org.bukkit.block.Chest;
import org.bukkit.entity.Entity;
import org.bukkit.entity.ItemFrame;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryMoveItemEvent;
import org.bukkit.event.inventory.InventoryType;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.UUID;

public final class ChestPortals extends JavaPlugin implements Listener {

    private final NamespacedKey destUuidKey = new NamespacedKey(this, "cportal_dest_uuid");

    @Override
    public void onEnable() {
        getServer().getPluginManager().registerEvents(this, this);
    }

    @EventHandler
    public void HopperInsertItem(InventoryMoveItemEvent event) {
        if (event.getDestination().getType() != InventoryType.CHEST) return; // Not a chest
        ItemStack movedItem = event.getItem();
        Location location = event.getDestination().getLocation();
        if (location == null) return; // Idk why this is needed kinda annoying

        ItemFrame sourceFrame = location.subtract(0,0.5,0).getNearbyEntitiesByType(ItemFrame.class, 0.5,
                itemFrame -> !itemFrame.getItem().getType().isAir()

        ).stream().findFirst().orElse(null);
        if (sourceFrame == null) return; // If there isn't a frame below the chest

        String destFrameID = sourceFrame.getPersistentDataContainer().get(destUuidKey, PersistentDataType.STRING);
        boolean fastUsed = false;

        ItemFrame destFrame = null;

        // "Fast" method, more optimised
        if (destFrameID != null && destFrameID.length() == 36) {
            Entity entity = location.getWorld().getEntity(UUID.fromString(destFrameID));
            if (entity instanceof ItemFrame itemFrame &&
                itemFrame.getItem().getType() == sourceFrame.getItem().getType()
            ) {
                destFrame = itemFrame;
                fastUsed = true;
            }

            /*Location destination = new Location(location.getWorld(), arrDest[0], arrDest[1], arrDest[2]);
            if (destination.getBlock().getType() == Material.CHEST) {
                destFrame = destination.subtract(0,0.5,0).getNearbyEntitiesByType(ItemFrame.class, 0.5,
                        itemFrame ->
                                itemFrame.getItem().getType() == sourceFrame.getItem().getType()
                                && itemFrame.getUniqueId() != sourceFrame.getUniqueId()
                                && itemFrame.get
                ).stream().findFirst().orElse(null);

                fastUsed = destFrame != null;
            }*/
        }

        // "Slow" method, likely first use
        if (!fastUsed) {
            destFrame = location.getNearbyEntitiesByType(ItemFrame.class, 20,
                    itemFrame ->
                            itemFrame.getItem().getType() == sourceFrame.getItem().getType()
                            && itemFrame.getUniqueId() != sourceFrame.getUniqueId()

            ).stream().findFirst().orElse(null);
        }
        if (destFrame == null) return; // If there isn't an end frame

        Block destBlock = destFrame.getLocation().subtract(0,0.5,0).getBlock();
        if ( !(destBlock.getState() instanceof Chest destChest) ) return; // If there isn't an end chest
        else if (!fastUsed) {
            sourceFrame.getPersistentDataContainer().set(destUuidKey, PersistentDataType.STRING, destFrame.getUniqueId().toString() );
        }
        getLogger().info(fastUsed ? "Fast method used." : "Slow method used.");

        event.setCancelled(true);

        Inventory source = event.getSource();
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
