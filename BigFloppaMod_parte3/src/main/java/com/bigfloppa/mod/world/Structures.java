package com.bigfloppa.mod.world;

import java.util.Random;

import net.minecraft.block.Block;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.tileentity.TileEntityChest;
import net.minecraft.world.World;

import com.bigfloppa.mod.FloppaMod;
import com.bigfloppa.mod.entity.*;

/**
 * Una estructura por celda de 96x96, siempre dentro de su celda (no se solapan). Cada chunk dibuja solo su parte,
 * asi no se cargan chunks vecinos.
 */
public class Structures {

    public static final int CELL = 128;
    public static final String[] NAMES = { "Templo", "Laboratorio", "Castillo", "Puesto", "Santuario" };
    private static final int[][] SIZE = { { 65, 85 }, { 63, 77 }, { 71, 81 }, { 25, 25 }, { 13, 13 } };
    private static final int[] TYPES = { 0, 1, 2, 3, 3, 4, 4, 4 };

    public static class Site {

        public int type, x, z, width, depth;

        public boolean contains(int bx, int bz, int margin) {
            return bx >= x - margin && bx < x + width + margin && bz >= z - margin && bz < z + depth + margin;
        }
    }

    public static Site site(long seed, int cellX, int cellZ) {
        Random r = new Random(seed ^ (cellX * 6298111L + cellZ * 91815541L));
        r.nextInt();
        Site s = new Site();
        s.type = TYPES[r.nextInt(TYPES.length)];
        s.width = SIZE[s.type][0];
        s.depth = SIZE[s.type][1];
        // los puestos pueden ser mas pequenos
        if (s.type == 3 && r.nextBoolean()) s.width = s.depth = 19;
        s.x = cellX * CELL + 12 + r.nextInt(CELL - 24 - s.width);
        s.z = cellZ * CELL + 12 + r.nextInt(CELL - 24 - s.depth);
        return s;
    }

    public static Site siteAt(long seed, int x, int z) {
        return site(seed, Math.floorDiv(x, CELL), Math.floorDiv(z, CELL));
    }

    // ---- lienzo recortado al chunk actual ----
    private final World world;
    private final Random random;
    private final int ox, oy, oz, minX, minZ;

    private Structures(World world, Site s, int y, int chunkX, int chunkZ) {
        this.world = world;
        this.random = new Random(world.getSeed() ^ (s.x * 31L + s.z) ^ (chunkX * 7919L + chunkZ));
        ox = s.x;
        oy = y;
        oz = s.z;
        minX = chunkX * 16;
        minZ = chunkZ * 16;
    }

    private boolean inside(int x, int z) {
        int wx = ox + x, wz = oz + z;
        return wx >= minX && wx < minX + 16 && wz >= minZ && wz < minZ + 16;
    }

    private void set(int x, int y, int z, Block block, int meta) {
        if (inside(x, z)) world.setBlock(ox + x, oy + y, oz + z, block, meta, 2);
    }

    private void set(int x, int y, int z, Block block) {
        set(x, y, z, block, 0);
    }

    private void fill(int x1, int y1, int z1, int x2, int y2, int z2, Block block, int meta) {
        // solo recorre la parte que cae en este chunk
        int fromX = Math.max(x1, minX - ox), toX = Math.min(x2, minX + 15 - ox);
        int fromZ = Math.max(z1, minZ - oz), toZ = Math.min(z2, minZ + 15 - oz);
        for (int x = fromX; x <= toX; x++)
            for (int y = y1; y <= y2; y++)
                for (int z = fromZ; z <= toZ; z++) set(x, y, z, block, meta);
    }

    private void fill(int x1, int y1, int z1, int x2, int y2, int z2, Block block) {
        fill(x1, y1, z1, x2, y2, z2, block, 0);
    }

    private void walls(int x1, int y1, int z1, int x2, int y2, int z2, Block block, int meta) {
        fill(x1, y1, z1, x2, y2, z1, block, meta);
        fill(x1, y1, z2, x2, y2, z2, block, meta);
        fill(x1, y1, z1, x1, y2, z2, block, meta);
        fill(x2, y1, z1, x2, y2, z2, block, meta);
    }

    /** Anillo de escaleras inclinadas hacia el centro (tejados). */
    private void stairRing(int x1, int y, int z1, int x2, int z2, Block stairs) {
        fill(x1, y, z1, x2, y, z1, stairs, 2);
        fill(x1, y, z2, x2, y, z2, stairs, 3);
        fill(x1, y, z1 + 1, x1, y, z2 - 1, stairs, 0);
        fill(x2, y, z1 + 1, x2, y, z2 - 1, stairs, 1);
    }

