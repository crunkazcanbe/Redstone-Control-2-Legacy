package cd4017be.rs_ctr2.lib.render.model;

import javax.annotation.Nullable;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/**Items that supply {@link ModelData} for their {@link TileEntityModel}.
 * @author CD4017BE */
public interface IModelDataItem {

	/**@return model data or null */
	@SideOnly(Side.CLIENT)
	ModelData getModelData(ItemStack stack, @Nullable World world, @Nullable EntityLivingBase entity);

}
