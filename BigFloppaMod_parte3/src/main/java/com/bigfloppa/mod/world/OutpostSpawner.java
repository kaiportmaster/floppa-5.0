package com.bigfloppa.mod.world;

import java.util.HashMap;
import java.util.Map;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.world.EnumDifficulty;
import net.minecraft.world.World;
import net.minecraft.world.chunk.IChunkProvider;
import net.minecraft.world.gen.ChunkProviderServer;

import com.bigfloppa.mod.FloppaMod;
import com.bigfloppa.mod.entity.EntityFloppaMinecraft;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;

/** Repone soldados en los puestos, poco a poco y sin pasar de cuatro. */
public class OutpostSpawner {

    private static final long DELAY = 20 * 60;
    private final Map<String, Long> next = new HashMap<String, Long>();

    @SubscribeEvent
    public void onTick(TickEvent.WorldTickEvent event) {
        World world = event.world;
        if (event.phase != TickEvent.Phase.END || world.isRemote) return;
        if (world.provider.dimensionId != FloppaMod.dimensionId || world.getTotalWorldTime() % 100 != 0) return;
        if (world.difficultySetting == EnumDifficulty.PEACEFUL) return;
        for (Object o : world.playerEntities) {
            EntityPlayer player = (EntityPlayer) o;
            Structures.Site s = Structures.siteAt(world.getSeed(), (int) Math.floor(player.posX),
                    (int) Math.floor(player.posZ));
            if (s.type == 3 && s.contains((int) Math.floor(player.posX), (int) Math.floor(player.posZ), 24)) {
                refill(world, s);
            }
        }
    }

    private void refill(World world, Structures.Site s) {
        String key = s.x + "," + s.z;
        long now = world.getTotalWorldTime();
        Long ready = next.get(key);
        if (ready == null || ready > now + DELAY) {
            next.put(key, now + DELAY);
            return;
        }
        if (now < ready) return;
        IChunkProvider provider = world.getChunkProvider();
        if (!(provider instanceof ChunkProviderServer)) return;
        IChunkProvider generator = ((ChunkProviderServer) provider).currentChunkProvider;
        if (!(generator instanceof ChunkProviderFloppa)) return;
        int y = ((ChunkProviderFloppa) generator).groundOf(s) + 1;
        AxisAlignedBB area = AxisAlignedBB.getBoundingBox(s.x - 32, y - 8, s.z - 32, s.x + s.width + 32, y + 24,
                s.z + s.depth + 32);
        if (world.getEntitiesWithinAABB(EntityFloppaMinecraft.class, area).size() >= 4) return;
        int mid = s.width / 2;
        int x = s.x + mid + (world.rand.nextBoolean() ? 3 : -3);
        int z = s.z + mid - 3;
        if (!world.blockExists(x, y, z) || !world.isAirBlock(x, y, z) || !world.isAirBlock(x, y + 1, z)) return;
        if (world.getClosestPlayer(x + 0.5D, y, z + 0.5D, 8.0D) != null) return;
        EntityFloppaMinecraft mob = new EntityFloppaMinecraft(world);
        mob.equip(world.rand.nextBoolean());
        mob.setLocationAndAngles(x + 0.5D, y, z + 0.5D, 180, 0);
        world.spawnEntityInWorld(mob);
        next.put(key, now + DELAY);
    }
}
