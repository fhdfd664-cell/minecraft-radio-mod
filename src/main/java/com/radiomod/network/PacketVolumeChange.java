package com.radiomod.network;

import com.radiomod.RadioMod;
import io.netty.buffer.ByteBuf;
import net.minecraft.util.math.BlockPos;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/**
 * Сервер -> Клиент: обновить громкость без перезапуска потока
 */
public class PacketVolumeChange implements IMessage {

    private int   x, y, z;
    private float volume;

    public PacketVolumeChange() {}

    public PacketVolumeChange(int x, int y, int z, float volume) {
        this.x      = x;
        this.y      = y;
        this.z      = z;
        this.volume = volume;
    }

    @Override
    public void toBytes(ByteBuf buf) {
        buf.writeInt(x);
        buf.writeInt(y);
        buf.writeInt(z);
        buf.writeFloat(volume);
    }

    @Override
    public void fromBytes(ByteBuf buf) {
        x      = buf.readInt();
        y      = buf.readInt();
        z      = buf.readInt();
        volume = buf.readFloat();
    }

    public static class Handler implements IMessageHandler<PacketVolumeChange, IMessage> {
        @Override
        @SideOnly(Side.CLIENT)
        public IMessage onMessage(PacketVolumeChange msg, MessageContext ctx) {
            net.minecraft.client.Minecraft.getMinecraft().addScheduledTask(() -> {
                long key = new BlockPos(msg.x, msg.y, msg.z).toLong();
                RadioMod.proxy.updateRadioVolume(key, msg.volume);
            });
            return null;
        }
    }
}
