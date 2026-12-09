package cd4017be.rs_ctr2.part;


import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.text.TextComponentTranslation;
import static cd4017be.rs_ctr2.lib.network.Sync.GUI;
import static cd4017be.rs_ctr2.lib.network.Sync.SAVE;
import static cd4017be.rs_ctr2.lib.tick.GateUpdater.GATE_UPDATER;
import static cd4017be.rs_ctr2.Content.fluid_filter;

import java.util.function.*;

import cd4017be.rs_ctr2.api.grid.port.IFluidAccess;
import cd4017be.rs_ctr2.api.grid.port.ISignalReceiver;
import cd4017be.rs_ctr2.lib.network.Sync;
import cd4017be.rs_ctr2.lib.part.OrientedPart;
import cd4017be.rs_ctr2.lib.tick.IGate;
import cd4017be.rs_ctr2.lib.util.Orientation;
import cd4017be.rs_ctr2.api.IProbeInfo;
import cd4017be.rs_ctr2.util.Utils;
import net.minecraftforge.fluids.Fluid;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.*;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.FluidUtil;


/**
 * @author CD4017BE */
public class FluidFilter extends OrientedPart
implements IFluidAccess, ISignalReceiver, IGate, Predicate<FluidStack>, IProbeInfo {

	private Fluid filter = null;
	IFluidAccess main = IFluidAccess.NOP, rem = IFluidAccess.NOP;
	@Sync public byte val;
	/** i<-1: none from main, -1: any from main, 0<=i<8: item[i] from main, i>=8: all from rem */
	@Sync(to = SAVE|GUI) public byte idx;
	@Sync public boolean active;

	public FluidFilter() {
		super(4);
	}

	@Override
	public void set(int pos, Orientation orient) {
		super.set(pos, orient);
		setBounds(pos, pos);
		setPort(0, pos, EnumFacing.NORTH, IFluidAccess.TYPE_ID);
		setPort(1, pos, EnumFacing.WEST, ISignalReceiver.TYPE_ID);
		setPort(2, pos, EnumFacing.EAST, IFluidAccess.TYPE_ID);
		setPort(3, pos, EnumFacing.SOUTH, IFluidAccess.TYPE_ID);
	}

	@Override
	public Item item() {
		return fluid_filter;
	}

	@Override
	public Object getHandler(int port) {
		return isMaster(port) ? null : this;
	}

	@Override
	public void setHandler(int port, Object handler) {
		if (port == 2) main = IFluidAccess.of(handler);
		else if (port == 3) rem = IFluidAccess.of(handler);
	}

	@Override
	public boolean isMaster(int port) {
		return port >= 2;
	}

	@Override
	public void updateInput(int value, int rec) {
		if (val == (val = (byte)value) || active) return;
		active = true;
		GATE_UPDATER.add(this);
	}

	@Override
	public boolean evaluate() {
		active = false;
		idx = val;
		return false;
	}

	private Predicate<FluidStack> filter() {
		return idx == 0 ? this : idx < 0 ? this.negate() : null;
	}

	@Override
	public boolean test(FluidStack stack) {
		return stack != null && stack.getFluid() == filter;
	}

	@Override
	public void getContent(ObjIntConsumer<FluidStack> inspector, int rec) {
		if (--rec < 0) return;
		Predicate<FluidStack> filter = filter();
		if (filter == null)
			rem.getContent(inspector, rec);
		else main.getContent((stack, n) -> {
			if (filter.test(stack)) inspector.accept(stack, n);
		}, rec);
	}

	@Override
	public int transfer(
		int amount, Predicate<FluidStack> filter, ToIntFunction<FluidStack> target, int rec
	) {
		if (--rec < 0) return 0;
		Predicate<FluidStack> filter0 = filter();
		return filter0 == null ? rem.transfer(amount, filter, target, rec)
			: main.transfer(amount, filter0.and(filter), target, rec);
	}

	@Override
	public int insert(FluidStack stack, int rec) {
		if (--rec < 0) return 0;
		return (test(stack) ? main : rem).insert(stack, rec);
	}

	@Override
	public void loadState(NBTTagCompound nbt, int mode) {
		super.loadState(nbt, mode);
		if ((mode & SAVE) != 0) {
			filter = net.minecraftforge.fluids.FluidRegistry.getFluid(nbt.getString("fluid"));
		}
	}

	@Override
	public void storeState(NBTTagCompound nbt, int mode) {
		super.storeState(nbt, mode);
		if ((mode & SAVE) != 0)
			nbt.setString("fluid", filter == null ? "" : net.minecraftforge.fluids.FluidRegistry.getFluidName(filter));
	}

	@Override
	public EnumActionResult
	onInteract(EntityPlayer player, EnumHand hand, RayTraceResult hit, int pos) {
		if (hand == null || player.isSneaking())
			return super.onInteract(player, hand, hit, pos);
		ItemStack stack = player.getHeldItemMainhand();
		return Utils.serverAction(player, stack.isEmpty() ? ()-> {
			player.sendStatusMessage(new TextComponentTranslation(
				filter == null ? "cd4017be.tankEmpty" : filter.getUnlocalizedName()
			), true);
		} : ()-> {
			net.minecraftforge.fluids.capability.IFluidHandlerItem h = FluidUtil.getFluidHandler(stack);
			if (h == null) return;
			FluidStack fs = h.drain(Integer.MAX_VALUE, false);
			filter = fs == null ? null : fs.getFluid();
		});
	}

	@Override
	public Object[] stateInfo() {
		return new Object[] {
			"state.rs_ctr2.fluid_filter", val,
			main != IFluidAccess.NOP,
			rem != IFluidAccess.NOP,
			filter == null ? "cd4017be.tankEmpty" : filter.getUnlocalizedName()
		};
	}

}
