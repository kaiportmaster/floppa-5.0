package com.bigfloppa.mod;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;

import com.bigfloppa.mod.entity.EntityGuardian;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;

public class SwordProtection {

    private final Map<UUID, EntityGuardian[]> active = new HashMap<UUID, EntityGuardian[]>();

    @SubscribeEvent
    public void onTick(TickEvent.PlayerTickEvent event) {
        EntityPlayer player = event.player;
        if (event.phase != TickEvent.Phase.END || player.worldObj.isRemote) return;
        EntityGuardian[] list = active.get(player.getUniqueID());
        if (!EntityGuardian.shouldProtect(player)) {
            if (list != null) {
                for (EntityGuardian g : list) g.setDead();
                active.remove(player.getUniqueID());
                PotionEffect effect = player.getActivePotionEffect(Potion.regeneration);
                if (effect != null && effect.getIsAmbient()) player.removePotionEffect(Potion.regeneration.id);
            }
            return;
        }
        if (list == null || list[0].isDead || list[0].worldObj != player.worldObj) {
            if (list != null) for (EntityGuardian g : list) g.setDead();
            list = new EntityGuardian[4];
            for (int i = 0; i < 4; i++) {
                list[i] = new EntityGuardian(player.worldObj, player, i);
                player.worldObj.spawnEntityInWorld(list[i]);
            }
            active.put(player.getUniqueID(), list);
            player.worldObj.playSoundAtEntity(player, "floppamod:sword.shield", 1.0F, 1.0F);
        }
        PotionEffect effect = player.getActivePotionEffect(Potion.regeneration);
        if (effect == null || effect.getDuration() < 20) {
            player.addPotionEffect(new PotionEffect(Potion.regeneration.id, 100, 0, true));
        }
    }
}
