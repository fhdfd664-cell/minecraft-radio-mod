package com.radiomod.client;

import com.radiomod.RadioMod;
import com.radiomod.block.TileEntityRadio;
import net.minecraft.client.gui.inventory.GuiContainer;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraftforge.fml.common.network.IGuiHandler;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/**
 * Обработчик GUI — связывает ID GUI с соответствующим экраном
 * GUI ID 0 = Радио
 */
public class RadioGuiHandler implements IGuiHandler {

    @Override
    public Object getServerGuiElement(int id, EntityPlayer player, World world, int x, int y, int z) {
        // На сервере GUI нет (нет Container для этого радио)
        return null;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public Object getClientGuiElement(int id, EntityPlayer player, World world, int x, int y, int z) {
        if (id == 0) {
            TileEntity te = world.getTileEntity(new BlockPos(x, y, z));
            if (te instanceof TileEntityRadio) {
                return new GuiRadio((TileEntityRadio) te);
            }
        }
        return null;
    }
}
