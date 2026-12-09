package cd4017be.rs_ctr2.lib.tileentity;


import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.nbt.NBTTagLongArray;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.math.Vec3d;
import static cd4017be.rs_ctr2.Content.GRID;
import static cd4017be.rs_ctr2.Content.GRID1;
import static cd4017be.rs_ctr2.lib.network.Sync.*;
import static cd4017be.rs_ctr2.lib.tick.GateUpdater.GATE_UPDATER;
import static cd4017be.rs_ctr2.lib.tick.GateUpdater.TICK;
import static java.lang.Math.max;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.util.math.AxisAlignedBB;
import cd4017be.rs_ctr2.lib.block.BlockGrid;
import cd4017be.rs_ctr2.lib.render.model.ModelData;
import java.util.function.Predicate;

import cd4017be.rs_ctr2.api.grid.*;
import cd4017be.rs_ctr2.Content;
import cd4017be.rs_ctr2.lib.block.BlockTE;
import cd4017be.rs_ctr2.lib.block.BlockTE.*;
import cd4017be.rs_ctr2.lib.render.model.JitBakedModel;
import cd4017be.rs_ctr2.lib.tick.IGate;
import cd4017be.rs_ctr2.lib.util.Utils;
import cd4017be.rs_ctr2.lib.util.VoxelShape4x4x4;
import net.minecraft.block.Block;
import net.minecraft.item.ItemStack;
import net.minecraft.network.PacketBuffer;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import net.minecraftforge.common.util.Constants.NBT;