    private void chest(int x, int y, int z) {
        if (!inside(x, z)) return;
        set(x, y, z, Blocks.chest);
        TileEntity te = world.getTileEntity(ox + x, oy + y, oz + z);
        if (!(te instanceof TileEntityChest)) return;
        Item[] loot = { Items.iron_ingot, Items.gold_ingot, Items.bread, Items.arrow, Items.cooked_fished, Items.cake,
                Items.golden_apple, Items.diamond, FloppaMod.fur };
        for (int i = 0; i < 5; i++) {
            Item item = loot[random.nextInt(loot.length)];
            int count = item == Items.cake || item == Items.golden_apple ? 1 : 1 + random.nextInt(3);
            ((TileEntityChest) te).setInventorySlotContents(random.nextInt(27), new ItemStack(item, count));
        }
    }

    private void spawn(net.minecraft.entity.EntityLiving mob, int x, int y, int z) {
        mob.setLocationAndAngles(ox + x + 0.5, oy + y, oz + z + 0.5, 180, 0);
        world.spawnEntityInWorld(mob);
    }

    private void soldier(int x, int y, int z, boolean bow) {
        if (!inside(x, z)) return;
        EntityFloppaMinecraft mob = new EntityFloppaMinecraft(world);
        mob.equip(bow);
        spawn(mob, x, y, z);
    }

    public static void generate(World world, Site s, int groundY, int chunkX, int chunkZ) {
        if (s.x + s.width <= chunkX * 16 || s.x >= chunkX * 16 + 16 || s.z + s.depth <= chunkZ * 16
                || s.z >= chunkZ * 16 + 16) return;
        Structures c = new Structures(world, s, groundY, chunkX, chunkZ);
        c.fill(0, 1, 0, s.width - 1, 34, s.depth - 1, Blocks.air);
        if (s.type == 0) c.temple();
        else if (s.type == 1) c.laboratory();
        else if (s.type == 2) c.castle();
        else if (s.type == 3) c.outpost(s.width);
        else c.shrine();
    }

    // ---- piezas comunes ----

    /** Sala cerrada: suelo en y0, interior de alto h, techo en y0 + h + 1 y luces en el techo. */
    private void room(int x1, int z1, int x2, int z2, int y0, int h, Block wall, int meta, Block floor, int floorMeta) {
        fill(x1, y0, z1, x2, y0, z2, floor, floorMeta);
        fill(x1 + 1, y0 + 1, z1 + 1, x2 - 1, y0 + h, z2 - 1, Blocks.air);
        walls(x1, y0 + 1, z1, x2, y0 + h, z2, wall, meta);
        fill(x1, y0 + h + 1, z1, x2, y0 + h + 1, z2, wall, meta);
        for (int x = x1 + 3; x <= x2 - 3; x += 5)
            for (int z = z1 + 3; z <= z2 - 3; z += 5) set(x, y0 + h + 1, z, Blocks.glowstone);
    }

    /** Puerta en una pared que corre a lo largo de X (abre el paso en Z). */
    private void doorZ(int x, int y0, int z, int half) {
        fill(x - half, y0 + 1, z, x + half, y0 + 4, z, Blocks.air);
    }

    /** Puerta en una pared que corre a lo largo de Z (abre el paso en X). */
    private void doorX(int x, int y0, int z, int half) {
        fill(x, y0 + 1, z - half, x, y0 + 4, z + half, Blocks.air);
    }

    /** Escalera de 3 de ancho que baja hacia +z desde el suelo de altura top. */
    private void stairsDown(int x, int top, int z, int steps, Block stairs, Block support) {
        for (int i = 0; i < steps; i++) {
            fill(x - 1, top - i + 1, z + i, x + 1, top - i + 4, z + i, Blocks.air);
            fill(x - 1, top - i, z + i, x + 1, top - i, z + i, stairs, 3);
            fill(x - 1, top - i - 1, z + i, x + 1, top - i - 1, z + i, support);
        }
    }

