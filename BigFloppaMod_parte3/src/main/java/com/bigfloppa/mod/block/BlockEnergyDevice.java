package com.bigfloppa.mod.block;

import java.util.Random;

import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.IIcon;
import net.minecraft.world.World;

import com.bigfloppa.mod.entity.EntityFloppaMinecraft;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/** Fuente de energia del laboratorio: encendida (meta 0) o apagada (meta 1). */
public class BlockEnergyDevice extends Block {

    private static final int OFF_TICKS = 1200;

    @SideOnly(Side.CLIENT)
    private IIcon on, off;

    public BlockEnergyDevice() {
        super(Material.iron);
        setHardness(2.0F);
        setResistance(10.0F);
        setStepSound(soundTypeMetal);
    }

    /** Mientras el guardian viva no se puede apagar ni romper. */
    private boolean guarded(World world, EntityPlayer player, int x, int y, int z) {
        if (world.isRemote || player.capabilities.isCreativeMode) return false;
        for (Object o : world.getEntitiesWithinAABB(EntityFloppaMinecraft.class,
                player.boundingBox.expand(32, 12, 32))) {
            EntityFloppaMinecraft mob = (EntityFloppaMinecraft) o;
            if (mob.isGuardian() && mob.isEntityAlive()) {
                player.addChatMessage(new ChatComponentText("Derrota primero al guardian."));
                return true;
            }
        }
        return false;
    }

    @Override
    public boolean onBlockActivated(World world, int x, int y, int z, EntityPlayer player, int side, float hx,
            float hy, float hz) {
        if (world.isRemote || world.getBlockMetadata(x, y, z) != 0) return true;
        if (guarded(world, player, x, y, z)) return true;
        world.setBlockMetadataWithNotify(x, y, z, 1, 3);
        world.scheduleBlockUpdate(x, y, z, this, OFF_TICKS);
        world.playSoundEffect(x + 0.5, y + 0.5, z + 0.5, "random.click", 1.0F, 0.5F);
        return true;
    }

    @Override
    public boolean removedByPlayer(World world, EntityPlayer player, int x, int y, int z, boolean willHarvest) {
        if (guarded(world, player, x, y, z)) return false;
        return super.removedByPlayer(world, player, x, y, z, willHarvest);
    }

    @Override
    public void updateTick(World world, int x, int y, int z, Random random) {
        world.setBlockMetadataWithNotify(x, y, z, 0, 3);
    }

    @Override
    public int getLightValue(net.minecraft.world.IBlockAccess world, int x, int y, int z) {
        return world.getBlockMetadata(x, y, z) == 0 ? 15 : 0;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void registerBlockIcons(IIconRegister register) {
        on = register.registerIcon("redstone_lamp_on");
        off = register.registerIcon("redstone_lamp_off");
    }

    @Override
    @SideOnly(Side.CLIENT)
    public IIcon getIcon(int side, int meta) {
        return meta == 0 ? on : off;
    }
}
