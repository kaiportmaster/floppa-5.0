package com.bigfloppa.mod.item;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.item.ItemSword;
import net.minecraft.world.World;

import com.bigfloppa.mod.entity.EntityFloppaProjectile;

public class ItemFloppaSword extends ItemSword {

    public ItemFloppaSword() {
        super(ToolMaterial.EMERALD);
    }

    @Override
    public ItemStack onItemRightClick(ItemStack stack, World world, EntityPlayer player) {
        if (!world.isRemote && !player.isSneaking()) {
            long now = world.getTotalWorldTime();
            if (now >= player.getEntityData().getLong("floppaShot")) {
                player.getEntityData().setLong("floppaShot", now + 12);
                world.spawnEntityInWorld(new EntityFloppaProjectile(world, player));
                world.playSoundAtEntity(player, "floppamod:sword.shot", 1.0F, 1.0F);
                stack.damageItem(1, player);
            }
        }
        player.swingItem();
        return stack;
    }
}
