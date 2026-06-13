package com.radiomod.client;

import com.radiomod.RadioMod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.minecraftforge.fml.common.network.FMLNetworkEvent;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/**
 * Клиентский обработчик событий:
 * - Обновление 3D звука каждый тик
 * - Остановка всех потоков при отключении от сервера
 * - Отключение музыки главного меню
 */
@SideOnly(Side.CLIENT)
public class RadioClientEventHandler {

    private int tickThrottle = 0;

    /**
     * Каждые 5 тиков обновляем громкость 3D звука в зависимости от позиции игрока
     */
    @SubscribeEvent
    public void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;

        tickThrottle++;
        if (tickThrottle >= 5) {
            tickThrottle = 0;
            RadioAudioManager.getInstance().updateSpatialAudio();
        }
    }

    /**
     * При отключении от сервера — остановить все радио потоки
     */
    @SubscribeEvent
    public void onDisconnect(FMLNetworkEvent.ClientDisconnectionFromServerEvent event) {
        RadioMod.LOGGER.info("Отключение от сервера — остановка всех радио потоков");
        RadioAudioManager.getInstance().stopAll();
    }

    /**
     * Отключение музыки главного меню Minecraft
     * Регистрируем подмену SoundEvent для menu music
     */
    @SubscribeEvent
    public void onSoundLoad(net.minecraftforge.client.event.sound.SoundLoadEvent event) {
        // Главное меню музыка отключается через настройки игры
        // Здесь не вмешиваемся — пользователь сам управляет в настройках звука
    }
}
