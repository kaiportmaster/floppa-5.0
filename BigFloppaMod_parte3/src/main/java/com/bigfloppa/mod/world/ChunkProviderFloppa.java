package com.bigfloppa.mod.world;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Random;

import net.minecraft.block.Block;
import net.minecraft.entity.EnumCreatureType;
import net.minecraft.init.Blocks;
import net.minecraft.util.IProgressUpdate;
import net.minecraft.world.ChunkPosition;
import net.minecraft.world.World;
import net.minecraft.world.biome.BiomeGenBase;
import net.minecraft.world.chunk.Chunk;
import net.minecraft.world.chunk.IChunkProvider;
import net.minecraft.world.gen.NoiseGeneratorPerlin;
import net.minecraft.world.gen.feature.WorldGenTallGrass;
import net.minecraft.world.gen.feature.WorldGenTrees;

public class ChunkProviderFloppa implements IChunkProvider {

    private final World world;
    private final NoiseGeneratorPerlin hills;
    private final NoiseGeneratorPerlin mountains;
    private final NoiseGeneratorPerlin forests;

    public ChunkProviderFloppa(World world) {
        this.world = world;
        Random random = new Random(world.getSeed());
        hills = new NoiseGeneratorPerlin(random, 4);
        mountains = new NoiseGeneratorPerlin(random, 4);
        forests = new NoiseGeneratorPerlin(random, 2);
    }

    /** Aplana el terreno bajo las estructuras y suaviza el borde. */
    private int heightAt(int x, int z) {
        Structures.Site s = Structures.siteAt(world.getSeed(), x, z);
        int natural = naturalHeight(x, z);
        if (!s.contains(x, z, 10)) return natural;
        int base = groundOf(s);
        int dx = Math.max(0, Math.max(s.x - 2 - x, x - (s.x + s.width + 1)));
        int dz = Math.max(0, Math.max(s.z - 2 - z, z - (s.z + s.depth + 1)));
        double t = Math.min(1.0D, Math.max(dx, dz) / 8.0D);
        return (int) Math.round(base + (natural - base) * t);
    }

    public int groundOf(Structures.Site s) {
        return naturalHeight(s.x + s.width / 2, s.z + s.depth / 2);
    }

    private int naturalHeight(int x, int z) {
        double height = 64 + hills.func_151601_a(x / 128.0D, z / 128.0D) * 0.35D;
        double mountain = mountains.func_151601_a(x / 256.0D, z / 256.0D);
        if (mountain > 3.0D) height += (mountain - 3.0D) * 4.0D;
        return Math.max(58, Math.min(110, (int) height));
    }

    @Override
    public Chunk provideChunk(int chunkX, int chunkZ) {
        Block[] blocks = new Block[65536];
        byte[] meta = new byte[65536];
        for (int x = 0; x < 16; x++) {
            for (int z = 0; z < 16; z++) {
                int height = heightAt(chunkX * 16 + x, chunkZ * 16 + z);
                int base = (x * 16 + z) * 256;
                blocks[base] = Blocks.bedrock;
                for (int y = 1; y < height - 3; y++) blocks[base + y] = Blocks.stone;
                for (int y = height - 3; y < height; y++) blocks[base + y] = Blocks.dirt;
                blocks[base + height] = Blocks.grass;
            }
        }
        Chunk chunk = new Chunk(world, blocks, meta, chunkX, chunkZ);
        Arrays.fill(chunk.getBiomeArray(), (byte) BiomeGenBase.plains.biomeID);
        chunk.generateSkylightMap();
        return chunk;
    }

    @Override
    public void populate(IChunkProvider provider, int chunkX, int chunkZ) {
        Random random = new Random(world.getSeed() ^ (chunkX * 341873128712L + chunkZ * 132897987541L));
        int baseX = chunkX * 16 + 8;
        int baseZ = chunkZ * 16 + 8;

        Structures.Site site = Structures.siteAt(world.getSeed(), chunkX * 16 + 8, chunkZ * 16 + 8);
        Structures.generate(world, site, groundOf(site), chunkX, chunkZ);

        int trees = forests.func_151601_a(chunkX / 6.0D, chunkZ / 6.0D) > 1.0D ? 5 : 0;
        for (int i = 0; i < trees; i++) {
            int x = baseX + random.nextInt(16);
            int z = baseZ + random.nextInt(16);
            if (Structures.siteAt(world.getSeed(), x, z).contains(x, z, 4)) continue;
            new WorldGenTrees(false).generate(world, random, x, world.getHeightValue(x, z), z);
        }
        for (int i = 0; i < 4; i++) {
            int x = baseX + random.nextInt(16);
            int z = baseZ + random.nextInt(16);
            if (Structures.siteAt(world.getSeed(), x, z).contains(x, z, 1)) continue;
            new WorldGenTallGrass(Blocks.tallgrass, 1).generate(world, random, x, world.getHeightValue(x, z), z);
        }
    }

    @Override
    public Chunk loadChunk(int x, int z) {
        return provideChunk(x, z);
    }

    @Override
    public boolean chunkExists(int x, int z) {
        return true;
    }

    @Override
    public boolean saveChunks(boolean all, IProgressUpdate progress) {
        return true;
    }

    @Override
    public boolean unloadQueuedChunks() {
        return false;
    }

    @Override
    public boolean canSave() {
        return true;
    }

    @Override
    public String makeString() {
        return "FloppaLevelSource";
    }

    /** Sin aparicion natural: los enemigos solo saldran en las estructuras. */
    @Override
    public List getPossibleCreatures(EnumCreatureType type, int x, int y, int z) {
        return new ArrayList();
    }

    @Override
    public ChunkPosition func_147416_a(World world, String name, int x, int y, int z) {
        return null;
    }

    @Override
    public int getLoadedChunkCount() {
        return 0;
    }

    @Override
    public void recreateStructures(int x, int z) {}

    @Override
    public void saveExtraData() {}
}
