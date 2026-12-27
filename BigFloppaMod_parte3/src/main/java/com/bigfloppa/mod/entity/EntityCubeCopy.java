package com.bigfloppa.mod.entity;

import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.EntityAIAttackOnCollide;
import net.minecraft.entity.ai.EntityAINearestAttackableTarget;
import net.minecraft.entity.ai.EntityAISwimming;
import net.minecraft.entity.monster.EntityMob;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.World;

/** Copia temporal del Floppa Cube: poca vida, dura 20 segundos y no se guarda. */
public class EntityCubeCopy extends EntityMob {

    public EntityCubeCopy(World world) {
        super(world);
        setSize(0.7F, 0.7F);
        experienceValue = 0;
        tasks.addTask(0, new EntityAISwimming(this));
        tasks.addTask(2, new EntityAIAttackOnCollide(this, 1.0D, false));
        targetTasks.addTask(1, new EntityAINearestAttackableTarget(this, EntityPlayer.class, 0, true));
    }

    @Override
    protected void applyEntityAttributes() {
        super.applyEntityAttributes();
        getEntityAttribute(SharedMonsterAttributes.maxHealth).setBaseValue(60D);
        getEntityAttribute(SharedMonsterAttributes.attackDamage).setBaseValue(10D);
        getEntityAttribute(SharedMonsterAttributes.movementSpeed).setBaseValue(0.3D);
    }

    @Override
    public boolean isAIEnabled() {
        return true;
    }

    @Override
    public void onLivingUpdate() {
        super.onLivingUpdate();
        if (worldObj.isRemote) return;
        if (ticksExisted > 400) setDead();
        else if (onGround && !getNavigator().noPath() && ticksExisted % 8 == 0) getJumpHelper().setJumping();
    }

    @Override
    protected void fall(float distance) {}

    @Override
    public boolean writeToNBTOptional(NBTTagCompound tag) {
        return false;
    }

    @Override
    protected String getHurtSound() {
        return "floppamod:cube.hurt";
    }

    @Override
    protected String getDeathSound() {
        return "floppamod:cube.death";
    }
}
