package com.bigfloppa.mod.entity;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.IEntityLivingData;
import net.minecraft.entity.IRangedAttackMob;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.*;
import net.minecraft.entity.monster.EntityMob;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.projectile.EntityArrow;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.World;

import com.bigfloppa.mod.FloppaMod;

public class EntityFloppaMinecraft extends EntityMob implements IRangedAttackMob {

    public EntityFloppaMinecraft(World world) {
        super(world);
        setSize(0.6F, 1.95F);
        tasks.addTask(0, new EntityAISwimming(this));
        tasks.addTask(5, new EntityAIWander(this, 0.6D));
        tasks.addTask(6, new EntityAIWatchClosest(this, EntityPlayer.class, 8.0F));
        targetTasks.addTask(1, new EntityAIHurtByTarget(this, false));
        targetTasks.addTask(2, new EntityAINearestAttackableTarget(this, EntityPlayer.class, 0, true));
    }

    @Override
    protected void applyEntityAttributes() {
        super.applyEntityAttributes();
        getEntityAttribute(SharedMonsterAttributes.maxHealth).setBaseValue(80D);
        getEntityAttribute(SharedMonsterAttributes.attackDamage).setBaseValue(3D);
        getEntityAttribute(SharedMonsterAttributes.movementSpeed).setBaseValue(0.28D);
    }

    @Override
    public boolean isAIEnabled() {
        return true;
    }

    /** Ticks de vida de un soldado invocado por Big Floppa; 0 = soldado normal. */
    private int summonLife;

    /** Guardian de una curacion: desaparece cuando el jefe deja de curarse. */
    private EntityBrain protectedBoss;

    public void setGuardianOf(EntityBrain boss) {
        protectedBoss = boss;
        summonLife = 1200;
    }

    public boolean isGuardian() {
        return protectedBoss != null;
    }

    @Override
    public boolean writeToNBTOptional(NBTTagCompound tag) {
        // el guardian nunca se guarda en el mundo
        return protectedBoss == null && super.writeToNBTOptional(tag);
    }

    public void setSummoned(int ticks) {
        summonLife = ticks;
    }

    public boolean isSummoned() {
        return summonLife > 0;
    }

    @Override
    public void onUpdate() {
        super.onUpdate();
        if (worldObj.isRemote) return;
        if (summonLife > 0 && --summonLife == 0) setDead();
        if (protectedBoss != null && (!protectedBoss.isEntityAlive() || !protectedBoss.isHealing())) setDead();
    }

    @Override
    public void writeEntityToNBT(NBTTagCompound tag) {
        super.writeEntityToNBT(tag);
        tag.setInteger("summonLife", summonLife);
    }

    public void equip(boolean bow) {
        setCurrentItemOrArmor(0, new ItemStack(bow ? Items.bow : Items.iron_sword));
        setCombatTask();
        func_110163_bv();
    }

    private void setCombatTask() {
        ItemStack held = getHeldItem();
        if (held != null && held.getItem() == Items.bow) {
            tasks.addTask(3, new EntityAIArrowAttack(this, 1.0D, 30, 15.0F));
        } else {
            tasks.addTask(3, new EntityAIAttackOnCollide(this, 1.1D, false));
        }
    }

    @Override
    public IEntityLivingData onSpawnWithEgg(IEntityLivingData data) {
        equip(rand.nextBoolean());
        return super.onSpawnWithEgg(data);
    }

    @Override
    public void readEntityFromNBT(NBTTagCompound tag) {
        super.readEntityFromNBT(tag);
        summonLife = tag.getInteger("summonLife");
        setCombatTask();
    }

    @Override
    public void attackEntityWithRangedAttack(EntityLivingBase target, float strength) {
        EntityArrow arrow = new EntityArrow(worldObj, this, target, 1.6F, 8.0F);
        arrow.setDamage(3.0D);
        playSound("random.bow", 1.0F, 1.0F);
        worldObj.spawnEntityInWorld(arrow);
    }

    @Override
    protected void dropFewItems(boolean hitByPlayer, int looting) {
        if (summonLife > 0) return; // los invocados no sueltan pelaje
        int count = rand.nextInt(3 + looting);
        if (count > 0) dropItem(FloppaMod.fur, count);
    }

    @Override
    protected String getHurtSound() {
        return "floppamod:soldier.hurt";
    }

    @Override
    protected String getDeathSound() {
        return "floppamod:soldier.death";
    }
}
