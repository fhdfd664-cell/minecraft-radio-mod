package com.radiomod.network;

import com.radiomod.RadioMod;
import com.radiomod.proxy.ClientProxy;
import io.netty.buffer.ByteBuf;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/**
 * Сервер -> Клиент: отправить прямой URL аудио потока для воспроизведения
 */
public class PacketPlayRadio implements IMessage {

    private int    x, y, z;
    private String streamUrl;
    private float  volume;
    private int    radius;

    public PacketPlayRadio() {}

    public PacketPlayRadio(int x, int y, int z, String streamUrl, float volume, int radius) {
        this.x         = x;
        this.y         = y;
        this.z         = z;
        this.streamUrl = streamUrl;
        this.volume    = volume;
        this.radius    = radius;
    }

    @Override
    public void toBytes(ByteBuf buf) {
        buf.writeInt(x);
        buf.writeInt(y);
        buf.writeInt(z);
        byte[] bytes = streamUrl.getBytes(java.nio.charset.StandardCharsets.UTF_8);
        buf.writeInt(bytes.length);
        buf.writeBytes(bytes);
        buf.writeFloat(volume);
        buf.writeInt(radius);
    }

    @Override
    public void fromBytes(ByteBuf buf) {
        x = buf.readInt();
        y = buf.readInt();
        z = buf.readInt();
        int len = buf.readInt();
        byte[] bytes = new byte[len];
        buf.readBytes(bytes);
        streamUrl = new String(bytes, java.nio.charset.StandardCharsets.UTF_8);
        volume = buf.readFloat();
        radius = buf.readInt();
    }

    public static class Handler implements IMessageHandler<PacketPlayRadio, IMessage> {
        @Override
        @SideOnly(Side.CLIENT)
        public IMessage onMessage(PacketPlayRadio msg, MessageContext ctx) {
            net.minecraft.client.Minecraft.getMinecraft().addScheduledTask(() -> {
                RadioMod.proxy.playRadioStream(
                    msg.streamUrl,
                    msg.x + 0.5, msg.y + 0.5, msg.z + 0.5,
                    msg.volume,
                    msg.radius
                );
            });
            return null;
        }
    }
}
