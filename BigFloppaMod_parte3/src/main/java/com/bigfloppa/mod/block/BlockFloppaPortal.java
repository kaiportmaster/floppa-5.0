package com.bigfloppa.mod.block;

import java.util.Random;

import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Blocks;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;

import com.bigfloppa.mod.FloppaMod;
import com.bigfloppa.mod.world.TeleporterFloppa;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

public class BlockFloppaPortal extends Block {

    public BlockFloppaPortal() {
        super(Material.portal);
        setBlockName("floppaPortal");
        setBlockTextureName(FloppaMod.MODID + ":portal");
        setHardness(-1.0F);
        setLightLevel(0.75F);
        setStepSound(soundTypeGlass);
    }

    @Override
    public void setBlockBoundsBasedOnState(IBlockAccess world, int x, int y, int z) {
        if (world.getBlockMetadata(x, y, z) == 2) {
            setBlockBounds(0.375F, 0F, 0F, 0.625F, 1F, 1F);
        } else {
            setBlockBounds(0F, 0F, 0.375F, 1F, 1F, 0.625F);
        }
    }

    @Override
    public AxisAlignedBB getCollisionBoundingBoxFromPool(World world, int x, int y, int z) {
        return null;
    }

    @Override
    public boolean isOpaqueCube() {
        return false;
    }

    @Override
    public boolean renderAsNormalBlock() {
        return false;
    }

    @Override
    public int quantityDropped(Random random) {
        return 0;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public int getRenderBlockPass() {
        return 1;
    }

    /** Si se rompe el marco, el portal desaparece. */
    @Override
    public void onNeighborBlockChange(World world, int x, int y, int z, Block neighbor) {
        boolean zAxis = world.getBlockMetadata(x, y, z) == 2;
        int dx = zAxis ? 0 : 1;
        int dz = zAxis ? 1 : 0;
        if (!holds(world, x + dx, y, z + dz) || !holds(world, x - dx, y, z - dz)
                || !holds(world, x, y + 1, z) || !holds(world, x, y - 1, z)) {
            world.setBlockToAir(x, y, z);
        }
    }

    private boolean holds(World world, int x, int y, int z) {
        Block block = world.getBlock(x, y, z);
        return block == this || block == Blocks.stonebrick;
    }

    @Override
    public void onEntityCollidedWithBlock(World world, int x, int y, int z, Entity entity) {
        if (world.isRemote || !(entity instanceof EntityPlayerMP)) return;
        if (entity.ridingEntity != null || entity.riddenByEntity != null) return;

        boolean ready = entity.timeUntilPortal <= 0;
        entity.timeUntilPortal = 100; // hay que salir del portal para volver a usarlo
        if (!ready) return;

        EntityPlayerMP player = (EntityPlayerMP) entity;
        int target = player.dimension == FloppaMod.dimensionId ? 0 : FloppaMod.dimensionId;
        MinecraftServer server = MinecraftServer.getServer();
        server.getConfigurationManager().transferPlayerToDimension(
                player, target, new TeleporterFloppa(server.worldServerForDimension(target)));
    }
}
