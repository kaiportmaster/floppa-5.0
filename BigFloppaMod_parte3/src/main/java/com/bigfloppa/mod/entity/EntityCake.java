package com.bigfloppa.mod.entity;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.world.World;

public class EntityCake extends EntityShot {

    public EntityCake(World world) {
        super(world);
    }

    public EntityCake(World world, EntityLivingBase from, EntityLivingBase target, double spread) {
        super(world);
        damage = from instanceof EntityBrain && ((EntityBrain) from).isBoss() ? 6 : 4;
        double dx = target.posX - from.posX, dz = target.posZ - from.posZ;
        double dy = target.posY + target.height / 2 - (from.posY + from.getEyeHeight() - 0.3);
        launch(from, dx + (spread == 0 ? 0 : rand.nextGaussian() * spread), dy, dz + (spread == 0 ? 0 : rand.nextGaussian() * spread), 0.8D);
    }
}
