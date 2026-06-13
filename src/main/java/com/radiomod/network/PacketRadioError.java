package com.radiomod.network;

import com.radiomod.RadioMod;
import io.netty.buffer.ByteBuf;
import net.minecraft.client.Minecraft;
import net.minecraft.util.text.TextComponentString;
import net.minecraft.util.text.TextFormatting;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/**
 * Сервер -> Клиент: сообщение об ошибке (yt-dlp не смог получить URL)
 */
public class PacketRadioError implements IMessage {

    private int    x, y, z;
    private String errorMessage;

    public PacketRadioError() {}

    public PacketRadioError(int x, int y, int z, String errorMessage) {
        this.x            = x;
        this.y            = y;
        this.z            = z;
        this.errorMessage = errorMessage;
    }

    @Override
    public void toBytes(ByteBuf buf) {
        buf.writeInt(x);
        buf.writeInt(y);
        buf.writeInt(z);
        byte[] bytes = errorMessage.getBytes(java.nio.charset.StandardCharsets.UTF_8);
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
        errorMessage = new String(bytes, java.nio.charset.StandardCharsets.UTF_8);
    }

    public static class Handler implements IMessageHandler<PacketRadioError, IMessage> {
        @Override
        @SideOnly(Side.CLIENT)
        public IMessage onMessage(PacketRadioError msg, MessageContext ctx) {
            Minecraft.getMinecraft().addScheduledTask(() -> {
                if (Minecraft.getMinecraft().player != null) {
                    Minecraft.getMinecraft().player.sendMessage(
                        new TextComponentString(
                            TextFormatting.RED + "[RadioMod] Ошибка: " + msg.errorMessage
                        )
                    );
                }
            });
            return null;
        }
    }
}
