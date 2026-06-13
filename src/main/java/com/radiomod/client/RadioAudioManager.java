package com.radiomod.client;

import com.radiomod.RadioMod;
import net.minecraft.client.Minecraft;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import uk.co.caprica.vlcj.binding.LibVlc;
import uk.co.caprica.vlcj.component.AudioMediaPlayerComponent;
import uk.co.caprica.vlcj.discovery.NativeDiscovery;
import uk.co.caprica.vlcj.player.MediaPlayer;
import uk.co.caprica.vlcj.player.MediaPlayerEventAdapter;

import java.util.HashMap;
import java.util.Map;

/**
 * Клиентский менеджер аудио потоков через VLCJ.
 * 
 * Каждое радио в мире имеет свой MediaPlayer идентифицированный по posKey.
 * 3D звук реализован через расчёт громкости по расстоянию от игрока.
 *
 * Требование на клиенте:
 *   - VLC Media Player должен быть установлен (https://www.videolan.org/vlc/)
 *   - Windows: установить VLC x64
 *   - Linux: sudo apt install vlc
 *   - macOS: установить VLC из App Store или сайта
 */
@SideOnly(Side.CLIENT)
public class RadioAudioManager {

    private static RadioAudioManager INSTANCE;

    // posKey -> активный плеер
    private final Map<Long, AudioMediaPlayerComponent> players = new HashMap<>();
    // posKey -> настройки
    private final Map<Long, RadioStreamInfo> streamInfos = new HashMap<>();

    // Найден ли VLC на системе
    private boolean vlcAvailable = false;

    public static RadioAudioManager getInstance() {
        if (INSTANCE == null) INSTANCE = new RadioAudioManager();
        return INSTANCE;
    }

    private RadioAudioManager() {}

    /**
     * Инициализация — поиск нативных библиотек VLC
     */
    public void init() {
        try {
            vlcAvailable = new NativeDiscovery().discover();
            if (vlcAvailable) {
                RadioMod.LOGGER.info("VLC найден: " + LibVlc.INSTANCE.libvlc_get_version());
            } else {
                RadioMod.LOGGER.warn(
                    "VLC не найден! Установите VLC Media Player для работы звука радио. " +
                    "https://www.videolan.org/vlc/"
                );
            }
        } catch (Exception e) {
            RadioMod.LOGGER.error("Ошибка инициализации VLC: " + e.getMessage());
            vlcAvailable = false;
        }
    }

    /**
     * Начать воспроизведение потока на позиции
     *
     * @param streamUrl  Прямой HTTP URL аудио потока (от yt-dlp)
     * @param x, y, z    Позиция блока радио в мире
     * @param baseVolume Громкость 0.0 - 1.0
     * @param radius     Радиус слышимости в блоках
     */
    public void playStream(String streamUrl, double x, double y, double z, float baseVolume, int radius) {
        if (!vlcAvailable) {
            RadioMod.LOGGER.warn("VLC недоступен — воспроизведение невозможно");
            sendClientMessage("Установите VLC для работы радио: videolan.org/vlc");
            return;
        }

        long posKey = blockPosKey(x, y, z);

        // Остановить предыдущий если был
        stopStream(posKey);

        try {
            AudioMediaPlayerComponent component = new AudioMediaPlayerComponent();
            MediaPlayer player = component.getMediaPlayer();

            // Сохранить информацию о потоке
            RadioStreamInfo info = new RadioStreamInfo(streamUrl, x, y, z, baseVolume, radius);
            streamInfos.put(posKey, info);
            players.put(posKey, component);

            // Расчёт начальной громкости с учётом расстояния
            int vlcVolume = calculateVlcVolume(x, y, z, baseVolume, radius);
            player.setVolume(vlcVolume);

            // Слушаем события плеера
            player.addMediaPlayerEventListener(new MediaPlayerEventAdapter() {
                @Override
                public void finished(MediaPlayer mp) {
                    // Повтор если включен
                    if (info.repeat) {
                        mp.playMedia(streamUrl);
                    }
                }

                @Override
                public void error(MediaPlayer mp) {
                    RadioMod.LOGGER.error("Ошибка воспроизведения потока на " + posKey);
                    sendClientMessage("Ошибка воспроизведения радио");
                    stopStream(posKey);
                }
            });

            // Запустить поток
            player.playMedia(streamUrl);
            RadioMod.LOGGER.info("Запущен поток на " + posKey + " громкость=" + vlcVolume);

        } catch (Exception e) {
            RadioMod.LOGGER.error("Ошибка запуска VLC плеера: " + e.getMessage());
            players.remove(posKey);
            streamInfos.remove(posKey);
        }
    }

