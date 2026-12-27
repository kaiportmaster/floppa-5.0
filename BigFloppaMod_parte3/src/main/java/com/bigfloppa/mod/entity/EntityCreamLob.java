package com.bigfloppa.mod.entity;

import net.minecraft.world.World;

/** Bola de crema: al caer deja una zona pegajosa. */
public class EntityCreamLob extends EntityCakeLob {

    public EntityCreamLob(World world) {
        super(world);
    }

    public EntityCreamLob(World world, EntityMuffinCat from, double x, double y, double z) {
        super(world, from, x, y, z, 0F);
    }

    @Override
    protected void impact() {
        shooter.addTrap(posX, Math.floor(posY) + 1, posZ);
        shooter.particles("snowballpoof", posX, posY + 1.0D, posZ, 30, 1.0D, 0);
    }
}
