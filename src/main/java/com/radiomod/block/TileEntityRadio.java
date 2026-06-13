package com.radiomod.block;

import com.radiomod.RadioMod;
import com.radiomod.network.PacketStopRadio;
import com.radiomod.network.RadioPacketHandler;
import io.netty.buffer.ByteBuf;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.NetworkManager;
import net.minecraft.network.play.server.SPacketUpdateTileEntity;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.ITickable;
import net.minecraft.world.World;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;

/**
 * TileEntity радио — хранит состояние, URL, громкость, радиус
 */
public class TileEntityRadio extends TileEntity implements ITickable {

    // Состояние
    private boolean isPlaying = false;
    private String youtubeUrl = "";
    private String streamUrl  = "";    // прямой URL от yt-dlp (получает сервер)
    private float  volume     = 1.0f;
    private int    radius     = 32;    // радиус слышимости в блоках
    private boolean repeat    = false;
    private boolean waitingForStream = false; // ждём ответа от yt-dlp

    // Для 3D затухания звука — тик каждые 2 секунды
    private int tickCounter = 0;

    // Уникальный ключ позиции (для аудио менеджера на клиенте)
    public long getPosKey() {
        return pos.toLong();
    }

    // ===================== NBT сохранение =====================

    @Override
    public NBTTagCompound writeToNBT(NBTTagCompound compound) {
        super.writeToNBT(compound);
        compound.setBoolean("isPlaying",  isPlaying);
        compound.setString ("youtubeUrl", youtubeUrl);
        compound.setString ("streamUrl",  streamUrl);
        compound.setFloat  ("volume",     volume);
        compound.setInteger("radius",     radius);
        compound.setBoolean("repeat",     repeat);
        return compound;
    }

    @Override
    public void readFromNBT(NBTTagCompound compound) {
        super.readFromNBT(compound);
        isPlaying  = compound.getBoolean("isPlaying");
        youtubeUrl = compound.getString ("youtubeUrl");
        streamUrl  = compound.getString ("streamUrl");
        volume     = compound.getFloat  ("volume");
        radius     = compound.getInteger("radius");
        repeat     = compound.getBoolean("repeat");
    }

    // ===================== Синхронизация с клиентом =====================

    @Override
    public SPacketUpdateTileEntity getUpdatePacket() {
        return new SPacketUpdateTileEntity(pos, 1, getUpdateTag());
    }

    @Override
    public NBTTagCompound getUpdateTag() {
        return writeToNBT(new NBTTagCompound());
    }

    @Override
    public void onDataPacket(NetworkManager net, SPacketUpdateTileEntity pkt) {
        readFromNBT(pkt.getNbtCompound());
    }

    // ===================== Тик логика =====================

    @Override
    public void update() {
        if (world.isRemote) return; // только сервер

        tickCounter++;
        // Каждые 20 тиков (1 сек) обновляем клиентов
        if (isPlaying && tickCounter % 20 == 0) {
            tickCounter = 0;
            // Синхронизируем tile entity всем игрокам рядом
            world.markBlockRangeForRenderUpdate(pos, pos);
            world.notifyBlockUpdate(pos, world.getBlockState(pos), world.getBlockState(pos), 3);
        }
    }

    // ===================== Управление воспроизведением =====================

    /**
     * Вызывается когда пользователь нажал Play в GUI
     * Сервер запускает yt-dlp и потом отправит PacketStreamReady клиентам
     */
    public void startPlaying(String youtubeUrl) {
        this.youtubeUrl = youtubeUrl;
        this.isPlaying  = true;
        this.waitingForStream = true;
        markDirty();

        RadioMod.LOGGER.info("Запуск радио: " + youtubeUrl + " на позиции " + pos);

        // Запускаем асинхронное извлечение URL на сервере
        com.radiomod.server.YtDlpExtractor.extractAsync(
            youtubeUrl,
            (url) -> onStreamUrlReady(url),
            (err) -> onStreamError(err)
        );
    }

    /**
     * Вызывается когда yt-dlp вернул прямой URL потока
     */
    private void onStreamUrlReady(String url) {
        this.streamUrl = url;
        this.waitingForStream = false;
        markDirty();

        RadioMod.LOGGER.info("Получен stream URL для " + pos + ": " + url.substring(0, Math.min(80, url.length())) + "...");

        // Отправить всем клиентам рядом пакет с URL потока
        com.radiomod.network.PacketPlayRadio packet = new com.radiomod.network.PacketPlayRadio(
            pos.getX(), pos.getY(), pos.getZ(),
            url,
            volume,
            radius
        );
        RadioPacketHandler.sendToAllAround(packet, world, pos, radius + 32);
    }

    private void onStreamError(String error) {
        this.isPlaying = false;
        this.waitingForStream = false;
        markDirty();
        RadioMod.LOGGER.error("Ошибка yt-dlp: " + error);

        // Уведомить игроков рядом об ошибке
        com.radiomod.network.PacketRadioError errPacket = new com.radiomod.network.PacketRadioError(
            pos.getX(), pos.getY(), pos.getZ(), error
        );
        RadioPacketHandler.sendToAllAround(errPacket, world, pos, 64);
    }

    public void stopPlaying(World world) {
        this.isPlaying  = false;
        this.streamUrl  = "";
        markDirty();

        // Отправить пакет остановки всем клиентам
        PacketStopRadio stopPacket = new PacketStopRadio(pos.getX(), pos.getY(), pos.getZ());
        RadioPacketHandler.sendToAllAround(stopPacket, world, pos, radius + 32);
    }

    // ===================== Геттеры/Сеттеры =====================

    public boolean isPlaying()       { return isPlaying; }
    public boolean isWaiting()       { return waitingForStream; }
    public String  getYoutubeUrl()   { return youtubeUrl; }
    public String  getStreamUrl()    { return streamUrl; }
    public float   getVolume()       { return volume; }
    public int     getRadius()       { return radius; }
    public boolean isRepeat()        { return repeat; }

    public void setVolume(float v) {
        this.volume = Math.max(0f, Math.min(1f, v));
        markDirty();

        // Обновить громкость у клиентов без перезапуска
        if (isPlaying && !streamUrl.isEmpty()) {
            com.radiomod.network.PacketVolumeChange volPacket = new com.radiomod.network.PacketVolumeChange(
                pos.getX(), pos.getY(), pos.getZ(), this.volume
            );
            RadioPacketHandler.sendToAllAround(volPacket, world, pos, radius + 32);
        }
    }

    public void setRadius(int r) {
        this.radius = Math.max(4, Math.min(128, r));
        markDirty();
    }

    public void setRepeat(boolean r) {
        this.repeat = r;
        markDirty();
    }
}
