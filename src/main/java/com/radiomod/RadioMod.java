package com.radiomod;

import com.radiomod.block.BlockRadio;
import com.radiomod.block.TileEntityRadio;
import com.radiomod.client.RadioAudioManager;
import com.radiomod.network.RadioPacketHandler;
import com.radiomod.proxy.ClientProxy;
import com.radiomod.proxy.CommonProxy;
import net.minecraft.block.Block;
import net.minecraft.item.Item;
import net.minecraft.item.ItemBlock;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.Mod.EventHandler;
import net.minecraftforge.fml.common.SidedProxy;
import net.minecraftforge.fml.common.event.FMLInitializationEvent;
import net.minecraftforge.fml.common.event.FMLPreInitializationEvent;
import net.minecraftforge.fml.common.event.FMLPostInitializationEvent;
import net.minecraftforge.fml.common.registry.GameRegistry;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

@Mod(
    modid = RadioMod.MODID,
    name = RadioMod.NAME,
    version = RadioMod.VERSION,
    acceptedMinecraftVersions = "[1.12.2]"
)
public class RadioMod {

    public static final String MODID   = "radiomod";
    public static final String NAME    = "YouTube Radio Mod";
    public static final String VERSION = "1.0.0";

    public static final Logger LOGGER = LogManager.getLogger(MODID);

    @SidedProxy(
        clientSide = "com.radiomod.proxy.ClientProxy",
        serverSide = "com.radiomod.proxy.CommonProxy"
    )
    public static CommonProxy proxy;

    // Блоки
    public static BlockRadio blockRadio;

    @EventHandler
    public void preInit(FMLPreInitializationEvent event) {
        LOGGER.info("RadioMod preInit начат");

        // Регистрация блока
        blockRadio = new BlockRadio();
        blockRadio.setRegistryName(MODID, "radio_block");
        blockRadio.setUnlocalizedName(MODID + ".radio_block");

        GameRegistry.register(blockRadio);
        GameRegistry.register(new ItemBlock(blockRadio).setRegistryName(blockRadio.getRegistryName()));

        // Регистрация TileEntity
        GameRegistry.registerTileEntity(TileEntityRadio.class, MODID + ":tile_radio");

        // Инициализация сетевых пакетов
        RadioPacketHandler.register();

        proxy.preInit(event);

        LOGGER.info("RadioMod preInit завершён");
    }

    @EventHandler
    public void init(FMLInitializationEvent event) {
        LOGGER.info("RadioMod init начат");
        proxy.init(event);

        // Регистрация рецепта крафта
        registerRecipes();

        LOGGER.info("RadioMod init завершён");
    }

    @EventHandler
    public void postInit(FMLPostInitializationEvent event) {
        proxy.postInit(event);
    }

    private void registerRecipes() {
        // Рецепт: заметка + железо + редстоун + золото = радио
        net.minecraft.item.crafting.CraftingManager.getInstance();
        net.minecraftforge.fml.common.registry.ForgeRegistries.RECIPES.register(
            new net.minecraft.item.crafting.ShapedRecipes(
                "radiomod",
                3, 3,
                new net.minecraft.util.NonNullList<net.minecraft.item.ItemStack>(
                    java.util.Arrays.asList(
                        new net.minecraft.item.ItemStack(net.minecraft.init.Items.IRON_INGOT),
                        new net.minecraft.item.ItemStack(net.minecraft.init.Items.GOLD_INGOT),
                        new net.minecraft.item.ItemStack(net.minecraft.init.Items.IRON_INGOT),
                        new net.minecraft.item.ItemStack(net.minecraft.init.Items.REDSTONE),
                        new net.minecraft.item.ItemStack(net.minecraft.init.Items.NOTE_BLOCK),
                        new net.minecraft.item.ItemStack(net.minecraft.init.Items.REDSTONE),
                        new net.minecraft.item.ItemStack(net.minecraft.init.Blocks.IRON_BLOCK),
                        new net.minecraft.item.ItemStack(net.minecraft.init.Items.IRON_INGOT),
                        new net.minecraft.item.ItemStack(net.minecraft.init.Blocks.IRON_BLOCK)
                    ),
                    net.minecraft.item.ItemStack.EMPTY
                ),
                new net.minecraft.item.ItemStack(blockRadio)
            ).setRegistryName(MODID, "radio_block")
        );
    }
}
