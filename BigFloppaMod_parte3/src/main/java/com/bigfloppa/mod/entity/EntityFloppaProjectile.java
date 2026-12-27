package com.bigfloppa.mod.entity;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;

public class EntityFloppaProjectile extends EntityShot {

    public EntityFloppaProjectile(World world) {
        super(world);
    }

    public EntityFloppaProjectile(World world, EntityPlayer player) {
        super(world);
        damage = 10;
        Vec3 look = player.getLookVec();
        launch(player, look.xCoord, look.yCoord, look.zCoord, 0.9D);
    }
}
