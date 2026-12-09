package cd4017be.rs_ctr2.item;


import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.RayTraceResult;
import cd4017be.rs_ctr2.api.grid.IGridHost;
import cd4017be.rs_ctr2.lib.item.GridItem;
import cd4017be.rs_ctr2.part.MultiBlock;

import java.util.function.IntFunction;
import net.minecraft.item.*;
import net.minecraft.util.*;
/**
 * @author CD4017BE */
public class MultiblockItem<T extends MultiBlock<T>> extends GridItem {

	private final IntFunction<T> factory;

	public MultiblockItem(Properties p, IntFunction<T> factory) {
		super(p);
		this.factory = factory;
	}

	@Override
	public T createPart() {
		return factory.apply(-1);
	}

	@Override
	public EnumActionResult onInteract(
		IGridHost grid, ItemStack stack, EntityPlayer player,
		EnumHand hand, RayTraceResult hit
	) {
		if (hand == null) return EnumActionResult.PASS;
		int pos = IGridHost.target(hit, true);
		if (pos < 0) return EnumActionResult.PASS;
		if (player.world.isRemote) return EnumActionResult.SUCCESS;
		
		T part = factory.apply(pos);
		T other = part.findAdjacent(grid, part.bounds);
		if (!(other != null ? other.addVoxel(pos) : grid.addPart(part)))
			return EnumActionResult.FAIL;
		if (!player.isCreative()) stack.shrink(1);
		return EnumActionResult.SUCCESS;
	}

}