    /** Torre hueca con un piso cada 6 bloques, escala y cofres. La escala va en la pared norte. */
    private void tower(int x1, int z1, int base, int levels, Block wall, int meta, Block roof, int roofMeta) {
        int x2 = x1 + 8, z2 = z1 + 8, top = base + levels * 6;
        fill(x1, base, z1, x2, base, z2, wall, meta);
        fill(x1 + 1, base + 1, z1 + 1, x2 - 1, top - 1, z2 - 1, Blocks.air);
        walls(x1, base + 1, z1, x2, top, z2, wall, meta);
        for (int i = 1; i <= levels; i++) {
            int y = base + i * 6;
            fill(x1 + 1, y, z1 + 1, x2 - 1, y, z2 - 1, Blocks.planks);
            set(x1 + 4, y - 3, z2, Blocks.iron_bars);
            set(x1, y - 3, z1 + 4, Blocks.iron_bars);
            set(x2, y - 3, z1 + 4, Blocks.iron_bars);
            set(x1 + 4, y, z1 + 4, Blocks.glowstone);
            if (i < levels) chest(x2 - 2, y + 1, z2 - 2);
        }
        for (int y = base + 1; y <= top; y++) set(x1 + 2, y, z1 + 1, Blocks.ladder, 3);
        // azotea con almenas y remate
        for (int i = 0; i <= 8; i += 2) {
            set(x1 + i, top + 1, z1, wall, meta);
            set(x1 + i, top + 1, z2, wall, meta);
            set(x1, top + 1, z1 + i, wall, meta);
            set(x2, top + 1, z1 + i, wall, meta);
        }
        fill(x1 + 4, top + 1, z1 + 4, x1 + 4, top + 3, z1 + 4, roof, roofMeta);
        set(x1 + 4, top + 4, z1 + 4, Blocks.glowstone);
        chest(x2 - 2, top + 1, z2 - 2);
    }

    private void arenaBoss(EntityBrain mob, int x, int y, int z, int halfX, int halfZ) {
        if (!inside(x, z)) return;
        mob.setLocationAndAngles(ox + x + 0.5, oy + y, oz + z + 0.5, 180, 0);
        mob.setArena(ox + x + 0.5, oy + y, oz + z + 0.5, halfX, halfZ);
        world.spawnEntityInWorld(mob);
    }

    // ---- Templo: atrio, camaras, corredor, camara antigua, armeria, catacumbas, torres y arena ----

