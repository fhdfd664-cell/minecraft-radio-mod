package com.radiomod.block;

import com.radiomod.RadioMod;
import net.minecraft.block.BlockContainer;
import net.minecraft.block.SoundType;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

/**
 * Блок радио — контейнер с TileEntity
 */
public class BlockRadio extends BlockContainer {

    public BlockRadio() {
        super(Material.IRON);
        setSoundType(SoundType.METAL);
        setHardness(2.0f);
        setResistance(10.0f);
        setHarvestLevel("pickaxe", 1);
        setLightLevel(0.3f); // небольшое свечение когда включено
    }

    @Override
    public TileEntity createNewTileEntity(World world, int meta) {
        return new TileEntityRadio();
    }

    @Override
    public boolean hasTileEntity(IBlockState state) {
        return true;
    }

    /**
     * При правом клике открываем GUI радио
     */
    @Override
    public boolean onBlockActivated(World world, BlockPos pos, IBlockState state,
                                    EntityPlayer player, EnumHand hand,
                                    EnumFacing facing, float hitX, float hitY, float hitZ) {
        if (!world.isRemote) {
            TileEntity te = world.getTileEntity(pos);
            if (te instanceof TileEntityRadio) {
                // GUI ID = 0
                player.openGui(RadioMod.class, 0, world, pos.getX(), pos.getY(), pos.getZ());
            }
        }
        return true;
    }

    /**
     * При разрушении блока — останавливаем воспроизведение
     */
    @Override
    public void breakBlock(World world, BlockPos pos, IBlockState state) {
        TileEntity te = world.getTileEntity(pos);
        if (te instanceof TileEntityRadio) {
            ((TileEntityRadio) te).stopPlaying(world);
        }
        super.breakBlock(world, pos, state);
    }

    @Override
    public boolean isFullCube(IBlockState state) {
        return false;
    }

    @Override
    public boolean isOpaqueCube(IBlockState state) {
        return false;
    }
}
