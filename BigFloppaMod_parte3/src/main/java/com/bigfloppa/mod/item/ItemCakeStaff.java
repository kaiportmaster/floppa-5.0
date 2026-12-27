package com.bigfloppa.mod.item;

import java.util.ArrayList;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ChatComponentText;
import net.minecraft.world.World;

import com.bigfloppa.mod.entity.EntityMuffinCat;

public class ItemCakeStaff extends Item {

    private static final int COOLDOWN = 20 * 150;

    public ItemCakeStaff() {
        setMaxStackSize(1);
        setFull3D();
    }

    @Override
    public ItemStack onItemRightClick(ItemStack stack, World world, EntityPlayer player) {
        if (world.isRemote) return stack;
        long now = world.getTotalWorldTime();
        long ready = player.getEntityData().getLong("cakeStaff");
        if (now < ready && !player.capabilities.isCreativeMode) {
            player.addChatMessage(new ChatComponentText("Recargando: " + (ready - now) / 20 + " s"));
            return stack;
        }
        for (Object o : new ArrayList<Object>(world.loadedEntityList)) {
            if (o instanceof EntityMuffinCat && ((EntityMuffinCat) o).isSummonedBy(player)) {
                ((EntityMuffinCat) o).setDead();
            }
        }
        for (int i = 0; i < 4; i++) {
            EntityMuffinCat cat = new EntityMuffinCat(world);
            double angle = i * Math.PI / 2;
            cat.setLocationAndAngles(player.posX + Math.cos(angle) * 1.5, player.posY + 0.1,
                    player.posZ + Math.sin(angle) * 1.5, player.rotationYaw, 0);
            cat.summonFor(player);
            world.spawnEntityInWorld(cat);
        }
        player.getEntityData().setLong("cakeStaff", now + COOLDOWN);
        world.playSoundAtEntity(player, "floppamod:summon", 1.0F, 1.0F);
        return stack;
    }
}