    private void temple() {
        Block brick = Blocks.stonebrick, steps = Blocks.stone_brick_stairs;
        int f = 4; // altura del suelo principal
        fill(0, 0, 0, 64, 0, 84, brick);
        fill(0, 1, 7, 64, f, 84, brick);
        // gran escalinata
        for (int i = 0; i < 4; i++) {
            fill(22, i + 1, 3 + i, 42, i + 1, 3 + i, steps, 2);
            if (i > 0) fill(22, 1, 3 + i, 42, i, 3 + i, brick);
        }
        // atrio, camaras laterales, corredor, camara antigua y armeria
        room(20, 8, 44, 22, f, 8, brick, 0, brick, 0);
        for (int x = 6; x <= 44; x += 38) {
            room(x, 8, x + 14, 15, f, 6, brick, 0, brick, 2);
            room(x, 15, x + 14, 22, f, 6, brick, 0, brick, 1);
        }
        room(26, 22, 38, 38, f, 8, brick, 0, brick, 0);
        room(6, 22, 26, 38, f, 8, brick, 0, brick, 0);
        room(38, 22, 58, 38, f, 8, brick, 0, brick, 0);
        // arena de Big Floppa
        room(8, 38, 56, 82, f, 14, brick, 0, brick, 0);

        doorZ(32, f, 8, 4);
        doorZ(32, f, 22, 3);
        doorZ(32, f, 38, 3);
        for (int x = 20; x <= 44; x += 24) {
            doorX(x, f, 11, 1);
            doorX(x, f, 19, 1);
        }
        doorZ(13, f, 15, 1);
        doorZ(51, f, 15, 1);
        doorZ(13, f, 22, 1);
        doorZ(51, f, 22, 1);
        doorX(26, f, 30, 2);
        doorX(38, f, 30, 2);

        // columnas de fachada, atrio y corredor
        for (int x = 4; x <= 60; x += 4) {
            if (x >= 28 && x <= 36) continue;
            fill(x, f + 1, 7, x, f + 9, 7, brick, 3);
            set(x, f + 10, 7, Blocks.stone_slab, 5);
        }
        for (int z = 11; z <= 19; z += 4) {
            fill(25, f + 1, z, 25, f + 8, z, brick, 3);
            fill(39, f + 1, z, 39, f + 8, z, brick, 3);
        }
        for (int z = 25; z <= 35; z += 5) {
            fill(28, f + 1, z, 28, f + 8, z, brick, 3);
            fill(36, f + 1, z, 36, f + 8, z, brick, 3);
        }
        // camara antigua: tarima, estanterias y cofre oculto
        fill(8, f + 1, 24, 12, f + 1, 28, brick, 3);
        chest(10, f + 2, 26);
        fill(7, f + 1, 37, 20, f + 3, 37, Blocks.bookshelf);
        set(7, f + 1, 36, Blocks.planks);
        chest(7, f + 2, 36);
        // armeria
        for (int x = 46; x <= 56; x += 4) {
            set(x, f + 1, 24, Blocks.anvil);
            fill(x, f + 1, 36, x, f + 2, 36, Blocks.iron_bars);
        }
        chest(56, f + 1, 33);
        chest(56, f + 1, 35);
        chest(8, f + 1, 10);
        chest(8, f + 1, 20);
        chest(56, f + 1, 10);
        chest(56, f + 1, 20);

        // catacumbas bajo el templo: se baja desde la camara antigua
        int c = -2;
        room(8, 10, 56, 36, c, 4, brick, 1, Blocks.cobblestone, 0);
        for (int x = 16; x <= 48; x += 8) {
            fill(x, c + 1, 11, x, c + 4, 35, brick, 2);
            doorZ(x, c, 11, 0);
            fill(x, c + 1, (x / 8) % 2 == 0 ? 13 : 30, x, c + 3, (x / 8) % 2 == 0 ? 15 : 32, Blocks.air);
            set(x + 3, c + 1, 34, Blocks.web);
        }
        stairsDown(19, f, 26, 6, steps, brick);
        chest(10, c + 1, 12);
        chest(28, c + 1, 34);
        chest(44, c + 1, 12);
        chest(54, c + 1, 34);
        set(54, c, 32, Blocks.gold_ore);

        // arena: columnas perimetrales, tarima y plataforma de energia
        for (int z = 44; z <= 76; z += 8) {
            for (int x = 12; x <= 52; x += 40) {
                fill(x, f + 1, z, x, f + 14, z, brick, 3);
                set(x, f + 5, z, Blocks.glowstone);
            }
        }
        fill(24, f + 1, 78, 40, f + 1, 81, brick, 3);
        fill(26, f + 1, 77, 38, f + 1, 77, steps, 2);
        chest(32, f + 2, 81);
        fill(14, f, 70, 18, f, 74, Blocks.gold_block);
        for (int x = 14; x <= 18; x += 4) {
            set(x, f + 1, 69, Blocks.glowstone);
            set(x, f + 1, 75, Blocks.glowstone);
        }
        // techo escalonado sobre la arena
        for (int i = 0; i < 5; i++) {
            fill(8 + i * 3, f + 16 + i, 38 + i * 3, 56 - i * 3, f + 16 + i, 82 - i * 3, brick);
            stairRing(7 + i * 3, f + 16 + i, 37 + i * 3, 57 - i * 3, 83 - i * 3, steps);
        }
        // torres
        for (int x = 0; x <= 56; x += 56) {
            tower(x, 10, f, 3, brick, 0, Blocks.stone_slab, 5);
            tower(x, 68, f, 4, brick, 0, Blocks.stone_slab, 5);
        }
        // accesos: desde las camaras delanteras y desde la arena
        fill(6, f + 1, 13, 8, f + 3, 13, Blocks.air);
        fill(56, f + 1, 13, 58, f + 3, 13, Blocks.air);
        fill(8, f + 1, 72, 8, f + 3, 73, Blocks.air);
        fill(56, f + 1, 72, 56, f + 3, 73, Blocks.air);
        // ruinas
        for (int i = 0; i < 90; i++) {
            set(8 + random.nextInt(2) * 48, f + 1 + random.nextInt(13), 39 + random.nextInt(29), brick,
                    1 + random.nextInt(2));
        }
        soldier(24, f + 1, 12, false);
        soldier(40, f + 1, 12, true);
        soldier(32, f + 1, 30, false);
        soldier(15, f + 1, 33, false);
        soldier(49, f + 1, 30, false);
        soldier(20, c + 1, 20, false);
        soldier(36, c + 1, 26, true);
        soldier(52, c + 1, 18, false);
        arenaBoss(new EntityBigFloppa(world), 32, f + 1, 60, 22, 20);
    }

    // ---- Laboratorio: recepcion, alas, salas de investigacion, energia, contencion, sotano y planta alta ----

