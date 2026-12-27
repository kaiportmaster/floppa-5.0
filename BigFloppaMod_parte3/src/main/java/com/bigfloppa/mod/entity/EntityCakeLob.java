package com.bigfloppa.mod.entity;

import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.DamageSource;
import net.minecraft.world.World;

/** Pastel lanzado en arco: explota al tocar el suelo o a un jugador. No se guarda. */
public class EntityCakeLob extends Entity {

    private static final double GRAVITY = 0.05D;
    private static final int FLIGHT = 24;

    protected EntityMuffinCat shooter;
    private float damage;

    public EntityCakeLob(World world) {
        super(world);
        setSize(0.5F, 0.5F);
    }

    public EntityCakeLob(World world, EntityMuffinCat from, double x, double y, double z, float power) {
        this(world);
        shooter = from;
        damage = power;
        double startY = from.posY + from.height + 0.3D;
        setPosition(from.posX, startY, from.posZ);
        motionX = (x - from.posX) / FLIGHT;
        motionZ = (z - from.posZ) / FLIGHT;
        motionY = (y - startY) / FLIGHT + GRAVITY * (FLIGHT + 1) / 2;
    }

    @Override
    public void onUpdate() {
        super.onUpdate();
        motionY -= GRAVITY;
        setPosition(posX + motionX, posY + motionY, posZ + motionZ);
        if (worldObj.isRemote) return;
        if (shooter == null || !shooter.isEntityAlive() || ticksExisted > 80) {
            setDead();
            return;
        }
        boolean ground = motionY < 0 && worldObj.getBlock((int) Math.floor(posX), (int) Math.floor(posY),
                (int) Math.floor(posZ)).getMaterial().isSolid();
        boolean player = !worldObj.getEntitiesWithinAABB(EntityPlayer.class, boundingBox.expand(0.2, 0.2, 0.2))
                .isEmpty();
        if (ground || player) {
            impact();
            setDead();
        }
    }

    protected void impact() {
        for (Object o : worldObj.getEntitiesWithinAABB(EntityPlayer.class, boundingBox.expand(1.5, 1.5, 1.5))) {
            ((EntityPlayer) o).attackEntityFrom(DamageSource.causeMobDamage(shooter), damage);
        }
        shooter.particles("snowballpoof", posX, posY + 0.5D, posZ, 20, 0.8D, 0.05D);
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
