package cd4017be.rs_ctr2.api.grid;


import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.math.Vec3d;
import javax.annotation.Nullable;

import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumFacing;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

/**Implemented by {@link Item}s that create or interact with {@link GridPart}s.
 * @author CD4017BE */
public interface IGridItem {

	/**@param grid
	 * @param stack
	 * @param player
	 * @param hand used hand or null if left click
	 * @param hit original ray trace hit
	 * @return action result */
	EnumActionResult onInteract(
		IGridHost grid, ItemStack stack, EntityPlayer player,
		EnumHand hand, RayTraceResult hit
	);

	default EnumActionResult placeAndInteract(
		EntityPlayer player, World world, BlockPos clicked, EnumHand hand,
		EnumFacing face, float hitX, float hitY, float hitZ
	) {
		Vec3d hitVec = new Vec3d(clicked.getX() + hitX, clicked.getY() + hitY, clicked.getZ() + hitZ);
		BlockPos pos = new BlockPos(hitVec.add(new Vec3d(face.getDirectionVec()).scale(0.125)));
		TileEntity te = world.getTileEntity(pos);
		if (!(te instanceof IGridHost)) {
			if (!world.getBlockState(pos).getBlock().isReplaceable(world, pos))
				return EnumActionResult.FAIL;
			if (!player.canPlayerEdit(pos, face, player.getHeldItem(hand)))
				return EnumActionResult.FAIL;
			if (!world.setBlockState(pos, GridPart.GRID_HOST_BLOCK, 11))
				return EnumActionResult.FAIL;
			te = world.getTileEntity(pos);
			if (!(te instanceof IGridHost))
				return EnumActionResult.FAIL;
		}
		EnumActionResult r = onInteract(
			(IGridHost)te, player.getHeldItem(hand), player, hand,
			new RayTraceResult(hitVec, face, pos)
		);
		((IGridHost)te).removeIfEmpty();
		return r;
	}

	/**@return a new GridPart for deserialization.
	 * Items that only want to interact with grids
	 * but not represent parts may return null. */
	@Nullable GridPart createPart();

}
