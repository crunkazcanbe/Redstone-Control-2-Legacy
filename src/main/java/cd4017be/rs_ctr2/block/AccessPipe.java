package cd4017be.rs_ctr2.block;

import cd4017be.rs_ctr2.Content;
import net.minecraft.block.Block;
import net.minecraft.block.SoundType;
import net.minecraft.block.material.Material;
import net.minecraft.block.properties.PropertyDirection;
import net.minecraft.block.state.BlockFaceShape;
import net.minecraft.block.state.BlockStateContainer;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;

/**Block Interaction Pipe segment (extended/retracted by the Interaction Pipe Driver).
 * @author CD4017BE (1.12 port) */
public class AccessPipe extends Block {

	public static final PropertyDirection BACK = PropertyDirection.create("back");

	public AccessPipe() {
		super(Material.ROCK);
		setHardness(50F);
		setResistance(1200F);
		setSoundType(SoundType.STONE);
		setHarvestLevel("pickaxe", 3);
		setDefaultState(blockState.getBaseState().withProperty(BACK, EnumFacing.SOUTH));
	}

	@Override
	protected BlockStateContainer createBlockState() {
		return new BlockStateContainer(this, BACK);
	}

	@Override
	public IBlockState getStateFromMeta(int meta) {
		return getDefaultState().withProperty(BACK, EnumFacing.getFront(meta));
	}

	@Override
	public int getMetaFromState(IBlockState state) {
		return state.getValue(BACK).getIndex();
	}

	@Override
	public IBlockState getStateForPlacement(
		World world, BlockPos pos, EnumFacing facing, float hitX, float hitY, float hitZ, int meta, EntityLivingBase placer
	) {
		return getDefaultState().withProperty(BACK, facing.getOpposite());
	}

	@Override
	public AxisAlignedBB getBoundingBox(IBlockState state, IBlockAccess world, BlockPos pos) {
		double x0 = .25, y0 = .25, z0 = .25, x1 = .75, y1 = .75, z1 = .75;
		switch(state.getValue(BACK)) {
		case DOWN: y0 = 0; break;
		case UP: y1 = 1; break;
		case NORTH: z0 = 0; break;
		case SOUTH: z1 = 1; break;
		case WEST: x0 = 0; break;
		default: x1 = 1; break;
		}
		return new AxisAlignedBB(x0, y0, z0, x1, y1, z1);
	}

	@Override
	public boolean isOpaqueCube(IBlockState state) {
		return false;
	}

	@Override
	public boolean isFullCube(IBlockState state) {
		return false;
	}

	@Override
	public BlockFaceShape getBlockFaceShape(IBlockAccess world, IBlockState state, BlockPos pos, EnumFacing face) {
		return BlockFaceShape.UNDEFINED;
	}

	public boolean validSource(IBlockState state) {
		Block block = state.getBlock();
		return block == this || block == Content.PIPE_CONTROLLER;
	}

	public boolean canSurvive(IBlockState state, IBlockAccess world, BlockPos pos) {
		return validSource(world.getBlockState(pos.offset(state.getValue(BACK))));
	}

	@Override
	public void neighborChanged(IBlockState state, World world, BlockPos pos, Block block, BlockPos fromPos) {
		if (!canSurvive(state, world, pos))
			world.scheduleUpdate(pos, this, 1);
	}

	@Override
	public void updateTick(World world, BlockPos pos, IBlockState state, java.util.Random rand) {
		if (!canSurvive(state, world, pos)) world.destroyBlock(pos, true);
	}

}
