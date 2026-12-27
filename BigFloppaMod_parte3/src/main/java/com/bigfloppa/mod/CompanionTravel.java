package com.bigfloppa.mod;

import java.util.ArrayList;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityList;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.DimensionManager;

import com.bigfloppa.mod.entity.EntityBrain;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.PlayerEvent;

/** Lleva a los companeros (no sentados) con su dueno al cambiar de dimension o reaparecer. */
public class CompanionTravel {

    @SubscribeEvent
    public void onChangeDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        bring(event.player);
    }

    @SubscribeEvent
    public void onRespawn(PlayerEvent.PlayerRespawnEvent event) {
        bring(event.player);
    }

    private void bring(EntityPlayer player) {
        if (player.worldObj.isRemote) return;
        String owner = player.getUniqueID().toString();
        for (WorldServer world : DimensionManager.getWorlds()) {
            if (world == player.worldObj) continue;
            for (Object o : new ArrayList<Object>(world.loadedEntityList)) {
                if (!(o instanceof EntityBrain)) continue;
                EntityBrain old = (EntityBrain) o;
                if (old.isDead || !old.isTamed() || old.isSitting() || !owner.equals(old.func_152113_b())) continue;
                NBTTagCompound tag = new NBTTagCompound();
                if (!old.writeToNBTOptional(tag)) continue;
                Entity copy = EntityList.createEntityFromNBT(tag, player.worldObj);
                if (copy == null) continue;
                copy.dimension = player.dimension;
                copy.setLocationAndAngles(player.posX, player.posY + 0.1D, player.posZ, player.rotationYaw, 0);
                copy.forceSpawn = true;
                if (player.worldObj.spawnEntityInWorld(copy)) old.setDead();
            }
        }
    }
}
