package com.bigfloppa.mod.entity;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.world.World;

/** Copia pequena del cubo lanzada como proyectil de energia. */
public class EntityCubeShot extends EntityFloppaProjectile {

    public EntityCubeShot(World world) {
        super(world);
    }

    public EntityCubeShot(World world, EntityLivingBase from, EntityLivingBase target, float power) {
        super(world);
        damage = power;
        launch(from, target.posX - from.posX,
                target.posY + target.height / 2 - (from.posY + from.getEyeHeight()),
                target.posZ - from.posZ, 0.8D);
    }

    @Override
    public void onUpdate() {
        super.onUpdate();
        if (worldObj.isRemote) worldObj.spawnParticle("witchMagic", posX, posY + 0.2D, posZ, 0, 0, 0);
    }
}
