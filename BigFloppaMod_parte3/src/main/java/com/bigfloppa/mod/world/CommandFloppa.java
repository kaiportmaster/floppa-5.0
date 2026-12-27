package com.bigfloppa.mod.world;

import net.minecraft.command.CommandBase;
import net.minecraft.command.ICommandSender;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.ChunkCoordinates;

/** /floppa: muestra la estructura mas cercana de cada tipo (para probar). */
public class CommandFloppa extends CommandBase {

    @Override
    public String getCommandName() {
        return "floppa";
    }

    @Override
    public String getCommandUsage(ICommandSender sender) {
        return "/floppa";
    }

    @Override
    public int getRequiredPermissionLevel() {
        return 2;
    }

    @Override
    public void processCommand(ICommandSender sender, String[] args) {
        ChunkCoordinates at = sender.getPlayerCoordinates();
        long seed = sender.getEntityWorld().getSeed();
        Structures.Site[] best = new Structures.Site[Structures.NAMES.length];
        double[] distance = new double[best.length];
        int cx = Math.floorDiv(at.posX, Structures.CELL), cz = Math.floorDiv(at.posZ, Structures.CELL);
        for (int x = cx - 8; x <= cx + 8; x++) {
            for (int z = cz - 8; z <= cz + 8; z++) {
                Structures.Site s = Structures.site(seed, x, z);
                double d = Math.hypot(s.x - at.posX, s.z - at.posZ);
                if (best[s.type] == null || d < distance[s.type]) {
                    best[s.type] = s;
                    distance[s.type] = d;
                }
            }
        }
        for (int i = 0; i < best.length; i++) {
            if (best[i] == null) continue;
            sender.addChatMessage(new ChatComponentText(Structures.NAMES[i] + ": x=" + (best[i].x + best[i].width / 2)
                    + " z=" + (best[i].z - 3)));
        }
    }
}