/**@author CD4017BE */
public class Grid extends SyncTileEntity
implements IGridHost, ITEInteract, ITEShape, ITERedstone,
ITEBlockUpdate, ITENeighborChange, ITEPickItem, IGate {

	private final ExtGridPorts extPorts = new ExtGridPorts(this);
	private final ArrayList<GridPart> parts = new ArrayList<>();
	public long outer, inner, opaque;
	public IDynamicPart[] dynamicParts;
	private int tLoad;
	private boolean occlude, updateOccl;

	private ModelData modelData;

	public Grid() {}

	@Override
	public List<AxisAlignedBB> getShape() {
		return VoxelShape4x4x4.boxes(bounds());
	}

	@Override
	protected boolean sameTE(Block a, Block b) {
		return a instanceof BlockGrid && b instanceof BlockGrid;
	}

	@Override
	protected void onModelUpdate() {
		modelData = null;
	}

	@Override
	public EnumActionResult onActivated(
		EntityPlayer player, EnumHand hand, RayTraceResult hit
	) {
		return onInteract(player, hand, hit);
	}

	@Override
	public void onClicked(EntityPlayer player) {
		Vec3d from = player.getPositionEyes(1);
		Vec3d to = from.add(player.getLook(1).scale(5));
		RayTraceResult hit = getBlockType().collisionRayTrace(getBlockState(), world, pos, from, to);
		if (hit != null) onInteract(player, null, hit);
	}

	@Override
	public void updateBounds() {
		long i = 0, o = 0, s = 0;
		for (GridPart part : parts) {
			byte l = part.getLayer();
			if (l >= 0) o |= part.bounds;
			if (l <= 0) i |= part.bounds;
			s |= part.opaque();
		}
		inner = i; outer = o;
		setOpaque(s);
	}

	private void setOpaque(long o) {
		modelData = null;
		if (opaque == (opaque = o) || updateOccl) return;
		updateOccl = true;
		if (world != null && !world.isRemote)
			GATE_UPDATER.add(this);
	}

	@Override
	public GridPart findPart(Predicate<GridPart> filter) {
		for (GridPart part : parts)
			if (filter.test(part))
				return part;
		return null;
	}

	@Override
	public void removePart(GridPart part) {
		if (!parts.remove(part) || unloaded) return;
		updateBounds();
		boolean wire = part instanceof IWire;
		for (int i = 0; i < part.ports.length; i++) {
			short con = part.ports[i];
			if (extPorts.remove(con, wire)) continue;
			if (part.isMaster(i)) part.setHandler(i, null);
			else {
				Port port = findPort(part, con);
				if (port != null) port.setHandler(null);
			}
		}
		updateRedstone(part);
		part.setHost(null);
		clientDirty(true);
	}

	@Override
	public void removeIfEmpty() {
		if (parts.isEmpty()) world.setBlockToAir(this.pos);
	}

	@Override
	public boolean addPart(GridPart part) {
		if (part.host == this) return true;
		byte l = part.getLayer();
		if ((((l >= 0 ? outer : 0) | (l <= 0 ? inner : 0)) & part.bounds) != 0) return false;
		if (l >= 0) outer |= part.bounds;
		if (l <= 0) inner |= part.bounds;
		setOpaque(opaque | part.opaque());
		parts.add(part = part.setHost(this));
		connectPart(part);
		updateRedstone(part);
		clientDirty(true);
		return true;
	}

	private void connectPart(GridPart part) {
		if (extPorts.createWire(part, !unloaded)) return;
		for (int i = 0; i < part.ports.length; i++) {
			short con = part.ports[i];
			boolean master = part.isMaster(i);
			if (extPorts.createPort(con, master, !unloaded)) continue;
			Port port = findPort(part, con);
			if (port == null) continue;
			if (master) part.setHandler(i, port.getHandler());
			else port.setHandler(part.getHandler(i));
		}
	}

	private void updateRedstone(GridPart part) {
		for (int i = 0; i < 6; i++)
			if ((part.bounds & GridPart.FACES[i]) != 0) {
				EnumFacing d = EnumFacing.getFront(i);
				if (part.analogOutput(d.getOpposite()) > 0)
					updateNeighbor(d);
			}
	}

	@Override
	public void onPartChange() {
		clientDirty(true);
	}

	@Override
	public void storeState(NBTTagCompound nbt, int mode) {
		super.storeState(nbt, mode);
		NBTTagList list = new NBTTagList();
		for (GridPart part : parts) {
			NBTTagCompound tag = new NBTTagCompound();
			part.storeState(tag, mode);
			list.appendTag(tag);
		}
		nbt.setTag("parts", list);
		if ((mode & SAVE) != 0) {
			nbt.setInteger("hash", list.hashCode());
			nbt.setTag("extIO", extPorts.serializeNBT());
		}
	}

	@Override
	public void loadState(NBTTagCompound nbt, int mode) {
		super.loadState(nbt, mode);
		NBTTagList list = nbt.getTagList("parts", NBT.TAG_COMPOUND);
		boolean empty = (mode & SAVE) != 0 || list.tagCount() != parts.size();
		if (empty) parts.clear();
		boolean mod = empty;
		for (int i = 0; i < list.tagCount(); i++) {
			GridPart part = empty ? null : parts.get(i);
			part = GridPart.load(part, list.getCompoundTagAt(i), mode);
			if (part == null) continue;
			if (empty) parts.add(part);
			else mod |= parts.set(i, part) != part;
		}
		updateBounds();
		if ((mode & SAVE) != 0) {
			if (nbt.hasKey("extIO", NBT.TAG_LONG_ARRAY))
				extPorts.deserializeNBT((NBTTagLongArray)nbt.getTag("extIO"));
			//state loaded from item after placement:
			if (!unloaded) onLoad();
			else tLoad = TICK;
		}
		if (mod && (mode & (SYNC|CLIENT)) != 0)
			updateTerParts();
		if ((mode & (SYNC|CLIENT)) != 0) modelData = null;
	}

	@Override
	public void onLoad() {
		if (world.isRemote) modelData = null;
		else {
			parts.replaceAll(part -> part.setHost(this));
			parts.forEach(this::connectPart);
			extPorts.onLoad();
			if (extPorts.linkedNeighbourDirs() != 0)
				cd4017be.rs_ctr2.lib.tick.GateUpdater.loadLinkedNeighbours(this);
			clientDirty(true);
		}
		super.onLoad();
	}

	@Override
	protected void onUnload() {
		super.onUnload();
		if (world.isRemote) return;
		for (GridPart part : parts) part.setHost(null);
		extPorts.onUnload();
	}

	@Override
	public void invalidate() {
		super.invalidate();
		if (world != null && !world.isRemote && !(world.getBlockState(pos).getBlock() instanceof BlockGrid))
			extPorts.onRemove();
	}

	@SideOnly(Side.CLIENT)
	public ModelData getModelData() {
		ModelData data = modelData;
		if (data != null) return data;
		data = new ModelData();
		JitBakedModel model = JitBakedModel.make(data, JitBakedModel.LAYERED);
		long o = opaque;
		boolean open = (WALLS & ~o) != 0;
		if (!open) o |= ~BOUNDARY;
		for (GridPart part : parts)
			if (open || (part.bounds & BOUNDARY) != 0)
				part.fillModel(model, o);
		return modelData = data;
	}

	private static final long BOUNDARY = 0xffff_f99f_f99f_ffffL;
	public static final long WALLS = 0x0660_6996_6996_0660L;

	@Override
	public int redstoneSignal(EnumFacing side, boolean strong) {
		if (strong || side == null) return 0;
		int i = 0;
		long b = GridPart.FACES[side.ordinal()^1];
		for (GridPart part : parts)
			if ((part.bounds & b) != 0)
				i = max(i, part.analogOutput(side));
		return i;
	}

	@Override
	public boolean redstoneConnection(EnumFacing side) {
		if (side == null) return false;
		long b = GridPart.FACES[side.ordinal()^1];
		for (GridPart part : parts)
			if ((part.bounds & b) != 0 && part.connectRedstone(side))
				return true;
		return false;
	}

	@Override
	public void onNeighborBlockChange(BlockPos from, Block block, boolean moving) {
		EnumFacing dir = Utils.getSide(from, pos);
		if (dir == null) return;
		long b = GridPart.FACES[dir.ordinal()];
		for (GridPart part : parts)
			if ((part.bounds & b) != 0)
				part.onBlockChange(world, from, dir);
	}

	@Override
	public void onNeighborTEChange(BlockPos from) {
		EnumFacing dir = Utils.getSide(from, pos);
		if (dir == null) return;
		long b = GridPart.FACES[dir.ordinal()];
		for (GridPart part : parts)
			if ((part.bounds & b) != 0)
				part.onTEChange(world, from, dir);
	}

	@Override
	public void updateNeighbor(EnumFacing d) {
		if (unloaded || TICK == tLoad) return;
		world.neighborChanged(pos.offset(d), getBlockType(), pos);
	}

	@Override
	public void saveDirty() {
		if (TICK != tLoad) super.saveDirty();
	}

	@Override
	public Port findPort(GridPart except, short port) {
		long m = 0;
		boolean noWire = except == null;
		int port1 = port - 0x111;
		if ((port & 0x888) != 0) noWire = false;
		else m |= 1L << (port >> 1 & 3 | port >> 3 & 12 | port >> 5 & 48);
		if ((port1 & 0x888) != 0) noWire = false;
		else m |= 1L << (port1 >> 1 & 3 | port1 >> 3 & 12 | port1 >> 5 & 48);
		for (GridPart part : parts) {
			if ((part.bounds & m) == 0 || part == except) continue;
			if (noWire && part instanceof IWire) continue;
			int l = part.ports.length;
			for (int i = 0; i < l; i++)
				if (part.ports[i] == port)
					return new Port(part, i);
			if (l > 0) break;
		}
		return null;
	}

	@Override
	public World world() {
		return world;
	}

	@Override
	public BlockPos pos() {
		return pos;
	}

	@Override
	public ExtGridPorts extPorts() {
		return extPorts;
	}

	@Override
	public ItemStack getItem() {
		if (parts.isEmpty()) return ItemStack.EMPTY;
		ItemStack stack = new ItemStack(Content.grid);
		NBTTagCompound nbt = stack.getOrCreateSubCompound(BlockTE.TE_TAG);
		storeState(nbt, SAVE);
		nbt.removeTag("extIO");
		return stack;
	}

	@Override
	public ItemStack getPickItem(RayTraceResult target, EntityPlayer player) {
		int pos = IGridHost.target(target, false);
		GridPart part = getPart(pos, GridPart.L_OUTER);
		if (part == null) part = getPart(pos, GridPart.L_INNER);
		return part != null ? part.asItemStack() : getItem();
	}

	@Override
	public long bounds() {
		return outer | inner;
	}

	/**Merge the other grid into this. Both TEs are usually unloaded when called.
	 * @param other
	 * @return can & did merge */
	public boolean merge(Grid other) {
		if ((inner & other.inner | outer & other.outer) != 0) return false;
		for (GridPart part : other.parts)
			if (part.merge(this)) parts.add(part);
		updateBounds();
		return true;
	}

	public boolean rotate(int steps) {
		for (GridPart part : parts)
			if (!part.canRotate()) return false;
		for (GridPart part : parts)
			part.rotate(steps);
		updateBounds();
		return true;
	}

	public boolean shift(EnumFacing d, int n, Grid other) {
		if (other == null && (bounds() & GridPart.mask(d.ordinal(), n)) != 0)
			return false;
		for (GridPart part : parts)
			if (!part.canMove(d, n)) return false;
		for (int i = parts.size() - 1; i >= 0; i--) {
			GridPart part = parts.get(i);
			GridPart part1 = part.move(d, n);
			if (part1 == part) parts.remove(i);
			if (part1 != null && part1.merge(other))
				other.parts.add(part1);
		}
		return true;
	}

	private void updateTerParts() {
		int n = 0;
		long m = 0;
		for (int l = Math.min(parts.size(), 64), i = 0; i < l; i++)
			if (parts.get(i) instanceof IDynamicPart) {
				m |= 1L << i;
				n++;
			}
		IDynamicPart[] arr = n == 0 ? null
			: dynamicParts != null && dynamicParts.length == n ? dynamicParts
			: new IDynamicPart[n];
		for (int j = 0, i = 0; i < n; i++, j++) {
			while(m << ~j >= 0) j++;
			arr[i] = (IDynamicPart)parts.get(j);
		}
		dynamicParts = arr;
		update = false;
	}

	@Override
	protected byte writeSync(PacketBuffer pkt, boolean init) {
		byte i = 0;
		for (GridPart part : parts)
			if (part instanceof IDynamicPart) {
				((IDynamicPart)part).writeSync(pkt, init);
				i++;
			}
		return i;
	}

	@Override
	protected void readSync(PacketBuffer pkt, byte n) {
		if (dynamicParts != null && dynamicParts.length == n)
			for (IDynamicPart m : dynamicParts)
				m.readSync(pkt);
	}

	@Override
	public boolean evaluate() {
		updateOccl = false;
		if (unloaded) return false;
		long o = ~opaque;
		return occlude != (occlude =
			(o & 0xf99f_9009_9009_f99fL) == 0 &&
			((o & 0x0000_0660_0660_0000L) == 0 || isSealed(o))
		);
	}

	private static boolean isSealed(long bounds) {
		for (long f : GridPart.FACES)
			if ((GridPart.floodFill(bounds, bounds & f) & ~(f | 0x0000_0660_0660_0000L)) != 0)
				return false;
		return true;
	}

	@Override
	public void latchOut() {
		world.setBlockState(pos, (occlude ? GRID1 : GRID).getDefaultState(), 2);
	}

}
