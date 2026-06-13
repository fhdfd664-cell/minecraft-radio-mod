package com.radiomod.network;

import com.radiomod.RadioMod;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraftforge.fml.common.network.NetworkRegistry;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.SimpleNetworkWrapper;
import net.minecraftforge.fml.relauncher.Side;

/**
 * Реестр всех пакетов мода
 * Пакеты:
 *   0 - Клиент -> Сервер: запрос воспроизведения (URL YouTube)
 *   1 - Сервер -> Клиент: отправка прямого URL потока (Play)
 *   2 - Сервер -> Клиент: остановка воспроизведения
 *   3 - Сервер -> Клиент: изменение громкости
 *   4 - Клиент -> Сервер: запрос остановки
 *   5 - Клиент -> Сервер: изменение громкости/радиуса/повтора
 *   6 - Сервер -> Клиент: сообщение об ошибке
 */
public class RadioPacketHandler {

    public static final SimpleNetworkWrapper CHANNEL =
        NetworkRegistry.INSTANCE.newSimpleChannel(RadioMod.MODID + ":main");

    public static void register() {
        // Клиент -> Сервер
        CHANNEL.registerMessage(PacketRequestPlay.Handler.class,  PacketRequestPlay.class,  0, Side.SERVER);
        CHANNEL.registerMessage(PacketRequestStop.Handler.class,  PacketRequestStop.class,  4, Side.SERVER);
        CHANNEL.registerMessage(PacketSettingsChange.Handler.class, PacketSettingsChange.class, 5, Side.SERVER);

        // Сервер -> Клиент
        CHANNEL.registerMessage(PacketPlayRadio.Handler.class,    PacketPlayRadio.class,    1, Side.CLIENT);
        CHANNEL.registerMessage(PacketStopRadio.Handler.class,    PacketStopRadio.class,    2, Side.CLIENT);
        CHANNEL.registerMessage(PacketVolumeChange.Handler.class, PacketVolumeChange.class, 3, Side.CLIENT);
        CHANNEL.registerMessage(PacketRadioError.Handler.class,   PacketRadioError.class,   6, Side.CLIENT);
    }

    /**
     * Отправить пакет всем клиентам в радиусе вокруг позиции
     */
    public static void sendToAllAround(IMessage packet, World world, BlockPos pos, double radius) {
        if (!(world instanceof WorldServer)) return;
        NetworkRegistry.TargetPoint tp = new NetworkRegistry.TargetPoint(
            world.provider.getDimension(),
            pos.getX(), pos.getY(), pos.getZ(),
            radius
        );
        CHANNEL.sendToAllAround(packet, tp);
    }
}
