package com.bigfloppa.mod.entity;

import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.DamageSource;
import net.minecraft.world.World;

/** Pastel curativo del Muffin Cat: tres golpes de un jugador lo destruyen. No se guarda. */
public class EntityHealCake extends Entity {

    private int hits;

    public EntityHealCake(World world) {
        super(world);
        setSize(1.2F, 0.8F);
    }

    @Override
    public boolean canBeCollidedWith() {
        return !isDead;
    }

    @Override
    public boolean attackEntityFrom(DamageSource source, float amount) {
        if (worldObj.isRemote || isDead || !(source.getEntity() instanceof EntityPlayer)) return false;
        worldObj.playSoundAtEntity(this, "dig.cloth", 1.0F, 1.0F);
        if (++hits >= 3) setDead();
        return true;
    }

    @Override
    public void onUpdate() {
        super.onUpdate();
        if (worldObj.isRemote) {
            if (ticksExisted % 4 == 0) {
                worldObj.spawnParticle("happyVillager", posX + rand.nextDouble() - 0.5D, posY + 1.2D,
                        posZ + rand.nextDouble() - 0.5D, 0, 0, 0);
            }
        } else if (ticksExisted > 600) {
            setDead();
        }
    }

    @Override
    protected void entityInit() {}

    @Override
    public boolean writeToNBTOptional(NBTTagCompound tag) {
        return false;
    }

    @Override
    protected void readEntityFromNBT(NBTTagCompound tag) {}

    @Override
    protected void writeEntityToNBT(NBTTagCompound tag) {}
}
