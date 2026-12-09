package cd4017be.rs_ctr2.tileentity;


import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.profiler.Profiler;
import net.minecraft.world.WorldServer;
import static cd4017be.rs_ctr2.lib.part.OrientedPart.port;
import static cd4017be.rs_ctr2.lib.tick.GateUpdater.GATE_UPDATER;
import static cd4017be.rs_ctr2.Main.SERVER_CFG;
import static net.minecraft.util.EnumFacing.NORTH;
import static net.minecraft.util.EnumFacing.SOUTH;

import java.util.ArrayList;
import org.apache.commons.lang3.tuple.ImmutablePair;
import cd4017be.rs_ctr2.api.grid.ExtGridPorts;
import cd4017be.rs_ctr2.api.grid.port.*;
import cd4017be.rs_ctr2.lib.network.Sync;
import cd4017be.rs_ctr2.lib.tick.IGate;
import cd4017be.rs_ctr2.lib.util.ItemFluidUtil;
import cd4017be.rs_ctr2.lib.util.Orientation;
import cd4017be.rs_ctr2.api.IProbeInfo;
import net.minecraft.block.Block;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
/**@author CD4017BE */
public class BlockBreaker extends Machine
implements ISignalReceiver, IGate, IBlockSupplier, IProbeInfo {

	private static final int R_SUCCESS = 0, R_UNLOADED = 1,
	R_UNBREAKABLE = 2, R_INV_FULL = 4, R_NO_ENERGY = 8;

	ArrayList<ItemStack> drops = new ArrayList<>();
	IBlockSupplier target = this;
	IEnergyAccess energy = IEnergyAccess.NOP;
	ISignalReceiver out = ISignalReceiver.NOP;
	IInventoryAccess inv = IInventoryAccess.NOP;
	@Sync public int clk, res;
	@Sync public boolean active;

	public BlockBreaker() {
		super();
	}

	@Override
	public Object getHandler(int port) {
		return port == 0 ? this : null;
	}

	@Override
	public void setHandler(int port, Object handler) {
		switch(port) {
		case 1: out = ISignalReceiver.of(handler); break;
		case 2: energy = IEnergyAccess.of(handler); break;
		case 3: inv = IInventoryAccess.of(handler); break;
		case 4: target = IBlockSupplier.of(handler, this); break;
		}
	}

	@Override
	protected void init(ExtGridPorts ports, Orientation o) {
		ports.createPort(port(o, 0x05, NORTH, ISignalReceiver.TYPE_ID), false, true);
		ports.createPort(port(o, 0x06, NORTH, ISignalReceiver.TYPE_ID), true, true);
		ports.createPort(port(o, 0x09, NORTH, IEnergyAccess.TYPE_ID), true, true);
		ports.createPort(port(o, 0x0a, NORTH, IInventoryAccess.TYPE_ID), true, true);
		ports.createPort(port(o, 0x39, SOUTH, IBlockSupplier.TYPE_ID), true, true);
	}

	@Override
	public void updateInput(int value, int rec) {
		if ((~clk & (clk = value)) != 0 && !active) {
			active = true;
			GATE_UPDATER.add(this);
		}
	}

	@Override
	public boolean evaluate() {
		active = false;
		return !unloaded;
	}

	@Override
	public void latchOut() {
		Profiler profiler = world.profiler;
		profiler.startSection("rs_ctr2:BlockBreaker");
		int res = process(profiler);
		profiler.endSection();
		if (res != this.res) out.updateInput(this.res = res);
	}

	private int process(Profiler profiler) {
		if (!drops.isEmpty()) return eject();
		ImmutablePair<BlockPos, WorldServer> b = target.getBlock();
		if (b == null) return R_UNLOADED;
		BlockPos pos = b.left;
		WorldServer world = b.right;
		IBlockState state = world.getBlockState(pos);
		float h = state.getBlockHardness(world, pos);
		if (h < 0) return R_UNBREAKABLE;
		int e = -(int)(h * SERVER_CFG.hardness_break.get()) - SERVER_CFG.block_break.get();
		if (state.getMaterial().isToolNotRequired()) e >>= 1;
		if (energy.transferEnergy(e, true) != e) return R_NO_ENERGY;
		TileEntity te = state.getBlock().hasTileEntity(state) ? world.getTileEntity(pos) : null;
		net.minecraft.util.NonNullList<ItemStack> loot = net.minecraft.util.NonNullList.create();
		world.rand.setSeed(e);
		state.getBlock().getDrops(loot, world, pos, state, 0);
		if (!world.destroyBlock(pos, false)) return R_UNBREAKABLE;
		energy.transferEnergy(e, false);
		//Minecraft's loot table code looks potentially performance heavy, let's see how bad it really is ...
		profiler.startSection("collect_loot");
		world.rand.setSeed(e);
		for (ItemStack stack : loot)
			addDrop(stack);
		if (te != null)
			for (EntityItem ie : world.getEntitiesWithinAABB(EntityItem.class, new AxisAlignedBB(pos))) {
				addDrop(ie.getItem());
				ie.setDead();
			}
		profiler.endSection();
		return drops.isEmpty() ? R_SUCCESS : R_INV_FULL;
	}

	private int eject() {
		for (int i = drops.size() - 1; i >= 0; i--) {
			ItemStack stack = drops.get(i);
			stack.shrink(inv.applyAsInt(stack));
			if (stack.isEmpty()) drops.remove(i);
			else drops.set(i, stack);
		}
		return drops.isEmpty() ? R_SUCCESS : R_INV_FULL;
	}

	private void addDrop(ItemStack stack) {
		stack.shrink(inv.applyAsInt(stack));
		if (!stack.isEmpty()) drops.add(stack);
	}

	@Override
	public ImmutablePair<BlockPos, WorldServer> getBlock(int rec) {
		return ports.isLinked(4) ? null //prevent breaking connected cables
			: new ImmutablePair<>(pos.offset(orientation().b), (WorldServer)world);
	}

	@Override
	public void onLoad() {
		if (active && !world.isRemote)
			GATE_UPDATER.add(this);
		super.onLoad();
	}

	@Override
	public void invalidate() {
		super.invalidate();
		for (ItemStack stack : drops)
			ItemFluidUtil.dropStack(stack, world, pos);
	}

	@Override
	public Object[] stateInfo() {
		return new Object[] {
			"state.rs_ctr2.block_breaker", clk, res,
			-energy.transferEnergy(-Integer.MAX_VALUE, true),
			inv != IInventoryAccess.NOP,
			IBlockSupplier.toString(target)
		};
	}

}
