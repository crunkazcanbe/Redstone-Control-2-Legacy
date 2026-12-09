package cd4017be.rs_ctr2.lib.block;

import cd4017be.rs_ctr2.lib.property.PropertyOrientation;
import cd4017be.rs_ctr2.lib.util.Orientation;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.BlockStateContainer;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.Mirror;
import net.minecraft.util.Rotation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

/**@author CD4017BE (1.12 port: orientation stored in block meta) */
public class OrientedBlock<T extends TileEntity> extends BlockTE<T> {

	private static PropertyOrientation TEMP;
	public final PropertyOrientation orientProp;
	private final Orientation[] values;

	public OrientedBlock(Material m, int flags, PropertyOrientation prop) {
		super(setTemp(m, prop), flags);
		this.orientProp = prop;
		this.values = prop.getAllowedValues().toArray(new Orientation[0]);
		setDefaultState(blockState.getBaseState().withProperty(prop, values[0]));
	}

	private static Material setTemp(Material m, PropertyOrientation prop) {
		TEMP = prop;
		return m;
	}

	@Override
	protected BlockStateContainer createBlockState() {
		return new BlockStateContainer(this, TEMP);
	}

	@Override
	public IBlockState getStateFromMeta(int meta) {
		return getDefaultState().withProperty(orientProp, values[meta % values.length]);
	}

	@Override
	public int getMetaFromState(IBlockState state) {
		Orientation o = state.getValue(orientProp);
		for (int i = 0; i < values.length; i++)
			if (values[i] == o) return i;
		return 0;
	}

	@Override
	public IBlockState getStateForPlacement(
		World world, BlockPos pos, EnumFacing facing, float hitX, float hitY, float hitZ,
		int meta, EntityLivingBase placer
	) {
		return getDefaultState().withProperty(orientProp, orientProp.getPlacementState(placer, facing));
	}

	@Override
	public IBlockState withRotation(IBlockState state, Rotation rot) {
		if (rot == Rotation.NONE) return state;
		int i = state.getValue(orientProp).ordinal();
		Orientation o = Orientation.values()[i & 12 | rot.rotate(i & 3, 4)];
		return orientProp.getAllowedValues().contains(o) ? state.withProperty(orientProp, o) : state;
	}

	@Override
	public IBlockState withMirror(IBlockState state, Mirror mirror) {
		if (mirror == Mirror.NONE) return state;
		int i = state.getValue(orientProp).ordinal();
		Orientation o = Orientation.values()[i & 12 | mirror.mirrorRotation(i & 3, 4)];
		return orientProp.getAllowedValues().contains(o) ? state.withProperty(orientProp, o) : state;
	}

}
