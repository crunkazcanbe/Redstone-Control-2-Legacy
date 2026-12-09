package cd4017be.rs_ctr2.lib.block;

import cd4017be.rs_ctr2.lib.render.model.ModelData;
import net.minecraft.block.material.Material;
import net.minecraft.block.properties.IProperty;
import net.minecraft.block.state.BlockStateContainer;
import net.minecraft.block.state.IBlockState;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;
import net.minecraftforge.common.property.ExtendedBlockState;
import net.minecraftforge.common.property.IExtendedBlockState;
import net.minecraftforge.common.property.IUnlistedProperty;

/**BlockTE whose model gets {@link ModelData} from the TileEntity (1.16 IModelData).
 * @author CD4017BE (1.12 port) */
public class BlockTEModeled<T extends TileEntity> extends BlockTE<T> {

	public interface ITEModel {
		ModelData getModelData();
	}

	public BlockTEModeled(Material material, int flags) {
		super(material, flags);
	}

	@Override
	protected BlockStateContainer createBlockState() {
		return new ExtendedBlockState(this, new IProperty[0], new IUnlistedProperty[] {ModelData.PROPERTY});
	}

	@Override
	public IBlockState getExtendedState(IBlockState state, IBlockAccess world, BlockPos pos) {
		TileEntity te = world.getTileEntity(pos);
		if (te instanceof ITEModel && state instanceof IExtendedBlockState)
			return ((IExtendedBlockState)state).withProperty(ModelData.PROPERTY, ((ITEModel)te).getModelData());
		return state;
	}

}
