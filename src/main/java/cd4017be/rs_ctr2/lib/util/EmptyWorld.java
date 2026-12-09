package cd4017be.rs_ctr2.lib.util;

import javax.annotation.Nullable;

import net.minecraft.block.state.IBlockState;
import net.minecraft.init.Biomes;
import net.minecraft.init.Blocks;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.WorldType;
import net.minecraft.world.biome.Biome;

/**1.16 EmptyBlockReader stand-in. */
public final class EmptyWorld implements IBlockAccess {

	public static final EmptyWorld INSTANCE = new EmptyWorld();

	@Override @Nullable public TileEntity getTileEntity(BlockPos pos) { return null; }
	@Override public int getCombinedLight(BlockPos pos, int lightValue) { return 0xf000f0; }
	@Override public IBlockState getBlockState(BlockPos pos) { return Blocks.AIR.getDefaultState(); }
	@Override public boolean isAirBlock(BlockPos pos) { return true; }
	@Override public Biome getBiome(BlockPos pos) { return Biomes.PLAINS; }
	@Override public int getStrongPower(BlockPos pos, EnumFacing direction) { return 0; }
	@Override public WorldType getWorldType() { return WorldType.DEFAULT; }
	@Override public boolean isSideSolid(BlockPos pos, EnumFacing side, boolean _default) { return _default; }

}
