package cd4017be.rs_ctr2.item;


import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.RayTraceResult;
import static cd4017be.rs_ctr2.math.Linalg.sca;
import static cd4017be.rs_ctr2.math.Linalg.sub;
import static cd4017be.rs_ctr2.math.MCConv.blockRelVecF;
import static net.minecraft.util.EnumFacing.getFacingFromVector;

import java.util.function.Supplier;

import cd4017be.rs_ctr2.Main;
import cd4017be.rs_ctr2.api.grid.IGridHost;
import cd4017be.rs_ctr2.lib.item.GridItem;
import cd4017be.rs_ctr2.lib.part.OrientedPart;
import cd4017be.rs_ctr2.lib.util.Orientation;
import net.minecraft.item.ItemStack;
/** @author CD4017BE */
public class OrientedPartItem<T extends OrientedPart> extends GridItem {

	protected final Supplier<T> factory;

	public OrientedPartItem(Properties p, Supplier<T> factory) {
		super(p);
		tab(Main.CREATIVE_TAB);
		this.factory = factory;
	}

	@Override
	public T createPart() {
		return factory.get();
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
		
		T part = createPart();
		position(part, pos, hit, player);
		if (!grid.addPart(part)) return EnumActionResult.FAIL;
		onPlace(part, stack, player);
		return EnumActionResult.SUCCESS;
	}

	protected void position(T part, int pos, RayTraceResult hit, EntityPlayer player) {
		EnumFacing d = hit.sideHit, d1 = null;
		Orientation o;
		if (!player.isSneaking()) {
			d1 = d;
			d = cd4017be.rs_ctr2.lib.util.Utils.orderedByNearest(player)[0];
			if (d == d1.getOpposite()) d1 = null;
		}
		if(d1 == null) {
			float[] vec = sca(3, blockRelVecF(hit.hitVec, hit.getBlockPos()), 4F);
			sub(3, vec, (pos & 3) + .5F, (pos >> 2 & 3) + .5F, (pos >> 4 & 3) + .5F);
			vec[d.getAxis().ordinal()] = 0;
			d1 = getFacingFromVector(vec[0], vec[1], vec[2]);
		}
		o = Orientation.byBackUp(d, d1);
		if (o == null) o = Orientation.byBack(d);
		part.set(OrientedPart.pos(pos, o.inv()), o);
	}

	protected void onPlace(T part, ItemStack stack, EntityPlayer player) {
		if (!player.isCreative()) stack.shrink(1);
	}

}
