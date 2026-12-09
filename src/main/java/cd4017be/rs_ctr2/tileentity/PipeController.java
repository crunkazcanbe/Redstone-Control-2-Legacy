package cd4017be.rs_ctr2.tileentity;


import net.minecraft.block.state.IBlockState;
import net.minecraft.util.EnumFacing;
import net.minecraft.world.WorldServer;
import static cd4017be.rs_ctr2.lib.network.Sync.Type.Enum;
import static cd4017be.rs_ctr2.lib.part.OrientedPart.port;
import static cd4017be.rs_ctr2.lib.tick.GateUpdater.GATE_UPDATER;
import static cd4017be.rs_ctr2.Content.ACCESS_PIPE;
import static cd4017be.rs_ctr2.Content.access_pipe;
import static cd4017be.rs_ctr2.block.AccessPipe.BACK;
import static net.minecraft.util.EnumFacing.NORTH;

import java.util.function.*;

import org.apache.commons.lang3.tuple.ImmutablePair;

import cd4017be.rs_ctr2.api.grid.ExtGridPorts;
import cd4017be.rs_ctr2.api.grid.port.*;
import cd4017be.rs_ctr2.lib.network.Sync;
import cd4017be.rs_ctr2.lib.tick.GateUpdater;
import cd4017be.rs_ctr2.lib.tick.IGate;
import cd4017be.rs_ctr2.lib.util.Orientation;
import cd4017be.rs_ctr2.api.IProbeInfo;
import net.minecraft.init.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
/**
 * @author CD4017BE */
public class PipeController extends Machine
implements IInventoryAccess, IBlockSupplier, ISignalReceiver, IGate, IProbeInfo {

	public static int MAX_LEN = 256;

	ImmutablePair<BlockPos, WorldServer> block;
	@Sync public BlockPos end;
	@Sync public int len, dir;
	@Sync(type = Enum) public EnumFacing back = EnumFacing.DOWN;
	@Sync public boolean update;
	private int tick;

	public PipeController() {
		super();
	}

	@Override
	protected void init(ExtGridPorts ports, Orientation o) {
		ports.createPort(port(o, 0x05, NORTH, ISignalReceiver.TYPE_ID), false, true);
		ports.createPort(port(o, 0x06, NORTH, IInventoryAccess.TYPE_ID), false, true);
		ports.createPort(port(o, 0x09, NORTH, IBlockSupplier.TYPE_ID), false, true);
		ports.createPort(port(o, 0x0a, NORTH, IBlockSupplier.TYPE_ID), false, true);
	}

	@Override
	public Object getHandler(int port) {
		return this;
	}

	@Override
	public void setHandler(int port, Object handler) {}

	@Override
	public void getContent(ObjIntConsumer<ItemStack> inspector, int rec) {
		inspector.accept(new ItemStack(access_pipe, len), MAX_LEN);
	}

	@Override
	public int transfer(
		int amount, Predicate<ItemStack> filter, ToIntFunction<ItemStack> target, int rec
	) {
		ItemStack stack = new ItemStack(access_pipe);
		if (!filter.test(stack)) return 0;
		BlockPos pos = end;
		IBlockState state = world.getBlockState(pos);
		if (state.getBlock() != ACCESS_PIPE) {
			len = 0;
			if (!pos.equals(this.pos)) {
				end = this.pos;
				block = null;
			}
			return 0;
		}
		if (target.applyAsInt(stack) == 0) return 0;
		world.setBlockState(pos, Blocks.AIR.getDefaultState());
		updateBlock(pos.offset(state.getValue(BACK)));
		len--;
		return 1;
	}

	@Override
	@SuppressWarnings("deprecation")
	public int insert(ItemStack stack, int rec) {
		if (len >= MAX_LEN || stack.getItem() != access_pipe) return 0;
		if (!ACCESS_PIPE.validSource(world.getBlockState(end))) {
			updateBlock(pos);
			len = 0;
		}
		BlockPos pos = end.offset(back, -1);
		IBlockState state = world.getBlockState(pos);
		IBlockState place = ACCESS_PIPE.getDefaultState().withProperty(BACK, back);
		if (state == place) {
			updateBlock(pos);
			len++;
			return 0;
		}
		if (!state.getBlock().isAir(state, world, pos) && !state.getMaterial().isLiquid()) return 0;
		if (!world.setBlockState(pos, place)) return 0;
		updateBlock(pos);
		len++;
		return 1;
	}

	private void updateBlock(BlockPos pos) {
		end = pos;
		block = null;
		tick = -1;
	}

	@Override
	public ImmutablePair<BlockPos, WorldServer> getBlock(int rec) {
		if (tick != GateUpdater.TICK) {
			tick = GateUpdater.TICK;
			if (!world.isBlockLoaded(end) || !ACCESS_PIPE.validSource(world.getBlockState(end))) block = null;
			else if (block == null) block = ImmutablePair.of(end.offset(back, -1), (WorldServer)world);
		}
		return block;
	}

	@Override
	public void updateInput(int value, int rec) {
		if (dir == (dir = value & 7) || update) return;
		update = true;
		GATE_UPDATER.add(this);
	}

	@Override
	public boolean evaluate() {
		update = false;
		if (unloaded) return false;
		back = orientation().apply(EnumFacing.getFront(dir));
		updateBlock(end);
		return true;
	}

	@Override
	public Object[] stateInfo() {
		return new Object[] {
			"state.rs_ctr2.pipe_controller",
			dir, len, IBlockSupplier.toString(this)
		};
	}

	@Override
	public void setPos(BlockPos pos) {
		super.setPos(pos);
		if (end == null) end = pos;
	}

}
