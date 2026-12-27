package com.bigfloppa.mod.entity;

import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.world.World;

/** Gatito enemigo temporal que invoca el jefe: dura 20 segundos y no se guarda. */
public class EntityMiniMuffin extends EntityCubeCopy {

    public EntityMiniMuffin(World world) {
        super(world);
    }

    @Override
    protected void applyEntityAttributes() {
        super.applyEntityAttributes();
        getEntityAttribute(SharedMonsterAttributes.maxHealth).setBaseValue(50D);
    }

    @Override
    protected String getHurtSound() {
        return "floppamod:muffin.hurt";
    }

    @Override
    protected String getDeathSound() {
        return "floppamod:muffin.death";
    }
}
