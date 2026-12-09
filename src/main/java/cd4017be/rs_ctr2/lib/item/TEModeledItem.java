package cd4017be.rs_ctr2.lib.item;

import cd4017be.rs_ctr2.lib.block.BlockTE;
import cd4017be.rs_ctr2.lib.render.model.IModelDataItem;
import cd4017be.rs_ctr2.lib.render.model.ModelData;
import cd4017be.rs_ctr2.lib.render.model.ModelDataItemOverride;
import cd4017be.rs_ctr2.lib.tileentity.Grid;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/**@author CD4017BE (1.12 port) */
public class TEModeledItem extends DocumentedBlockItem implements IModelDataItem {

	public TEModeledItem(BlockTE<?> id, DocumentedItem.Properties p) {
		super(id, p);
	}

	/**@return new TileEntity loaded from stack nbt */
	@SuppressWarnings("unchecked")
	public <T extends TileEntity> T tileEntity(ItemStack stack) {
		BlockTE<T> block = (BlockTE<T>)getBlock();
		T te = block.tileType.get();
		NBTTagCompound nbt = stack.getOrCreateSubCompound(BlockTE.TE_TAG).copy();
		nbt.setInteger("x", 0);
		nbt.setInteger("y", 0);
		nbt.setInteger("z", 0);
		te.readFromNBT(nbt);
		return te;
	}

	@Override
	@SideOnly(Side.CLIENT)
	public ModelData getModelData(ItemStack stack, World world, EntityLivingBase entity) {
		NBTTagCompound nbt = stack.getSubCompound(BlockTE.TE_TAG);
		if (nbt == null) return null;
		return ModelDataItemOverride.getCached(
			nbt.getInteger("hash"), ()-> {
				TileEntity te = tileEntity(stack);
				return te instanceof Grid ? ((Grid)te).getModelData() : null;
			}
		);
	}

}
