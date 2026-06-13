package com.radiomod.network;

import com.radiomod.block.TileEntityRadio;
import io.netty.buffer.ByteBuf;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;

/**
 * Клиент -> Сервер: изменить настройки (громкость, радиус, повтор)
 */
public class PacketSettingsChange implements IMessage {

    private int     x, y, z;
    private float   volume;
    private int     radius;
    private boolean repeat;

    public PacketSettingsChange() {}

    public PacketSettingsChange(int x, int y, int z, float volume, int radius, boolean repeat) {
        this.x      = x;
        this.y      = y;
        this.z      = z;
        this.volume = volume;
        this.radius = radius;
        this.repeat = repeat;
    }

    @Override
    public void toBytes(ByteBuf buf) {
        buf.writeInt(x);
        buf.writeInt(y);
        buf.writeInt(z);
        buf.writeFloat(volume);
        buf.writeInt(radius);
        buf.writeBoolean(repeat);
    }

    @Override
    public void fromBytes(ByteBuf buf) {
        x      = buf.readInt();
        y      = buf.readInt();
        z      = buf.readInt();
        volume = buf.readFloat();
        radius = buf.readInt();
        repeat = buf.readBoolean();
    }

    public static class Handler implements IMessageHandler<PacketSettingsChange, IMessage> {
        @Override
        public IMessage onMessage(PacketSettingsChange msg, MessageContext ctx) {
            ctx.getServerHandler().player.getServerWorld().addScheduledTask(() -> {
                TileEntity te = ctx.getServerHandler().player.world
                    .getTileEntity(new BlockPos(msg.x, msg.y, msg.z));
                if (te instanceof TileEntityRadio) {
                    TileEntityRadio radio = (TileEntityRadio) te;
                    radio.setVolume(msg.volume);
                    radio.setRadius(msg.radius);
                    radio.setRepeat(msg.repeat);
                }
            });
            return null;
        }
    }
}
