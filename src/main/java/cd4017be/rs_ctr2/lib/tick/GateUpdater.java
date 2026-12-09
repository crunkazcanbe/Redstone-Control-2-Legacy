package cd4017be.rs_ctr2.lib.tick;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import net.minecraft.command.CommandBase;
import net.minecraft.command.CommandException;
import net.minecraft.command.ICommandSender;
import net.minecraft.command.WrongUsageException;
import net.minecraft.profiler.Profiler;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.TextComponentTranslation;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent.Phase;
import net.minecraftforge.fml.common.gameevent.TickEvent.ServerTickEvent;

public final class GateUpdater  {

	private static final Logger LOG = LogManager.getLogger();
	/** The active GateUpdater instance */
	public static GateUpdater GATE_UPDATER;
	/** ticks counted since last server start */
	public static int TICK;

	public final MinecraftServer server;
	private IGate[] updateQueue;
	private ISlowTickable[] slowTicks;
	private int start, end, mask, slowCount;
	private boolean evaluating;
	/** -1: run, 0: paused, n>0: run n steps */
	private int steps = -1;

	public GateUpdater(MinecraftServer server) {
		this.server = server;
		this.updateQueue = new IGate[16];
		this.mask = 15;
		this.slowTicks = new ISlowTickable[8];
		this.slowCount = this.start = this.end = 0;
	}

	/**@param update to run in two stages during the next end of a server tick */
	public void add(IGate update) {
		if (evaluating) throw new IllegalStateException(
			"Scheduling gate updates is not allowed during evaluation!");
		updateQueue[end] = update;
		if ((end = end + 1 & mask) == start) grow();
	}

	/**@param update to run continuously every 8 ticks at the end of a server tick */
	public void add(ISlowTickable update) {
		if (slowCount >= slowTicks.length)
			slowTicks = Arrays.copyOf(slowTicks, slowCount << 1);
		slowTicks[slowCount++] = update;
	}

	@SubscribeEvent
	public void accept(ServerTickEvent event) {
		if (event.phase != Phase.END) return;
		Profiler profiler = server.profiler;
		profiler.startSection("GateUpdater");
		TICK++;
		pullLinkedChunks();
		if (start != end && steps != 0) tickGates(profiler);
		if ((TICK & 7) < slowCount) tickSlow(profiler);
		profiler.endSection();
	}

	/** Grids loaded this tick that have links leaving the block. */
	private static final java.util.ArrayDeque<cd4017be.rs_ctr2.lib.tileentity.Grid> LOADED = new java.util.ArrayDeque<>();

	public static void loadLinkedNeighbours(cd4017be.rs_ctr2.lib.tileentity.Grid grid) {
		LOADED.add(grid);
	}

	/**1.12 loads chunks over several ticks (async chunk IO + PlayerChunkMap limits), so a circuit crossing a chunk
	 * border used to run for a few ticks with only one half loaded (cross-chunk links not connected yet): counters,
	 * registers and RAM then latched wrong values ("scrambled after reload"). Before any gate runs, load the
	 * chunks that linked neighbours live in, so a circuit always comes back complete in the same tick.
	 * Unloading is kept whole by {@link CircuitChunks}. */
	private static void pullLinkedChunks() {
		cd4017be.rs_ctr2.lib.tileentity.Grid g;
		while ((g = LOADED.poll()) != null) {
			if (g.unloaded() || g.isRemoved()) continue;
			int m = g.extPorts().linkedNeighbourDirs();
			for (net.minecraft.util.EnumFacing d : net.minecraft.util.EnumFacing.VALUES) {
				if ((m >> d.ordinal() & 1) == 0) continue;
				net.minecraft.util.math.BlockPos p = g.getPos().offset(d);
				if (p.getY() < 0 || p.getY() >= 256) continue;
				net.minecraft.world.WorldServer w = (net.minecraft.world.WorldServer)g.getWorld();
				// id2ChunkMap, not isBlockLoaded(): that would cancel a queued unload
				if (w.getChunkProvider().id2ChunkMap.containsKey(net.minecraft.util.math.ChunkPos.asLong(p.getX() >> 4, p.getZ() >> 4))) continue;
				// loads it (its grids queue themselves here); CircuitChunks unloads it again with the circuit
				CircuitChunks.keep((net.minecraft.world.WorldServer)g.getWorld(), g.getWorld().getChunkFromBlockCoords(p));
			}
		}
	}

