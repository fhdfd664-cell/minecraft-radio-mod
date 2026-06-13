package com.radiomod.network;

import com.radiomod.block.TileEntityRadio;
import io.netty.buffer.ByteBuf;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;

/**
 * Клиент -> Сервер: запрос остановки
 */
public class PacketRequestStop implements IMessage {

    private int x, y, z;

    public PacketRequestStop() {}

    public PacketRequestStop(int x, int y, int z) {
        this.x = x;
        this.y = y;
        this.z = z;
    }

    @Override
    public void toBytes(ByteBuf buf) {
        buf.writeInt(x);
        buf.writeInt(y);
        buf.writeInt(z);
    }

    @Override
    public void fromBytes(ByteBuf buf) {
        x = buf.readInt();
        y = buf.readInt();
        z = buf.readInt();
    }

    public static class Handler implements IMessageHandler<PacketRequestStop, IMessage> {
        @Override
        public IMessage onMessage(PacketRequestStop msg, MessageContext ctx) {
            ctx.getServerHandler().player.getServerWorld().addScheduledTask(() -> {
                TileEntity te = ctx.getServerHandler().player.world
                    .getTileEntity(new BlockPos(msg.x, msg.y, msg.z));
                if (te instanceof TileEntityRadio) {
                    ((TileEntityRadio) te).stopPlaying(ctx.getServerHandler().player.world);
                }
            });
            return null;
        }
    }
}
