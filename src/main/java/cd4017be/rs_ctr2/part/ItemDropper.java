package cd4017be.rs_ctr2.part;


import net.minecraft.entity.item.EntityItem;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.WorldServer;
import static cd4017be.rs_ctr2.Content.item_dropper;
import static net.minecraftforge.items.ItemHandlerHelper.copyStackWithSize;

import java.util.function.*;

import org.apache.commons.lang3.tuple.ImmutablePair;

import com.google.common.base.Predicates;

import cd4017be.rs_ctr2.api.grid.port.IBlockSupplier;
import cd4017be.rs_ctr2.api.grid.port.IInventoryAccess;
import cd4017be.rs_ctr2.lib.part.OrientedPart;
import cd4017be.rs_ctr2.lib.util.Orientation;
import cd4017be.rs_ctr2.api.IProbeInfo;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
/**
 * @author CD4017BE */
public class ItemDropper extends OrientedPart
implements IInventoryAccess, IBlockSupplier, IProbeInfo {

	protected IBlockSupplier block = this;
	protected ImmutablePair<BlockPos, WorldServer> last;
	float y;

	public ItemDropper() {
		super(2);
	}

	@Override
	public void set(int pos, Orientation orient) {
		super.set(pos, orient);
		setBounds(pos, pos);
		setPort(0, pos, EnumFacing.NORTH, IBlockSupplier.TYPE_ID);
		setPort(1, pos, EnumFacing.SOUTH, IInventoryAccess.TYPE_ID);
		int d = orient.b.getFrontOffsetY();
		y = (d != 0 ? d + 2 << 1 : ports[0] >> 4 & 15) * .125F;
	}

	@Override
	public Item item() {
		return item_dropper;
	}

	@Override
	public Object getHandler(int port) {
		return port != 0 ? this : null;
	}

	@Override
	public void setHandler(int port, Object handler) {
		if (port == 0) {
			block = IBlockSupplier.of(handler, this);
			last = null;
		}
	}

	@Override
	public boolean isMaster(int port) {
		return port == 0;
	}

	@Override
	public void getContent(ObjIntConsumer<ItemStack> inspector, int rec) {
		ImmutablePair<BlockPos, WorldServer> pos = block.getBlock();
		if (pos == null) return;
		for (EntityItem ei : pos.right.getEntitiesWithinAABB(
			EntityItem.class, new AxisAlignedBB(pos.left)
		)) inspector.accept(ei.getItem(), 0);
	}

	@Override
	public int transfer(
		int amount, Predicate<ItemStack> filter, ToIntFunction<ItemStack> target, int rec
	) {
		ImmutablePair<BlockPos, WorldServer> pos = block.getBlock();
		if (pos == null) return 0;
		int am0 = amount;
		for (EntityItem ei : pos.right.getEntitiesWithinAABB(
			EntityItem.class, new AxisAlignedBB(pos.left), e -> filter.test(e.getItem())
		)) {
			ItemStack stack = ei.getItem();
			int n = target.applyAsInt(
				stack.getCount() <= amount ? stack
				: copyStackWithSize(stack, amount)
			);
			stack.shrink(n);
			if (stack.isEmpty()) ei.setDead();
			else ei.setItem(stack);
			if ((amount -= n) <= 0) break;
		}
		return am0 - amount;
	}

	@Override
	public int insert(ItemStack stack, int rec) {
		ImmutablePair<BlockPos, WorldServer> pos = block.getBlock();
		if (pos == null) return 0;
		BlockPos p = pos.left;
		EntityItem ei = new EntityItem(
			pos.right, p.getX() + 0.5, p.getY() + (double)y, p.getZ() + 0.5, stack.copy()
		);
		ei.setDefaultPickupDelay();
		ei.motionX = ei.motionY = ei.motionZ = 0;
		pos.right.spawnEntity(ei);
		return stack.getCount();
	}

	@Override
	public ImmutablePair<BlockPos, WorldServer> getBlock(int rec) {
		return last != null ? last
		: onEdge() ? new ImmutablePair<>(
			host.pos().offset(orient.b, -1),
			(WorldServer)host.world()
		) : null;
	}

	@Override
	public Object[] stateInfo() {
		int[] n = {0};
		getContent((stack, cap) -> n[0] += stack.getCount());
		return new Object[] {
			"state.rs_ctr2.dropper",
			IBlockSupplier.toString(block), n[0]
		};
	}

}