	private void tickGates(Profiler profiler) {
		if (steps > 0) steps--;
		profiler.startSection("evaluate");
		evaluating = true;
		IGate[] queue = updateQueue;
		int m = mask, e = end, j = e;
		for (int i = start; i != e; i = i + 1 & m) {
			IGate g = queue[i];
			queue[i] = null;
			if (g.evaluate()) {
				queue[j] = g;
				j = j + 1 & m;
			}
		}
		evaluating = false;
		start = e; end = j;
		profiler.endStartSection("latchOut");
		for (int i = e; i != j; i = i + 1 & m) {
			start = start + 1 & mask;
			IGate g = queue[i];
			queue[i] = null;
			g.latchOut();
		}
		profiler.endSection();
	}

	private void tickSlow(Profiler profiler) {
		profiler.startSection("tick8");
		for (int i = TICK & 7; i < slowCount; i+=8) {
			if (slowTicks[i].tick8()) continue;
			slowTicks[i] = slowTicks[--slowCount];
			slowTicks[slowCount] = null;
			i -= 8;
		}
		profiler.endSection();
	}

	private void grow() {
		int l = updateQueue.length;
		IGate[] arr = new IGate[l << 1];
		System.arraycopy(updateQueue, start, arr, 0, l - start);
		System.arraycopy(updateQueue, 0, arr, l - start, start);
		updateQueue = arr;
		mask = arr.length - 1;
		start = 0;
		end = l;
	}

	private int count() {
		return end - start & mask;
	}


	public static void onServerStart(MinecraftServer server) {
		if (GATE_UPDATER != null) return;
		MinecraftForge.EVENT_BUS.register(GATE_UPDATER = new GateUpdater(server));
		TICK = 0;
		LOG.info("GATE_UPDATER started");
	}

	public static void onServerStop() {
		LOADED.clear();
		CircuitChunks.clear();
		if (GATE_UPDATER == null) return;
		MinecraftForge.EVENT_BUS.unregister(GATE_UPDATER);
		LOG.info("GATE_UPDATER shut down: had {} active gate updates and {} slow ticks",
			GATE_UPDATER.count(), GATE_UPDATER.slowCount);
		GATE_UPDATER = null;
	}

	/** /gateUpdater [pause|resume|step [ticks]] */
	public static class Command extends CommandBase {

		@Override
		public String getName() {
			return "gateUpdater";
		}

		@Override
		public String getUsage(ICommandSender sender) {
			return "/gateUpdater [pause|resume|step [ticks]]";
		}

		@Override
		public int getRequiredPermissionLevel() {
			return 2;
		}

		@Override
		public List<String> getTabCompletions(MinecraftServer server, ICommandSender sender, String[] args, BlockPos pos) {
			return args.length == 1 ? getListOfStringsMatchingLastWord(args, "pause", "resume", "step") : Collections.emptyList();
		}

		@Override
		public void execute(MinecraftServer server, ICommandSender sender, String[] args) throws CommandException {
			GateUpdater gu = GATE_UPDATER;
			if (gu == null) return;
			if (args.length > 0) switch(args[0]) {
			case "pause":
				gu.steps = 0;
				sender.sendMessage(new TextComponentTranslation("command.cd4017be.paused"));
				return;
			case "resume":
				gu.steps = -1;
				sender.sendMessage(new TextComponentTranslation("command.cd4017be.resumed"));
				return;
			case "step":
				if (gu.steps < 0) throw new CommandException("command.cd4017be.not_paused");
				gu.steps = args.length > 1 ? parseInt(args[1], 1) : 1;
				break;
			default: throw new WrongUsageException(getUsage(sender));
			}
			int s = gu.steps;
			sender.sendMessage(new TextComponentTranslation(
				s < 0 ? "command.cd4017be.ticking" : "command.cd4017be.stepping", gu.count(), s
			));
		}
	}

}
