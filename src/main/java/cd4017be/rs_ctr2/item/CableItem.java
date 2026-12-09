package cd4017be.rs_ctr2.item;


import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.RayTraceResult;
import cd4017be.rs_ctr2.api.grid.GridPart;
import cd4017be.rs_ctr2.api.grid.IGridHost;
import cd4017be.rs_ctr2.api.grid.IPortHolder.Port;
import cd4017be.rs_ctr2.lib.item.GridItem;
import cd4017be.rs_ctr2.part.Cable;

import static cd4017be.rs_ctr2.math.Linalg.*;
import static cd4017be.rs_ctr2.math.MCConv.blockRelVecF;
import static net.minecraft.util.EnumFacing.getFacingFromVector;

import net.minecraft.item.ItemStack;
/**@author CD4017BE */
public class CableItem extends GridItem {

	final int type;

	public CableItem(Properties p, int type) {
		super(p);
		this.type = type;
	}

	@Override
	public EnumActionResult onInteract(
		IGridHost grid, ItemStack stack, EntityPlayer player, EnumHand hand, RayTraceResult hit
	) {
		if (hand == null) return EnumActionResult.PASS;
		int pos = IGridHost.target(hit, true);
		if (pos < 0) return EnumActionResult.PASS;
		if (player.world.isRemote) return EnumActionResult.SUCCESS;
		//position
		EnumFacing d0 = hit.sideHit, d;
		if (player.isSneaking()) {
			float[] vec = sca(3, blockRelVecF(hit.hitVec, hit.getBlockPos()), 4F);
			sub(3, vec, (pos & 3) + .5F, (pos >> 2 & 3) + .5F, (pos >> 4 & 3) + .5F);
			vec[d0.getAxis().ordinal()] = 0;
			if (lenSq(3, vec) < .0625F) d = d0;
			else d = getFacingFromVector(vec[0], vec[1], vec[2]);
		} else d = cd4017be.rs_ctr2.lib.util.Utils.orderedByNearest(player)[5];
		Cable part = new Cable(pos, d0.getOpposite(), d, type);
		//merge with existing wires:
		Port p0 = grid.findPort(part, part.ports[0]);
		Port p1 = grid.findPort(part, part.ports[1]);
		if (p0 != null) part.merge((GridPart)p0.host);
		if (p1 != null) part.merge((GridPart)p1.host);
		part.addTo(grid);
		if (!player.isCreative()) stack.shrink(1);
		return EnumActionResult.SUCCESS;
	}

	@Override
	public GridPart createPart() {
		Cable c = new Cable();
		c.ports[0] = c.ports[1] = (short)(type << 12);
		return c;
	}

}
