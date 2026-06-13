package com.radiomod.network;

import com.radiomod.block.TileEntityRadio;
import io.netty.buffer.ByteBuf;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;

/**
 * Клиент -> Сервер: игрок просит запустить YouTube URL на радио
 */
public class PacketRequestPlay implements IMessage {

    private int    x, y, z;
    private String youtubeUrl;

    public PacketRequestPlay() {}

    public PacketRequestPlay(int x, int y, int z, String youtubeUrl) {
        this.x = x;
        this.y = y;
        this.z = z;
        this.youtubeUrl = youtubeUrl;
    }

    @Override
    public void toBytes(ByteBuf buf) {
        buf.writeInt(x);
        buf.writeInt(y);
        buf.writeInt(z);
        byte[] bytes = youtubeUrl.getBytes(java.nio.charset.StandardCharsets.UTF_8);
        buf.writeInt(bytes.length);
        buf.writeBytes(bytes);
    }

    @Override
    public void fromBytes(ByteBuf buf) {
        x = buf.readInt();
        y = buf.readInt();
        z = buf.readInt();
        int len = buf.readInt();
        byte[] bytes = new byte[len];
        buf.readBytes(bytes);
        youtubeUrl = new String(bytes, java.nio.charset.StandardCharsets.UTF_8);
    }

    public static class Handler implements IMessageHandler<PacketRequestPlay, IMessage> {
        @Override
        public IMessage onMessage(PacketRequestPlay msg, MessageContext ctx) {
            // Выполняем на главном потоке сервера
            ctx.getServerHandler().player.getServerWorld().addScheduledTask(() -> {
                TileEntity te = ctx.getServerHandler().player.world
                    .getTileEntity(new BlockPos(msg.x, msg.y, msg.z));
                if (te instanceof TileEntityRadio) {
                    ((TileEntityRadio) te).startPlaying(msg.youtubeUrl);
                }
            });
            return null;
        }
    }
}
