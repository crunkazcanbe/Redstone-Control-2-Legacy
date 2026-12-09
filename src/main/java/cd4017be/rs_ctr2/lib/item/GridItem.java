package cd4017be.rs_ctr2.lib.item;

import cd4017be.rs_ctr2.api.grid.IGridHost;
import cd4017be.rs_ctr2.api.grid.IGridItem;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;

/**@author CD4017BE (1.12 port) */
public abstract class GridItem extends DocumentedItem implements IGridItem {

	public GridItem(Properties p) {
		super(p);
	}

	@Override
	public EnumActionResult onItemUse(
		EntityPlayer player, World world, BlockPos pos, EnumHand hand,
		EnumFacing facing, float hitX, float hitY, float hitZ
	) {
		return placeAndInteract(player, world, pos, hand, facing, hitX, hitY, hitZ);
	}

	@Override
	public boolean doesSneakBypassUse(ItemStack stack, IBlockAccess world, BlockPos pos, EntityPlayer player) {
		return world.getTileEntity(pos) instanceof IGridHost;
	}

	@Override
	public boolean canDestroyBlockInCreative(World world, BlockPos pos, ItemStack stack, EntityPlayer player) {
		return !(world.getTileEntity(pos) instanceof IGridHost);
	}

}