    private void laboratory() {
        Block brick = Blocks.stonebrick;
        int white = 0; // blanco
        fill(0, 0, 0, 62, 0, 76, brick);
        room(21, 4, 41, 18, 0, 7, brick, 0, Blocks.quartz_block, 0);
        room(4, 4, 21, 18, 0, 7, brick, 0, Blocks.stained_hardened_clay, white);
        room(41, 4, 58, 18, 0, 7, brick, 0, Blocks.stained_hardened_clay, white);
        room(27, 18, 35, 38, 0, 7, brick, 0, Blocks.quartz_block, 0);
        room(4, 18, 27, 28, 0, 7, brick, 0, Blocks.quartz_block, 0);
        room(4, 28, 27, 38, 0, 7, brick, 0, Blocks.quartz_block, 0);
        room(35, 18, 58, 28, 0, 7, brick, 0, Blocks.iron_block, 0);
        room(35, 28, 58, 38, 0, 7, brick, 0, Blocks.quartz_block, 0);
        // galerias de observacion y camara de contencion
        room(2, 38, 9, 72, 0, 7, brick, 0, brick, 0);
        room(53, 38, 60, 72, 0, 7, brick, 0, brick, 0);
        room(9, 38, 53, 72, 0, 12, brick, 0, Blocks.quartz_block, 0);

        doorZ(31, 0, 4, 2);
        doorX(4, 0, 11, 1);
        doorX(58, 0, 11, 1);
        doorX(21, 0, 11, 1);
        doorX(41, 0, 11, 1);
        doorZ(31, 0, 18, 2);
        doorZ(31, 0, 38, 2);
        for (int x = 27; x <= 35; x += 8) {
            doorX(x, 0, 23, 1);
            doorX(x, 0, 33, 1);
        }
        doorZ(6, 0, 38, 1);
        doorZ(56, 0, 38, 1);
        for (int x = 9; x <= 53; x += 44) {
            doorX(x, 0, 42, 1);
            for (int z = 48; z <= 64; z += 8) fill(x, 3, z, x, 5, z + 4, Blocks.glass);
        }
        // ventanas y luces exteriores
        for (int z = 8; z <= 68; z += 6) {
            int left = z < 38 ? 4 : 2, right = z < 38 ? 58 : 60;
            if (z >= 10 && z <= 12) continue;
            fill(left, 3, z, left, 4, z + 1, Blocks.glass_pane);
            fill(right, 3, z, right, 4, z + 1, Blocks.glass_pane);
        }
        set(27, 4, 3, Blocks.glowstone);
        set(35, 4, 3, Blocks.glowstone);
        // recepcion
        fill(26, 1, 12, 36, 1, 12, Blocks.stone_slab, 8);
        set(31, 1, 12, Blocks.air);
        chest(23, 1, 6);
        // oficinas y almacen
        for (int x = 7; x <= 15; x += 4) {
            set(x, 1, 7, Blocks.planks);
            set(x, 2, 7, Blocks.flower_pot);
            set(x, 1, 15, Blocks.bookshelf);
        }
        chest(19, 1, 16);
        for (int x = 46; x <= 54; x += 4) {
            fill(x, 1, 6, x + 1, 2, 7, Blocks.planks);
            chest(x, 1, 16);
        }
        // salas de investigacion con separaciones de cristal
        for (int z = 21; z <= 31; z += 10) {
            fill(16, 1, z - 2, 16, 3, z + 1, Blocks.glass);
            for (int x = 8; x <= 20; x += 6) {
                set(x, 1, z + 3, Blocks.stone_slab, 8);
                set(x, 2, z + 3, Blocks.brewing_stand);
                set(x + 1, 1, z + 3, Blocks.cauldron);
            }
            chest(6, 1, z);
        }
        // sala de energia: aparatos apagados unidos por cables
        for (int x = 40; x <= 52; x += 4) {
            set(x, 1, 21, FloppaMod.energyDevice, 1);
            fill(x, 0, 21, x, 0, 26, Blocks.redstone_block);
        }
        fill(40, 0, 26, 52, 0, 26, Blocks.redstone_block);
        // sala de especimenes
        for (int x = 39; x <= 54; x += 5) {
            fill(x, 1, 31, x + 2, 3, 33, Blocks.glass);
            set(x + 1, 1, 32, Blocks.web);
            set(x + 1, 2, 32, Blocks.glowstone);
        }
        chest(56, 1, 36);

        // sotano de celdas: se baja desde la sala de investigacion
        int b = -6;
        room(4, 8, 58, 36, b, 4, brick, 1, Blocks.cobblestone, 0);
        for (int x = 14; x <= 54; x += 8) {
            fill(x, b + 1, 9, x, b + 4, 17, Blocks.iron_bars);
            fill(x, b + 1, 17, x, b + 4, 17, Blocks.iron_bars);
            fill(x - 7, b + 1, 17, x, b + 4, 17, Blocks.iron_bars);
            fill(x - 4, b + 1, 17, x - 3, b + 3, 17, Blocks.air);
            chest(x - 2, b + 1, 10);
        }
        stairsDown(23, 0, 29, 6, Blocks.stone_brick_stairs, brick);
        set(9, b + 1, 30, Blocks.web);
        chest(56, b + 1, 34);

        // planta superior: archivo y dormitorios
        room(4, 4, 58, 38, 8, 6, brick, 0, Blocks.planks, 0);
        for (int x = 18; x <= 44; x += 13) {
            fill(x, 9, 5, x, 14, 37, brick);
            doorX(x, 8, 12, 1);
            doorX(x, 8, 31, 1);
        }
        for (int x = 7; x <= 15; x += 4) fill(x, 9, 16, x + 1, 11, 26, Blocks.bookshelf);
        for (int x = 47; x <= 55; x += 4) {
            set(x, 9, 8, Blocks.wool, 14);
            set(x, 9, 9, Blocks.wool, 0);
            chest(x, 9, 35);
        }
        for (int z = 10; z <= 32; z += 8) {
            fill(4, 11, z, 4, 12, z + 1, Blocks.glass_pane);
            fill(58, 11, z, 58, 12, z + 1, Blocks.glass_pane);
        }
        chest(33, 9, 20);
        chest(8, 9, 35);
        // escalera a la planta alta, desde el ala de oficinas
        for (int i = 0; i < 8; i++) {
            fill(10, i + 2, 9 + i, 11, i + 5, 9 + i, Blocks.air);
            fill(10, i + 1, 9 + i, 11, i + 1, 9 + i, Blocks.stone_brick_stairs, 2);
            if (i > 0) fill(10, 1, 9 + i, 11, i, 9 + i, brick);
        }

        // camara de contencion: pilares en las esquinas y el dispositivo de curacion
        for (int x = 13; x <= 49; x += 36) {
            for (int z = 42; z <= 68; z += 26) fill(x, 1, z, x, 12, z, Blocks.iron_block);
        }
        set(47, 1, 55, FloppaMod.energyDevice);
        for (int z = 52; z <= 58; z += 6) fill(48, 0, z, 52, 0, z, Blocks.redstone_block);
        soldier(26, 1, 8, false);
        soldier(36, 1, 8, true);
        soldier(12, 1, 23, false);
        soldier(46, 1, 24, false);
        soldier(20, b + 1, 24, false);
        soldier(40, b + 1, 24, true);
        soldier(30, 9, 30, false);
        arenaBoss(new EntityFloppaCube(world), 31, 1, 55, 20, 15);
    }

