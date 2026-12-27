package com.bigfloppa.mod.entity;

import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.World;

import com.bigfloppa.mod.FloppaMod;

/** Floppa decorativo que gira alrededor del jugador mientras protege. */
public class EntityGuardian extends Entity {

    public EntityGuardian(World world) {
        super(world);
        setSize(0.5F, 0.6F);
        noClip = true;
    }

    public EntityGuardian(World world, EntityPlayer player, int index) {
        this(world);
        dataWatcher.updateObject(20, Integer.valueOf(player.getEntityId()));
        dataWatcher.updateObject(21, Byte.valueOf((byte) index));
        setPosition(player.posX, player.posY, player.posZ);
    }

    public static boolean shouldProtect(EntityPlayer player) {
        ItemStack held = player.getCurrentEquippedItem();
        return player.isEntityAlive() && player.isSneaking() && held != null && held.getItem() == FloppaMod.sword;
    }

    @Override
    protected void entityInit() {
        dataWatcher.addObject(20, Integer.valueOf(0));
        dataWatcher.addObject(21, Byte.valueOf((byte) 0));
    }

    @Override
    public void onUpdate() {
        super.onUpdate();
        if (worldObj.isRemote) return;
        Entity owner = worldObj.getEntityByID(dataWatcher.getWatchableObjectInt(20));
        if (!(owner instanceof EntityPlayer) || !shouldProtect((EntityPlayer) owner)) {
            setDead();
            return;
        }
        double angle = ticksExisted * 0.12D + dataWatcher.getWatchableObjectByte(21) * Math.PI / 2;
        setPosition(owner.posX + Math.cos(angle) * 1.4, owner.boundingBox.minY, owner.posZ + Math.sin(angle) * 1.4);
        rotationYaw = (float) (angle * 180 / Math.PI) - 90;
    }

    @Override
    public boolean writeToNBTOptional(NBTTagCompound tag) {
        return false;
    }

    @Override
    protected void readEntityFromNBT(NBTTagCompound tag) {}

    @Override
    protected void writeEntityToNBT(NBTTagCompound tag) {}
}
