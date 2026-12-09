package cd4017be.rs_ctr2.lib.util;

import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.fluids.capability.IFluidTankProperties;

/**1.12 has no null: null = empty. Helpers for the ported 1.16 fluid code. */
public final class FluidCompat {

	public static boolean isEmpty(FluidStack s) {
		return s == null || s.amount <= 0;
	}

	public static int amount(FluidStack s) {
		return s == null ? 0 : s.amount;
	}

	/**@return the stack with the new amount, null if amount <= 0 */
	public static FluidStack withAmount(FluidStack s, int n) {
		if (s == null || n <= 0) return null;
		s.amount = n;
		return s;
	}

	public static boolean equal(FluidStack a, FluidStack b) {
		return a != null && a.isFluidEqual(b);
	}

	public static String name(FluidStack s) {
		return s == null ? net.minecraft.util.text.translation.I18n.translateToLocal("cd4017be.tankEmpty") : s.getLocalizedName();
	}

	public static int tanks(IFluidHandler h) {
		IFluidTankProperties[] p = h.getTankProperties();
		return p == null ? 0 : p.length;
	}

	public static FluidStack content(IFluidHandler h, int i) {
		return h.getTankProperties()[i].getContents();
	}

	public static int capacity(IFluidHandler h, int i) {
		return h.getTankProperties()[i].getCapacity();
	}

}
