package cd4017be.rs_ctr2.api.grid;


import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.RayTraceResult;
import static cd4017be.rs_ctr2.api.grid.GridPart.L_INNER;
import static cd4017be.rs_ctr2.api.grid.GridPart.L_OUTER;
import static cd4017be.rs_ctr2.math.Linalg.*;
import static cd4017be.rs_ctr2.math.MCConv.blockRelVecF;
import static cd4017be.rs_ctr2.math.MCConv.dirVecF;

import java.util.function.Predicate;

import net.minecraft.item.ItemStack;
/**Implemented by the TileEntity that is hosting {@link GridPart}s.
 * @author CD4017BE */
public interface IGridHost extends IGridPortHolder {

	GridPart findPart(Predicate<GridPart> filter);
	Port findPort(GridPart except, short port);
	void removePart(GridPart part);
	boolean addPart(GridPart part);
	void onPartChange();
	void updateBounds();
	void removeIfEmpty();
	void updateNeighbor(EnumFacing d);
	long bounds();
	void updateDisplay();

	@Override
	default Object getHandler(int port) {
		Port p = findPort(null, extPorts().getPort(port));
		return p != null ? p.getHandler() : null;
	}

	@Override
	default void setHandler(int port, Object handler) {
		Port p = findPort(null, extPorts().getPort(port));
		if (p != null) p.setHandler(handler);
	}

	default GridPart getPart(int pos, byte layer) {
		long m = 1L << pos;
		return findPart(p ->
			(p.bounds & m) != 0 && (layer == 0 || layer + p.getLayer() != 0)
		);
	}

	default EnumActionResult onInteract(
		EntityPlayer player, EnumHand hand, RayTraceResult hit
	) {
		partInteract: {
			int pos = target(hit, false);
			if (pos < 0) break partInteract;
			GridPart part = getPart(pos, L_OUTER);
			if (part == null) part = getPart(pos, L_INNER);
			if (part == null) break partInteract;
			EnumActionResult res = part.onInteract(player, hand, hit, pos);
			if (res != EnumActionResult.PASS) return res;
		}
		ItemStack stack = player.getHeldItem(hand == null ? EnumHand.MAIN_HAND : hand);
		return stack.getItem() instanceof IGridItem
			? ((IGridItem)stack.getItem()).onInteract(this, stack, player, hand, hit)
			: EnumActionResult.PASS;
	}

	static int target(RayTraceResult hit, boolean adjacent) {
		float[] vec = sca(3, blockRelVecF(hit.hitVec, hit.getBlockPos()), 4F);
		add(3, vec, dirVecF(hit.sideHit, adjacent ? .5F : -.5F));
		if (!allInRange(3, vec, 0F, 4F)) return -1;
		return (int)vec[0] | (int)vec[1] << 2 | (int)vec[2] << 4;
	}

	/**@param port description of the port (port - 0x111 for other side)
	 * @return adjacent voxel index or -1 if outside grid */
	static int posOfport(int port) {
		if ((port & 0x888) != 0) return -1;
		return port >> 1 & 3 | port >> 3 & 12 | port >> 5 & 48;
	}

}