    /**
     * Остановить воспроизведение на позиции
     */
    public void stopStream(long posKey) {
        AudioMediaPlayerComponent comp = players.remove(posKey);
        streamInfos.remove(posKey);
        if (comp != null) {
            try {
                comp.getMediaPlayer().stop();
                comp.release();
                RadioMod.LOGGER.info("Остановлен поток на " + posKey);
            } catch (Exception e) {
                RadioMod.LOGGER.error("Ошибка остановки: " + e.getMessage());
            }
        }
    }

    /**
     * Обновить громкость потока (без перезапуска)
     */
    public void setVolume(long posKey, float volume) {
        AudioMediaPlayerComponent comp = players.get(posKey);
        RadioStreamInfo info = streamInfos.get(posKey);
        if (comp != null && info != null) {
            info.baseVolume = volume;
            int vlcVolume = calculateVlcVolume(info.x, info.y, info.z, volume, info.radius);
            comp.getMediaPlayer().setVolume(vlcVolume);
        }
    }

    /**
     * Вызывается каждый тик клиента для обновления 3D громкости
     * Нужно вызывать из клиентского тикера
     */
    public void updateSpatialAudio() {
        if (players.isEmpty()) return;

        Minecraft mc = Minecraft.getMinecraft();
        if (mc.player == null) return;

        for (Map.Entry<Long, RadioStreamInfo> entry : streamInfos.entrySet()) {
            long posKey = entry.getKey();
            RadioStreamInfo info = entry.getValue();

            AudioMediaPlayerComponent comp = players.get(posKey);
            if (comp == null) continue;

            int vlcVolume = calculateVlcVolume(info.x, info.y, info.z, info.baseVolume, info.radius);
            comp.getMediaPlayer().setVolume(vlcVolume);
        }
    }

    /**
     * Рассчитать громкость VLC (0-200) с учётом расстояния от игрока
     * VLC volume: 0 = тихо, 100 = нормально, 200 = максимум
     */
    private int calculateVlcVolume(double x, double y, double z, float baseVolume, int radius) {
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.player == null) return 0;

        double px = mc.player.posX;
        double py = mc.player.posY;
        double pz = mc.player.posZ;

        double distance = Math.sqrt(
            Math.pow(px - x, 2) +
            Math.pow(py - y, 2) +
            Math.pow(pz - z, 2)
        );

        if (distance > radius) return 0;

        // Линейное затухание
        double factor = 1.0 - (distance / radius);
        // Применить кривую (квадратный корень для более плавного затухания)
        factor = Math.sqrt(factor);

        // Учесть глобальную настройку звука Minecraft
        float mcMusicVolume = mc.gameSettings.getSoundLevel(
            net.minecraft.client.audio.SoundCategory.MASTER
        );

        int vlcVolume = (int)(factor * baseVolume * mcMusicVolume * 100);
        return Math.max(0, Math.min(200, vlcVolume));
    }

    /**
     * Остановить все потоки (при отключении от сервера)
     */
    public void stopAll() {
        for (Long key : new java.util.ArrayList<>(players.keySet())) {
            stopStream(key);
        }
        RadioMod.LOGGER.info("Все радио потоки остановлены");
    }

    private long blockPosKey(double x, double y, double z) {
        return net.minecraft.util.math.BlockPos.fromLong(
            new net.minecraft.util.math.BlockPos((int)x, (int)y, (int)z).toLong()
        ).toLong();
    }

    private void sendClientMessage(String msg) {
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.player != null) {
            mc.player.sendMessage(
                new net.minecraft.util.text.TextComponentString(
                    net.minecraft.util.text.TextFormatting.AQUA + "[RadioMod] " + msg
                )
            );
        }
    }

    /**
     * Данные о потоке для расчёта 3D звука
     */
    private static class RadioStreamInfo {
        final String streamUrl;
        final double x, y, z;
        float  baseVolume;
        final int radius;
        boolean repeat;

        RadioStreamInfo(String url, double x, double y, double z, float vol, int rad) {
            this.streamUrl = url;
            this.x         = x;
            this.y         = y;
            this.z         = z;
            this.baseVolume = vol;
            this.radius    = rad;
        }
    }
}
