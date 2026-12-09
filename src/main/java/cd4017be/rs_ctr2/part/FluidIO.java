package cd4017be.rs_ctr2.part;


import net.minecraft.util.EnumFacing;
import static cd4017be.rs_ctr2.lib.util.ItemFluidUtil.placeFluid;
import static cd4017be.rs_ctr2.Content.fluid_io;
import static net.minecraftforge.fluids.Fluid.BUCKET_VOLUME;
import java.util.function.*;

import cd4017be.rs_ctr2.api.grid.port.IBlockSupplier;
import cd4017be.rs_ctr2.api.grid.port.IFluidAccess;
import cd4017be.rs_ctr2.lib.network.Sync;
import cd4017be.rs_ctr2.lib.util.ItemFluidUtil;
import cd4017be.rs_ctr2.lib.util.Orientation;
import cd4017be.rs_ctr2.api.IProbeInfo;
import net.minecraft.item.Item;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.fluids.FluidStack;
import cd4017be.rs_ctr2.lib.util.FluidCompat;
import cd4017be.rs_ctr2.lib.util.ItemFluidUtil;
import net.minecraftforge.fluids.capability.CapabilityFluidHandler;
import net.minecraftforge.fluids.capability.IFluidHandler;

/**@author CD4017BE */
public class FluidIO extends CapabilityIO<IFluidHandler>
implements IFluidAccess, IProbeInfo {

	@Sync public FluidStack remainder = null;

	public FluidIO() {
		super(2);
	}

	@Override
	public void set(int pos, Orientation orient) {
		super.set(pos, orient);
		setBounds(pos, pos);
		setPort(0, pos, EnumFacing.NORTH, IBlockSupplier.TYPE_ID);
		setPort(1, pos, EnumFacing.SOUTH, IFluidAccess.TYPE_ID);
	}

	@Override
	protected Capability<IFluidHandler> capability() {
		return CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY;
	}

	@Override
	public Item item() {
		return fluid_io;
	}

	@Override
	public void getContent(ObjIntConsumer<FluidStack> inspector, int rec) {
		IFluidHandler inv = get(null);
		if (inv != null) {
			for (int l = FluidCompat.tanks(inv), i = 0; i < l; i++)
				inspector.accept(FluidCompat.content(inv, i), FluidCompat.capacity(inv, i));
			return;
		}
		if (last == null) return;
		inspector.accept(ItemFluidUtil.fluidAt(last.right, last.left), BUCKET_VOLUME);
	}

	@Override
	public int transfer(
		int amount, Predicate<FluidStack> filter, ToIntFunction<FluidStack> target, int rec
	) {
		//drain remainder
		FluidStack stack = remainder;
		if (!FluidCompat.isEmpty(stack)) {
			if (!filter.test(stack)) return 0;
			int i = target.applyAsInt(
				amount >= stack.amount ? stack
					: new FluidStack(stack, amount)
			);
			remainder = FluidCompat.withAmount(stack, stack.amount - i);
			return i;
		}
		IFluidHandler inv = get(null);
		//drain block
		if (inv == null) {
			if (amount < BUCKET_VOLUME || last == null) return 0;
			stack = ItemFluidUtil.drainFluid(last.right, last.left, filter);
			if (FluidCompat.isEmpty(stack)) return 0;
			int i = target.applyAsInt(stack);
			if (i < stack.amount)
				remainder = FluidCompat.withAmount(stack, stack.amount - i);
			return i;
		}
		//drain inventory
		findFluid: {
			stack = inv.drain(amount, false);
			if (FluidCompat.isEmpty(stack)) return 0;
			if (filter.test(stack)) break findFluid;
			for (int l = FluidCompat.tanks(inv), i = 0; i < l; i++) {
				stack = FluidCompat.content(inv, i);
				if (FluidCompat.isEmpty(stack) || !filter.test(stack)) continue;
				stack = inv.drain(new FluidStack(stack, amount), false);
				if (!FluidCompat.isEmpty(stack)) break findFluid;
			}
			return 0;
		}
		stack.amount = amount = target.applyAsInt(stack);
		if (amount <= 0) return 0;
		inv.drain(stack, true);
		return amount;
	}

	@Override
	public int insert(FluidStack stack, int rec) {
		if (stack == null) return 0;
		IFluidHandler inv = get(null);
		if (inv != null) return inv.fill(stack, true);
		if (last == null) return 0;
		int m = FluidCompat.equal(remainder, stack) ? remainder.amount : 0;
		(stack = stack.copy()).amount += m;
		if (stack.amount < BUCKET_VOLUME) return 0;
		if (!placeFluid(last.right, last.left, stack)) return 0;
		if (m > 0) remainder = null;
		return BUCKET_VOLUME - m;
	}

	@Override
	public Object[] stateInfo() {
		return new Object[] {
			"state.rs_ctr2.fluid_io",
			IBlockSupplier.toString(block),
			get(null) != null
		};
	}

}
