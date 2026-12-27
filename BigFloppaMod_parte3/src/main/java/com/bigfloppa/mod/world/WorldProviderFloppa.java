package com.bigfloppa.mod.world;

import net.minecraft.entity.Entity;
import net.minecraft.util.Vec3;
import net.minecraft.world.WorldProvider;
import net.minecraft.world.biome.BiomeGenBase;
import net.minecraft.world.biome.WorldChunkManagerHell;
import net.minecraft.world.chunk.IChunkProvider;

import com.bigfloppa.mod.FloppaMod;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

public class WorldProviderFloppa extends WorldProvider {

    @Override
    protected void registerWorldChunkManager() {
        worldChunkMgr = new WorldChunkManagerHell(BiomeGenBase.plains, 0.5F);
        dimensionId = FloppaMod.dimensionId;
    }

    @Override
    public IChunkProvider createChunkGenerator() {
        return new ChunkProviderFloppa(worldObj);
    }

    @Override
    public String getDimensionName() {
        return "Floppa Dimension";
    }

    @Override
    public boolean canRespawnHere() {
        return false;
    }

    /** Luz fija de atardecer. */
    @Override
    public float calculateCelestialAngle(long time, float partialTicks) {
        return 0.18F;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public Vec3 getSkyColor(Entity camera, float partialTicks) {
        return Vec3.createVectorHelper(0.18D, 0.05D, 0.30D);
    }

    @Override
    @SideOnly(Side.CLIENT)
    public Vec3 getFogColor(float celestialAngle, float partialTicks) {
        return Vec3.createVectorHelper(0.25D, 0.12D, 0.35D);
    }
}
