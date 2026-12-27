package com.bigfloppa.mod.entity;

import java.util.List;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.passive.EntityTameable;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.DamageSource;
import net.minecraft.util.MathHelper;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;

/** Proyectil en linea recta, desaparece a los 20 bloques y no se guarda. */
public class EntityShot extends Entity {

    protected EntityLivingBase shooter;
    protected float damage = 8;
    private double travelled;

    public EntityShot(World world) {
        super(world);
        setSize(0.5F, 0.5F);
    }

    protected void launch(EntityLivingBase from, double dx, double dy, double dz, double speed) {
        shooter = from;
        double length = Math.max(0.01D, MathHelper.sqrt_double(dx * dx + dy * dy + dz * dz));
        motionX = dx / length * speed;
        motionY = dy / length * speed;
        motionZ = dz / length * speed;
        rotationYaw = (float) (Math.atan2(-dx, dz) * 180 / Math.PI);
        setPosition(from.posX + dx / length, from.posY + from.getEyeHeight() - 0.3 + dy / length,
                from.posZ + dz / length);
    }

    @Override
    public void onUpdate() {
        super.onUpdate();
        if (!worldObj.isRemote) {
            if (shooter == null || travelled >= 20) {
                setDead();
                return;
            }
            MovingObjectPosition hit = worldObj.rayTraceBlocks(
                    Vec3.createVectorHelper(posX, posY, posZ),
                    Vec3.createVectorHelper(posX + motionX, posY + motionY, posZ + motionZ));
            List<?> near = worldObj.getEntitiesWithinAABBExcludingEntity(this,
                    boundingBox.addCoord(motionX, motionY, motionZ).expand(0.3, 0.3, 0.3));
            for (Object o : near) {
                if (o instanceof EntityLivingBase && canHit((EntityLivingBase) o)) {
                    ((Entity) o).attackEntityFrom(source(), damage);
                    setDead();
                    return;
                }
            }
            if (hit != null) {
                setDead();
                return;
            }
        }
        travelled += MathHelper.sqrt_double(motionX * motionX + motionY * motionY + motionZ * motionZ);
        setPosition(posX + motionX, posY + motionY, posZ + motionZ);
    }

    private DamageSource source() {
        if (shooter instanceof EntityPlayer) return DamageSource.causePlayerDamage((EntityPlayer) shooter);
        return DamageSource.causeMobDamage(shooter);
    }

    private boolean canHit(EntityLivingBase target) {
        if (target == shooter || !target.isEntityAlive()) return false;
        if (shooter instanceof EntityTameable && ((EntityTameable) shooter).isTamed()) {
            // nunca al dueno ni a sus companeros
            String owner = ((EntityTameable) shooter).func_152113_b();
            if (target.getUniqueID().toString().equals(owner)) return false;
            if (target instanceof EntityTameable && owner.equals(((EntityTameable) target).func_152113_b())) return false;
        }
        if (shooter instanceof EntityPlayer && target instanceof EntityTameable) {
            return !shooter.getUniqueID().toString().equals(((EntityTameable) target).func_152113_b());
        }
        return true;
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
