package cd4017be.rs_ctr2.lib.tick;

import java.util.*;

import cd4017be.rs_ctr2.lib.tileentity.Grid;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.world.WorldServer;
import net.minecraft.world.chunk.Chunk;
import net.minecraft.world.gen.ChunkProviderServer;
import net.minecraftforge.fml.common.ObfuscationReflectionHelper;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent.Phase;
import net.minecraftforge.fml.common.gameevent.TickEvent.WorldTickEvent;

/**1.12 only: keeps a circuit that crosses chunk borders loaded or unloaded as a whole.
 * Without this, the half of a circuit that is still in view distance kept running while the other half was
 * unloaded (or not loaded yet), so counters/registers/RAM drifted apart ("scrambled").
 * A chunk the player list wants to drop stays loaded while it is linked (through RC2 connections, also over
 * several chunks) to a chunk some player is watching; once no watched chunk is linked any more it unloads.
 * @author 1.12 port */
public class CircuitChunks {

	/** chunks kept loaded by us (per dimension) */
	private static final Map<Integer, Set<Long>> KEPT = new HashMap<>();
	private static final int MAX_SEARCH = 64;

	/** a chunk that was loaded because of a circuit (not by a player) */
	public static void keep(WorldServer world, Chunk c) {
		KEPT.computeIfAbsent(world.provider.getDimension(), k -> new HashSet<>()).add(ChunkPos.asLong(c.x, c.z));
	}

	public static void clear() {
		KEPT.clear();
	}

	@SubscribeEvent
	public void onWorldTick(WorldTickEvent ev) {
		if (ev.phase != Phase.START || !(ev.world instanceof WorldServer)) return;
		WorldServer world = (WorldServer)ev.world;
		ChunkProviderServer prov = world.getChunkProvider();
		Set<Long> dropped = ObfuscationReflectionHelper.getPrivateValue(ChunkProviderServer.class, prov, "field_73248_b");
		Set<Long> kept = KEPT.get(world.provider.getDimension());
		if (dropped.isEmpty() && (kept == null || kept.isEmpty())) return;
		Set<Long> check = new HashSet<>(dropped);
		if (kept != null) check.addAll(kept);
		for (long key : check) {
			Chunk c = prov.id2ChunkMap.get(key); // not getLoadedChunk(): it clears unloadQueued
			if (c == null) {
				if (kept != null) kept.remove(key);
				continue;
			}
			if (linkedToWatched(world, c)) {
				c.unloadQueued = false;
				dropped.remove(key);
				keep(world, c);
			} else if (kept != null && kept.remove(key) && !dropped.contains(key))
				prov.queueUnload(c);
		}
	}

	/** breadth-first over chunks joined by RC2 links, true if one of them is watched by a player */
	private static boolean linkedToWatched(WorldServer world, Chunk start) {
		ArrayDeque<Chunk> queue = new ArrayDeque<>();
		Set<Long> seen = new HashSet<>();
		queue.add(start);
		seen.add(ChunkPos.asLong(start.x, start.z));
		boolean first = true;
		while (!queue.isEmpty() && seen.size() <= MAX_SEARCH) {
			Chunk c = queue.poll();
			if (!first && world.getPlayerChunkMap().contains(c.x, c.z)) return true;
			first = false;
			for (TileEntity te : c.getTileEntityMap().values()) {
				if (!(te instanceof Grid) || te.isInvalid()) continue;
				int m = ((Grid)te).extPorts().linkedNeighbourDirs();
				if (m == 0) continue;
				for (EnumFacing d : EnumFacing.HORIZONTALS) {
					if ((m >> d.ordinal() & 1) == 0) continue;
					BlockPos p = te.getPos().offset(d);
					int cx = p.getX() >> 4, cz = p.getZ() >> 4;
					if (cx == c.x && cz == c.z || !seen.add(ChunkPos.asLong(cx, cz))) continue;
					Chunk n = world.getChunkProvider().id2ChunkMap.get(ChunkPos.asLong(cx, cz));
					if (n != null) queue.add(n);
				}
			}
		}
		return false;
	}

}
