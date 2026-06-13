package com.radiomod.proxy;

import net.minecraftforge.fml.common.event.FMLInitializationEvent;
import net.minecraftforge.fml.common.event.FMLPostInitializationEvent;
import net.minecraftforge.fml.common.event.FMLPreInitializationEvent;

/**
 * Серверный прокси — только серверная логика
 */
public class CommonProxy {

    public void preInit(FMLPreInitializationEvent event) {}

    public void init(FMLInitializationEvent event) {}

    public void postInit(FMLPostInitializationEvent event) {}

    /**
     * Воспроизведение звука — только на клиенте
     * На сервере ничего не делаем
     */
    public void playRadioStream(String streamUrl, double x, double y, double z, float volume, int radius) {}

    public void stopRadioStream(long posKey) {}

    public void updateRadioVolume(long posKey, float volume) {}
}
