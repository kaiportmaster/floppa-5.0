package com.bigfloppa.mod;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;

/** Activa un marco de 4x5 de ladrillos de piedra al hacer clic derecho con un pastel. */
public class PortalActivator {

    @SubscribeEvent
    public void onInteract(PlayerInteractEvent event) {
        if (event.action != PlayerInteractEvent.Action.RIGHT_CLICK_BLOCK || event.world.isRemote) return;
        EntityPlayer player = event.entityPlayer;
        ItemStack held = player.getCurrentEquippedItem();
        if (held == null || held.getItem() != Items.cake) return;
        if (event.world.getBlock(event.x, event.y, event.z) != Blocks.stonebrick) return;

        if (tryLight(event.world, event.x, event.y, event.z, 1, 0)
                || tryLight(event.world, event.x, event.y, event.z, 0, 1)) {
            event.world.playSoundEffect(event.x + 0.5, event.y + 0.5, event.z + 0.5, "floppamod:portal.open", 1.0F, 1.0F);
            event.setCanceled(true); // evita que ademas se coloque el pastel
            if (!player.capabilities.isCreativeMode) {
                player.inventory.setInventorySlotContents(player.inventory.currentItem, null);
            }
        }
    }

    /** (dx, dz) es el eje horizontal del marco. */
    private boolean tryLight(World world, int cx, int cy, int cz, int dx, int dz) {
        for (int offset = -2; offset <= 1; offset++) {
            for (int y = cy - 3; y <= cy + 1; y++) {
                int x = cx + offset * dx;
                int z = cz + offset * dz;
                int du = dx == 1 ? cx - x : cz - z;
                int dv = cy - y;
                boolean onFrame = du >= -1 && du <= 2 && dv >= -1 && dv <= 3
                        && (du == -1 || du == 2 || dv == -1 || dv == 3);
                if (onFrame && isValidFrame(world, x, y, z, dx, dz)) {
                    int meta = dx == 1 ? 1 : 2;
                    for (int u = 0; u < 2; u++) {
                        for (int v = 0; v < 3; v++) {
                            world.setBlock(x + u * dx, y + v, z + u * dz, FloppaMod.portal, meta, 2);
                        }
                    }
                    return true;
                }
            }
        }
        return false;
    }

    private boolean isValidFrame(World world, int x, int y, int z, int dx, int dz) {
        for (int u = -1; u <= 2; u++) {
            for (int v = -1; v <= 3; v++) {
                boolean sideU = u == -1 || u == 2;
                boolean sideV = v == -1 || v == 3;
                if (sideU && sideV) continue; // las esquinas son opcionales
                int bx = x + u * dx, by = y + v, bz = z + u * dz;
                if (sideU || sideV) {
                    if (world.getBlock(bx, by, bz) != Blocks.stonebrick) return false;
                } else if (!world.isAirBlock(bx, by, bz)) {
                    return false;
                }
            }
        }
        return true;
    }
}
