package cd4017be.rs_ctr2.lib.tileentity;

import static cd4017be.rs_ctr2.lib.network.Sync.*;
import static java.lang.Double.NaN;

import java.util.function.Consumer;

import javax.annotation.Nullable;

import cd4017be.rs_ctr2.lib.block.OrientedBlock;
import cd4017be.rs_ctr2.lib.network.INBTSynchronized;
import cd4017be.rs_ctr2.lib.util.Orientation;
import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.init.Blocks;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.NetworkManager;
import net.minecraft.network.play.server.SPacketUpdateTileEntity;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.chunk.Chunk;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/** @author CD4017BE (1.12 port) */
public class BaseTileEntity extends TileEntity implements INBTSynchronized {

	private Chunk chunk;
	public boolean unloaded = true;
	protected boolean redraw, sent;

	public BaseTileEntity() {}

	public boolean unloaded() {
		return unloaded;
	}

	public Chunk getChunk() {
		if (chunk == null)
			chunk = world.getChunkFromBlockCoords(pos);
		return chunk;
	}

	public IBlockState getBlockState() {
		return world == null ? Blocks.AIR.getDefaultState() : world.getBlockState(pos);
	}

	/** Tells the game that this TileEntity has changed state that needs saving to disk. */
	public void saveDirty() {
		if (unloaded) return;
		Chunk c = getChunk();
		if(c != null) c.markDirty();
	}

	/** Tells the game that this TileEntity has changed state that needs to be sent to clients.
	 * @param redraw whether client should do render update as well */
	public void clientDirty(boolean redraw) {
		if(unloaded) return;
		if(sent) this.redraw = sent = false;
		this.redraw |= redraw;
		IBlockState state = getBlockState();
		world.notifyBlockUpdate(pos, state, state, 2);
		saveDirty();
	}

	public static final int REDRAW = 16;

	@Override
	public NBTTagCompound writeToNBT(NBTTagCompound nbt) {
		storeState(nbt, SAVE);
		return super.writeToNBT(nbt);
	}

	@Override
	public void readFromNBT(NBTTagCompound nbt) {
		super.readFromNBT(nbt);
		loadState(nbt, SAVE);
	}

	@Override
	public NBTTagCompound getUpdateTag() {
		NBTTagCompound nbt = super.writeToNBT(new NBTTagCompound());
		storeState(nbt, CLIENT);
		return nbt;
	}

	@Override
	public void handleUpdateTag(NBTTagCompound nbt) {
		super.readFromNBT(nbt);
		loadState(nbt, CLIENT);
	}

	@Override
	public SPacketUpdateTileEntity getUpdatePacket() {
		NBTTagCompound nbt = new NBTTagCompound();
		int i = SYNC | (redraw ? REDRAW : 0);
		storeState(nbt, i);
		if(nbt.hasNoTags()) return null;
		sent = true;
		return new SPacketUpdateTileEntity(pos, i, nbt);
	}

	@Override
	public void onDataPacket(NetworkManager net, SPacketUpdateTileEntity pkt) {
		NBTTagCompound nbt = pkt.getNbtCompound();
		int i = pkt.getTileEntityType();
		loadState(nbt, SYNC | i);
		if(redraw = (i & REDRAW) != 0) {
			onModelUpdate();
			world.markBlockRangeForRenderUpdate(pos, pos);
		}
	}

	/** client side when the block model needs a rebuild */
	protected void onModelUpdate() {}

	@Override
	public boolean shouldRefresh(World world, BlockPos pos, IBlockState oldState, IBlockState newSate) {
		return oldState.getBlock() != newSate.getBlock() && !sameTE(oldState.getBlock(), newSate.getBlock());
	}

	/**@return whether the TileEntity should survive replacing block a with b */
	protected boolean sameTE(Block a, Block b) {
		return false;
	}

	@Override
	public void onLoad() {
		// 1.16: freshly placed TEs (unloaded == false from createTileEntity) re-init their caches
		if (!unloaded) updateContainingBlockInfo();
		unloaded = false;
	}

	/** Called when this TileEntity is removed from the world be it by breaking, replacement or chunk unloading. */
	protected void onUnload() {}

	@Override
	public void onChunkUnload() {
		chunk = null;
		unloaded = true;
		onUnload();
	}

	@Override
	public void invalidate() {
		super.invalidate();
		chunk = null;
		if (!unloaded) {
			unloaded = true;
			onUnload();
		}
	}

	public boolean isRemoved() {
		return tileEntityInvalid;
	}

	public static final AxisAlignedBB DONT_RENDER = new AxisAlignedBB(NaN, NaN, NaN, NaN, NaN, NaN);

	@Override
	@SideOnly(Side.CLIENT)
	public AxisAlignedBB getRenderBoundingBox() {
		return new AxisAlignedBB(pos);
	}

	public Orientation orientation() {
		IBlockState state = getBlockState();
		Block block = state.getBlock();
		if (block instanceof OrientedBlock)
			return state.getValue(((OrientedBlock<?>)block).orientProp);
		return Orientation.S12;
	}

	public IBlockState getBlockState(BlockPos pos, boolean loadChunks) {
		if (pos.getY() < 0 || pos.getY() >= 256) return Blocks.AIR.getDefaultState();
		if (!loadChunks && !world.isBlockLoaded(pos)) return Blocks.AIR.getDefaultState();
		return world.getBlockState(pos);
	}

	public @Nullable TileEntity getTileEntity(BlockPos pos, boolean loadChunks) {
		if (pos.getY() < 0 || pos.getY() >= 256) return null;
		if (!loadChunks && !world.isBlockLoaded(pos)) return null;
		return world.getTileEntity(pos);
	}

	public @Nullable TileEntity getNeighborTileEntity(EnumFacing side, boolean loadChunks) {
		return getTileEntity(pos.offset(side), loadChunks);
	}

	public <T> T getNeighborCapability(EnumFacing side, Capability<T> cap, T empty) {
		TileEntity te = getTileEntity(pos.offset(side), false);
		if (te == null || !te.hasCapability(cap, side.getOpposite())) return empty;
		T t = te.getCapability(cap, side.getOpposite());
		return t != null ? t : empty;
	}

	/**1.12: no capability invalidation listeners -> just fetch (callers refresh on neighbor change) */
	public <T> boolean updateNeighborCapability(EnumFacing side, Capability<T> cap, Consumer<T> cache, T empty) {
		TileEntity te = getTileEntity(pos.offset(side), false);
		if (te == null || !te.hasCapability(cap, side.getOpposite())) {
			cache.accept(empty);
			return false;
		}
		T t = te.getCapability(cap, side.getOpposite());
		cache.accept(t != null ? t : empty);
		return t != null;
	}

	protected void onNeighbourRemoved(EnumFacing side) {}

	public interface ITickableServerOnly extends net.minecraft.util.ITickable {}
	public interface ITickableClientOnly extends net.minecraft.util.ITickable {}

}
