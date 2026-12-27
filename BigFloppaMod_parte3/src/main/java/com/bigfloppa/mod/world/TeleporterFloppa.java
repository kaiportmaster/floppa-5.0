package com.bigfloppa.mod.world;

import net.minecraft.entity.Entity;
import net.minecraft.init.Blocks;
import net.minecraft.util.MathHelper;
import net.minecraft.world.Teleporter;
import net.minecraft.world.WorldServer;

import com.bigfloppa.mod.FloppaMod;

public class TeleporterFloppa extends Teleporter {

    private final WorldServer world;

    public TeleporterFloppa(WorldServer world) {
        super(world);
        this.world = world;
    }

    @Override
    public void placeInPortal(Entity entity, double px, double py, double pz, float yaw) {
        int cx = MathHelper.floor_double(entity.posX);
        int cz = MathHelper.floor_double(entity.posZ);

        // Buscar un portal ya existente cerca
        for (int x = cx - 16; x <= cx + 16; x++) {
            for (int z = cz - 16; z <= cz + 16; z++) {
                for (int y = 1; y < 250; y++) {
                    if (world.getBlock(x, y, z) == FloppaMod.portal) {
                        while (world.getBlock(x, y - 1, z) == FloppaMod.portal) y--;
                        move(entity, x + 0.5D, y, z + 0.5D);
                        return;
                    }
                }
            }
        }

        // No hay ninguno: construir uno de vuelta
        world.getChunkFromBlockCoords(cx, cz);
        int y = MathHelper.clamp_int(world.getTopSolidOrLiquidBlock(cx, cz), 6, 240);

        for (int u = -1; u <= 2; u++) {
            for (int w = -1; w <= 1; w++) {
                world.setBlock(cx + u, y - 1, cz + w, Blocks.stonebrick);
                for (int v = 0; v <= 3; v++) world.setBlockToAir(cx + u, y + v, cz + w);
            }
        }
        for (int u = -1; u <= 2; u++) world.setBlock(cx + u, y + 3, cz, Blocks.stonebrick);
        for (int v = 0; v < 3; v++) {
            world.setBlock(cx - 1, y + v, cz, Blocks.stonebrick);
            world.setBlock(cx + 2, y + v, cz, Blocks.stonebrick);
        }
        for (int u = 0; u < 2; u++) {
            for (int v = 0; v < 3; v++) world.setBlock(cx + u, y + v, cz, FloppaMod.portal, 1, 2);
        }
        move(entity, cx + 1.0D, y, cz + 0.5D);
    }

    private void move(Entity entity, double x, double y, double z) {
        entity.timeUntilPortal = 100;
        entity.motionX = entity.motionY = entity.motionZ = 0D;
        entity.setLocationAndAngles(x, y, z, entity.rotationYaw, entity.rotationPitch);
    }
}