    // ---- Castillo: patio, banquetes, cocina, despensa, galeria, bodega, piso de fiestas, torres y gran salon ----

    private void castle() {
        Block wool = Blocks.wool, quartz = Blocks.quartz_block;
        fill(0, 0, 0, 70, 0, 80, quartz);
        room(23, 6, 47, 22, 0, 7, wool, 6, quartz, 0);
        room(4, 6, 23, 34, 0, 7, wool, 2, Blocks.planks, 0);
        room(47, 6, 66, 22, 0, 7, wool, 4, Blocks.stone, 0);
        room(47, 22, 66, 34, 0, 7, wool, 1, Blocks.planks, 1);
        room(29, 22, 41, 38, 0, 7, wool, 3, quartz, 0);
        room(23, 22, 29, 30, 0, 7, wool, 5, Blocks.planks, 2);
        room(23, 30, 29, 38, 0, 7, wool, 9, Blocks.planks, 2);
        room(41, 22, 47, 30, 0, 7, wool, 10, Blocks.planks, 2);
        room(41, 30, 47, 38, 0, 7, wool, 11, Blocks.planks, 2);
        // gran salon del pastel
        room(10, 38, 60, 76, 0, 15, wool, 6, quartz, 0);
        walls(10, 4, 38, 60, 4, 76, quartz, 0);
        walls(10, 11, 38, 60, 11, 76, wool, 3);

        doorZ(35, 0, 6, 3);
        doorX(23, 0, 14, 2);
        doorX(47, 0, 14, 2);
        doorZ(56, 0, 22, 2);
        doorZ(35, 0, 22, 3);
        doorZ(35, 0, 38, 3);
        for (int z = 26; z <= 34; z += 8) {
            doorX(29, 0, z, 1);
            doorX(41, 0, z, 1);
            chest(z == 26 ? 24 : 25, 1, z - 2);
            chest(45, 1, z - 2);
            set(24, 1, z + 2, wool, 14);
            set(46, 1, z + 2, wool, 4);
        }
        // banquete: mesas largas con pasteles
        for (int x = 8; x <= 18; x += 5) {
            fill(x, 1, 11, x + 1, 1, 28, quartz);
            for (int z = 12; z <= 27; z += 3) set(x, 2, z, Blocks.cake);
        }
        chest(6, 1, 32);
        // cocina y despensa
        for (int x = 50; x <= 62; x += 3) set(x, 1, 7, Blocks.furnace, 3);
        fill(52, 1, 13, 62, 1, 13, Blocks.stone_slab, 8);
        set(64, 1, 19, Blocks.cauldron);
        set(62, 1, 19, Blocks.crafting_table);
        chest(65, 1, 8);
        for (int x = 50; x <= 62; x += 4) {
            fill(x, 1, 26, x, 2, 31, Blocks.hay_block);
            chest(x + 1, 1, 32);
        }
        // torres y fachada
        int[][] towers = { { 0, 0 }, { 62, 0 }, { 0, 72 }, { 62, 72 } };
        for (int i = 0; i < towers.length; i++) {
            tower(towers[i][0], towers[i][1], 0, 4 + i / 2, wool, 1 + i * 3, wool, 14);
        }
        for (int x = 26; x <= 44; x += 18) {
            fill(x, 1, 3, x, 10, 5, quartz);
            set(x, 11, 4, Blocks.glowstone);
        }
        fill(27, 9, 4, 43, 9, 5, quartz); // balcon
        for (int x = 27; x <= 43; x += 2) set(x, 10, 4, Blocks.fence);
        for (int x = 25; x <= 45; x++) set(x, 7, 5, wool, x % 6);
        // puertas de las torres: las delanteras dan al banquete y a la cocina, las traseras al gran salon
        fill(6, 1, 8, 6, 3, 8, Blocks.air);
        fill(64, 1, 8, 64, 3, 8, Blocks.air);
        fill(8, 1, 75, 10, 3, 76, Blocks.air);
        fill(60, 1, 75, 62, 3, 76, Blocks.air);

        // bodega de pasteles bajo el castillo: se baja desde la despensa y el banquete
        int b = -6;
        room(4, 6, 66, 34, b, 4, Blocks.stonebrick, 0, Blocks.cobblestone, 0);
        for (int x = 14; x <= 54; x += 10) {
            fill(x, b + 1, 7, x, b + 4, 33, Blocks.planks);
            fill(x, b + 1, 18, x, b + 3, 21, Blocks.air);
            set(x - 3, b + 1, 10, Blocks.quartz_block);
            set(x - 3, b + 2, 10, Blocks.cake);
            chest(x + 3, b + 1, 8);
        }
        stairsDown(6, 0, 16, 6, Blocks.oak_stairs, Blocks.planks);
        chest(64, b + 1, 32);

        // piso de fiestas y dormitorios
        room(4, 6, 66, 34, 8, 6, wool, 0, Blocks.planks, 0);
        for (int x = 20; x <= 50; x += 15) {
            fill(x, 9, 7, x, 14, 33, wool, 2);
            doorX(x, 8, 12, 1);
            doorX(x, 8, 28, 1);
        }
        for (int x = 8; x <= 16; x += 4) {
            set(x, 9, 8, wool, 14);
            set(x, 9, 9, wool, 0);
        }
        chest(5, 9, 32);
        fill(26, 9, 18, 30, 9, 22, quartz);
        set(28, 10, 20, Blocks.cake);
        for (int x = 39; x <= 47; x += 4) set(x, 9, 20, Blocks.jukebox);
        chest(64, 9, 32);
        chest(64, 9, 8);
        for (int z = 10; z <= 30; z += 6) {
            fill(4, 11, z, 4, 12, z + 1, Blocks.glass_pane);
            fill(66, 11, z, 66, 12, z + 1, Blocks.glass_pane);
        }
        for (int i = 0; i < 8; i++) {
            fill(63, i + 2, 9 + i, 64, i + 5, 9 + i, Blocks.air);
            fill(63, i + 1, 9 + i, 64, i + 1, 9 + i, Blocks.oak_stairs, 2);
            if (i > 0) fill(63, 1, 9 + i, 64, i, 9 + i, Blocks.planks);
        }

        // gran salon: ventanales, circulo central y guirnaldas (nada en medio del combate)
        for (int z = 46; z <= 68; z += 8) {
            fill(10, 6, z, 10, 9, z + 2, Blocks.stained_glass, 2);
            fill(60, 6, z, 60, 9, z + 2, Blocks.stained_glass, 3);
        }
        for (int x = -8; x <= 8; x++) {
            for (int z = -8; z <= 8; z++) {
                int d = x * x + z * z;
                if (d <= 68) set(35 + x, 0, 57 + z, wool, d > 40 ? 14 : d > 16 ? 0 : 6);
            }
        }
        for (int x = 11; x <= 59; x++) {
            set(x, 10, 39, wool, x % 6);
            set(x, 10, 75, wool, x % 6);
        }
        for (int x = 21; x <= 49; x += 28) {
            for (int z = 47; z <= 67; z += 20) set(x, 0, z, Blocks.glowstone);
        }
        // pastel gigante al fondo y techos de colores
        for (int i = 0; i < 4; i++) {
            fill(30 + i, 1 + i, 73 + i / 2, 40 - i, 1 + i, 75, i % 2 == 0 ? quartz : wool, i % 2 == 0 ? 0 : 6);
            fill(10 + i * 4, 17 + i, 38 + i * 4, 60 - i * 4, 17 + i, 76 - i * 4, wool, i % 2 == 0 ? 14 : 6);
        }
        set(35, 5, 74, Blocks.glowstone);
        chest(12, 1, 74);
        chest(58, 1, 74);
        soldier(28, 1, 12, false);
        soldier(42, 1, 12, true);
        soldier(21, 1, 20, false);
        soldier(49, 1, 18, false);
        soldier(35, 1, 30, false);
        soldier(30, b + 1, 20, false);
        soldier(50, b + 1, 20, true);
        soldier(30, 9, 26, false);
        arenaBoss(new EntityMuffinCat(world), 35, 1, 57, 22, 16);
    }

