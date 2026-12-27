package com.bigfloppa.mod;

import net.minecraft.block.Block;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraftforge.common.DimensionManager;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.config.Configuration;

import com.bigfloppa.mod.block.BlockEnergyDevice;
import com.bigfloppa.mod.block.BlockFloppaPortal;
import com.bigfloppa.mod.entity.*;
import com.bigfloppa.mod.item.*;
import com.bigfloppa.mod.world.CommandFloppa;
import com.bigfloppa.mod.world.OutpostSpawner;
import com.bigfloppa.mod.world.WorldProviderFloppa;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.Mod;
import cpw.mods.fml.common.SidedProxy;
import cpw.mods.fml.common.event.FMLInitializationEvent;
import cpw.mods.fml.common.event.FMLPreInitializationEvent;
import cpw.mods.fml.common.event.FMLServerStartingEvent;
import cpw.mods.fml.common.registry.EntityRegistry;
import cpw.mods.fml.common.registry.GameRegistry;

@Mod(modid = FloppaMod.MODID, name = "Big Floppa Mod", version = "0.2", acceptedMinecraftVersions = "[1.7.10]")
public class FloppaMod {

    public static final String MODID = "floppamod";

    @Mod.Instance(MODID)
    public static FloppaMod instance;

    @SidedProxy(clientSide = "com.bigfloppa.mod.client.ClientProxy", serverSide = "com.bigfloppa.mod.CommonProxy")
    public static CommonProxy proxy;

    public static int dimensionId = 42;
    public static Block portal, energyDevice;
    public static Item sword, staff, fur, cubeArmor;

    public static final CreativeTabs TAB = new CreativeTabs(MODID) {
        @Override
        public Item getTabIconItem() {
            return fur;
        }
    };

    @Mod.EventHandler
    public void preInit(FMLPreInitializationEvent event) {
        Configuration config = new Configuration(event.getSuggestedConfigurationFile());
        config.load();
        dimensionId = config.get("general", "dimensionId", 42).getInt();
        config.save();

        portal = new BlockFloppaPortal();
        GameRegistry.registerBlock(portal, "floppa_portal");
        energyDevice = new BlockEnergyDevice().setBlockName("energy_device").setCreativeTab(TAB);
        GameRegistry.registerBlock(energyDevice, "energy_device");

        sword = register(new ItemFloppaSword(), "big_floppa_sword");
        staff = register(new ItemCakeStaff(), "cake_staff");
        fur = register(new Item(), "floppa_fur");
        cubeArmor = register(new Item().setMaxStackSize(1), "cube_armor");
    }

    private static Item register(Item item, String name) {
        item.setUnlocalizedName(name).setTextureName(MODID + ":" + name).setCreativeTab(TAB);
        GameRegistry.registerItem(item, name);
        return item;
    }

    @Mod.EventHandler
    public void init(FMLInitializationEvent event) {
        DimensionManager.registerProviderType(dimensionId, WorldProviderFloppa.class, false);
        DimensionManager.registerDimension(dimensionId, dimensionId);
        MinecraftForge.EVENT_BUS.register(new PortalActivator());
        FMLCommonHandler.instance().bus().register(new SwordProtection());
        FMLCommonHandler.instance().bus().register(new CompanionTravel());
        FMLCommonHandler.instance().bus().register(new OutpostSpawner());

        GameRegistry.addRecipe(new ItemStack(cubeArmor), "FIF", "F F", "FIF", 'F', fur, 'I', Items.iron_ingot);

        int id = 0;
        entity(EntityFloppaMinecraft.class, "FloppaMinecraft", id++);
        entity(EntityBigFloppa.class, "BigFloppa", id++);
        entity(EntityFloppaCube.class, "FloppaCube", id++);
        entity(EntityMuffinCat.class, "MuffinCat", id++);
        entity(EntityFloppaProjectile.class, "FloppaProjectile", id++);
        entity(EntityCake.class, "Cake", id++);
        entity(EntityGuardian.class, "Guardian", id++);
        entity(EntityCubeShot.class, "CubeShot", id++);
        entity(EntityCubeCopy.class, "CubeCopy", id++);
        entity(EntityCakeLob.class, "CakeLob", id++);
        entity(EntityCreamLob.class, "CreamLob", id++);
        entity(EntityHealCake.class, "HealCake", id++);
        entity(EntityMiniMuffin.class, "MiniMuffin", id++);
        proxy.registerRenderers();
    }

    private void entity(Class<? extends net.minecraft.entity.Entity> type, String name, int id) {
        EntityRegistry.registerModEntity(type, name, id, this, 80, 1, true);
    }

    @Mod.EventHandler
    public void serverStarting(FMLServerStartingEvent event) {
        event.registerServerCommand(new CommandFloppa());
    }
}
