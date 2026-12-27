package com.bigfloppa.mod.client;

import net.minecraft.client.renderer.entity.RenderSnowball;
import net.minecraft.init.Items;

import com.bigfloppa.mod.CommonProxy;
import com.bigfloppa.mod.entity.*;

import cpw.mods.fml.client.registry.RenderingRegistry;

public class ClientProxy extends CommonProxy {

    @Override
    public void registerRenderers() {
        RenderFloppa render = new RenderFloppa();
        RenderingRegistry.registerEntityRenderingHandler(EntityFloppaMinecraft.class, render);
        RenderingRegistry.registerEntityRenderingHandler(EntityBigFloppa.class, render);
        RenderingRegistry.registerEntityRenderingHandler(EntityFloppaCube.class, render);
        RenderingRegistry.registerEntityRenderingHandler(EntityMuffinCat.class, render);
        RenderingRegistry.registerEntityRenderingHandler(EntityFloppaProjectile.class, render);
        RenderingRegistry.registerEntityRenderingHandler(EntityGuardian.class, render);
        RenderingRegistry.registerEntityRenderingHandler(EntityCubeShot.class, render);
        RenderingRegistry.registerEntityRenderingHandler(EntityCubeCopy.class, render);
        RenderingRegistry.registerEntityRenderingHandler(EntityCake.class, new RenderSnowball(Items.cake));
        RenderingRegistry.registerEntityRenderingHandler(EntityCakeLob.class, new RenderSnowball(Items.cake));
        RenderingRegistry.registerEntityRenderingHandler(EntityCreamLob.class, new RenderSnowball(Items.snowball));
        RenderingRegistry.registerEntityRenderingHandler(EntityHealCake.class, render);
        RenderingRegistry.registerEntityRenderingHandler(EntityMiniMuffin.class, render);
    }
}
