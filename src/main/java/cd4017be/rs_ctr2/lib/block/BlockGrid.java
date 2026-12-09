package cd4017be.rs_ctr2.lib.block;

import cd4017be.rs_ctr2.lib.render.model.ModelData;
import cd4017be.rs_ctr2.lib.tileentity.Grid;
import net.minecraft.block.SoundType;
import net.minecraft.block.material.Material;
import net.minecraft.block.properties.IProperty;
import net.minecraft.block.state.BlockFaceShape;
import net.minecraft.block.state.BlockStateContainer;
import net.minecraft.block.state.IBlockState;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.BlockRenderLayer;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;
import net.minecraftforge.common.property.ExtendedBlockState;
import net.minecraftforge.common.property.IExtendedBlockState;
import net.minecraftforge.common.property.IUnlistedProperty;

/**Microblock structure host block. grid = not occluding, grid1 = fully sealed (occludes neighbors).
 * @author CD4017BE (1.12 port) */
public class BlockGrid extends BlockTE<Grid> {

	public final boolean opaque;

	public BlockGrid(boolean opaque) {
		super(Material.ROCK, flags(Grid.class));
		this.opaque = opaque;
		setHardness(opaque ? 1.5F : 1.25F);
		setResistance(6F);
		setSoundType(SoundType.STONE);
		setLightOpacity(opaque ? 255 : 0);
		this.fullBlock = opaque;
	}

	@Override
	protected BlockStateContainer createBlockState() {
		return new ExtendedBlockState(this, new IProperty[0], new IUnlistedProperty[] {ModelData.PROPERTY});
	}

	@Override
	public IBlockState getExtendedState(IBlockState state, IBlockAccess world, BlockPos pos) {
		TileEntity te = world.getTileEntity(pos);
		if (te instanceof Grid && state instanceof IExtendedBlockState)
			return ((IExtendedBlockState)state).withProperty(ModelData.PROPERTY, ((Grid)te).getModelData());
		return state;
	}

	/** 1.16: microblock structures drop without the right tool */
	@Override
	public boolean canHarvestBlock(IBlockAccess world, BlockPos pos, net.minecraft.entity.player.EntityPlayer player) {
		return true;
	}

	@Override
	public boolean isOpaqueCube(IBlockState state) {
		return opaque;
	}

	@Override
	public boolean isFullCube(IBlockState state) {
		return opaque;
	}

	@Override
	public boolean isNormalCube(IBlockState state, IBlockAccess world, BlockPos pos) {
		return opaque;
	}

	@Override
	public BlockFaceShape getBlockFaceShape(IBlockAccess world, IBlockState state, BlockPos pos, EnumFacing face) {
		return opaque ? BlockFaceShape.SOLID : BlockFaceShape.UNDEFINED;
	}

	@Override
	public boolean doesSideBlockRendering(IBlockState state, IBlockAccess world, BlockPos pos, EnumFacing face) {
		if (opaque) return true;
		TileEntity te = world.getTileEntity(pos);
		return te instanceof Grid && (((Grid)te).opaque & cd4017be.rs_ctr2.api.grid.GridPart.FACES[face.ordinal()]) == cd4017be.rs_ctr2.api.grid.GridPart.FACES[face.ordinal()];
	}

	@Override
	public boolean canRenderInLayer(IBlockState state, BlockRenderLayer layer) {
		return true;
	}

	@Override
	public BlockRenderLayer getBlockLayer() {
		return BlockRenderLayer.CUTOUT;
	}

}
