package com.radiomod.proxy;

import com.radiomod.client.RadioAudioManager;
import com.radiomod.client.RadioGuiHandler;
import net.minecraftforge.fml.common.event.FMLInitializationEvent;
import net.minecraftforge.fml.common.event.FMLPostInitializationEvent;
import net.minecraftforge.fml.common.event.FMLPreInitializationEvent;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/**
 * Клиентский прокси — регистрирует рендеры, GUI, аудио движок
 */
@SideOnly(Side.CLIENT)
public class ClientProxy extends CommonProxy {

    @Override
    public void preInit(FMLPreInitializationEvent event) {
        super.preInit(event);
    }

    @Override
    public void init(FMLInitializationEvent event) {
        super.init(event);
        // Регистрируем GUI handler
        net.minecraftforge.fml.common.network.NetworkRegistry.INSTANCE.registerGuiHandler(
            com.radiomod.RadioMod.class, new RadioGuiHandler()
        );
        // Инициализируем аудио менеджер
        RadioAudioManager.getInstance().init();

        // Регистрируем клиентские события (3D звук, отключение)
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.register(new RadioClientEventHandler());
    }

    @Override
    public void postInit(FMLPostInitializationEvent event) {
        super.postInit(event);
    }

    @Override
    public void playRadioStream(String streamUrl, double x, double y, double z, float volume, int radius) {
        RadioAudioManager.getInstance().playStream(streamUrl, x, y, z, volume, radius);
    }

    @Override
    public void stopRadioStream(long posKey) {
        RadioAudioManager.getInstance().stopStream(posKey);
    }

    @Override
    public void updateRadioVolume(long posKey, float volume) {
        RadioAudioManager.getInstance().setVolume(posKey, volume);
    }
}