    private void outpost(int size) {
        Block brick = Blocks.stonebrick;
        int m = size - 1, mid = size / 2;
        fill(0, 0, 0, m, 0, m, brick);
        walls(1, 1, 1, m - 1, 4, m - 1, brick, 0);
        // adarve y almenas
        for (int i = 2; i <= m - 2; i++) {
            set(i, 4, 2, Blocks.planks);
            set(i, 4, m - 2, Blocks.planks);
            set(2, 4, i, Blocks.planks);
            set(m - 2, 4, i, Blocks.planks);
        }
        walls(1, 5, 1, m - 1, 5, m - 1, Blocks.fence, 0);
        fill(mid - 1, 1, 1, mid + 1, 3, 1, Blocks.air);
        for (int i = 6; i <= m - 6; i += 4) {
            set(i, 2, 1, Blocks.air);
            set(1, 2, i, Blocks.air);
            set(m - 1, 2, i, Blocks.air);
        }
        // torres
        for (int tx = 0; tx <= m - 3; tx += m - 3) {
            for (int tz = 0; tz <= m - 3; tz += m - 3) {
                walls(tx, 1, tz, tx + 3, 7, tz + 3, brick, 0);
                fill(tx, 4, tz, tx + 3, 4, tz + 3, Blocks.planks);
                walls(tx, 6, tz, tx + 3, 6, tz + 3, Blocks.iron_bars, 0);
                fill(tx, 8, tz, tx + 3, 8, tz + 3, Blocks.stone_slab, 5);
                int door = tz == 0 ? tz + 3 : tz;
                fill(tx + 1, 5, door, tx + 2, 6, door, Blocks.air);
                fill(tx + 1, 1, door, tx + 2, 2, door, Blocks.air);
            }
        }
        // escaleras al adarve (suben hacia +z)
        for (int i = 0; i < 4; i++) {
            set(3, 1 + i, 6 + i, Blocks.stone_brick_stairs, 2);
            set(m - 3, 1 + i, 6 + i, Blocks.stone_brick_stairs, 2);
            if (i > 0) {
                fill(3, 1, 6 + i, 3, i, 6 + i, brick);
                fill(m - 3, 1, 6 + i, m - 3, i, 6 + i, brick);
            }
        }
        // cuartos al fondo
        walls(5, 1, m - 6, m - 5, 3, m - 2, Blocks.planks, 0);
        fill(5, 4, m - 6, m - 5, 4, m - 2, Blocks.stone_slab, 0);
        fill(mid, 1, m - 6, mid, 3, m - 2, Blocks.planks);
        fill(mid - 2, 1, m - 6, mid - 2, 2, m - 6, Blocks.air);
        fill(mid + 2, 1, m - 6, mid + 2, 2, m - 6, Blocks.air);
        chest(6, 1, m - 3);
        chest(m - 6, 1, m - 3);
        set(mid, 0, mid - 2, Blocks.glowstone);
        soldier(mid - 3, 1, mid - 3, false);
        soldier(mid + 3, 1, mid - 3, false);
        soldier(mid, 1, mid - 1, false);
        soldier(2, 5, mid, true);
        soldier(m - 2, 5, mid, true);
        if (size > 20) {
            soldier(mid, 5, 2, true);
            soldier(mid, 1, 6, false);
        }
    }

    private void shrine() {
        Block brick = Blocks.stonebrick;
        for (int x = 0; x < 13; x++)
            for (int z = 0; z < 13; z++) set(x, 0, z, brick, random.nextInt(3));
        for (int x = 1; x <= 11; x += 5) {
            for (int z = 1; z <= 11; z += 5) {
                if (x == 6 && z == 6) continue;
                fill(x, 1, z, x, 1 + random.nextInt(5), z, brick, random.nextInt(3));
            }
        }
        // camara interior
        walls(4, 1, 4, 8, 3, 8, brick, 2);
        fill(4, 4, 4, 8, 4, 8, Blocks.stone_slab, 5);
        fill(6, 1, 4, 6, 2, 4, Blocks.air);
        fill(5, 1, 2, 7, 1, 2, Blocks.stone_brick_stairs, 2);
        set(6, 1, 2, Blocks.air);
        set(random.nextBoolean() ? 5 : 7, 1, 7, Blocks.web);
        set(6, 0, 6, Blocks.glowstone);
        chest(6, 1, 7);
        // cofre escondido bajo el suelo
        fill(2, -2, 9, 2, -1, 9, Blocks.air);
        chest(2, -2, 9);
    }
}
