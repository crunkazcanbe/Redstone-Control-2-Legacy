package cd4017be.rs_ctr2.lib.block;

import java.util.List;
import java.util.function.Consumer;
import java.util.function.Supplier;

import javax.annotation.Nullable;

import cd4017be.rs_ctr2.lib.container.INamedContainerProvider;
import cd4017be.rs_ctr2.lib.network.GuiNetworkHandler;
import cd4017be.rs_ctr2.lib.tileentity.BaseTileEntity;
import cd4017be.rs_ctr2.lib.util.ItemFluidUtil;
import net.minecraft.block.Block;
import net.minecraft.block.ITileEntityProvider;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.NonNullList;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;

/**Passes most events and actions to interfaces implemented by the TileEntity.
 * (1.12 port: the TileEntity is created by a supplier instead of a TileEntityType)
 * @param <T> the TileEntity used by this block
 * @author CD4017BE */
public class BlockTE<T extends TileEntity> extends Block implements ITileEntityProvider {

	public Supplier<? extends T> tileType;
	public Class<T> tileClass;
	public final int handlerFlags;

	public BlockTE(Material material, int flags) {
		super(material);
		this.handlerFlags = flags;
	}

	/**@param factory the TileEntity factory
	 * @return this */
	/** public access for registration */
	public BlockTE<T> setSound(net.minecraft.block.SoundType s) {
		setSoundType(s);
		return this;
	}

	public BlockTE<T> setTE(Class<T> c, Supplier<? extends T> factory) {
		this.tileClass = c;
		this.tileType = factory;
		return this;
	}

	@Override
	public boolean hasTileEntity(IBlockState state) {
		return tileType != null;
	}

	@Override
	public TileEntity createNewTileEntity(World world, int meta) {
		if (tileType == null) return null;
		T te = tileType.get();
		if (te instanceof BaseTileEntity)
			((BaseTileEntity)te).unloaded = false;
		return te;
	}

	@Override
	public TileEntity createTileEntity(World world, IBlockState state) {
		return createNewTileEntity(world, 0);
	}

	private final <I> void handleTE(
		IBlockState state, int event, IBlockAccess world, BlockPos pos,
		Class<I> type, Consumer<I> action
	) {
		if((handlerFlags & event) == 0 || !hasTileEntity(state)) return;
		TileEntity te = world.getTileEntity(pos);
		if(type.isInstance(te))
			action.accept(type.cast(te));
	}

	@Override
	public void breakBlock(World world, BlockPos pos, IBlockState state) {
		handleTE(state, H_BREAK, world, pos, ITEBreak.class,
			te -> te.onBreak(Blocks.AIR.getDefaultState(), false));
		super.breakBlock(world, pos, state);
	}

	@Override
	public void onNeighborChange(IBlockAccess world, BlockPos pos, BlockPos neighbor) {
		handleTE(world.getBlockState(pos), H_NEIGHBOR, world, pos, ITENeighborChange.class,
			te -> te.onNeighborTEChange(neighbor));
	}

	@Override
	public void neighborChanged(IBlockState state, World world, BlockPos pos, Block block, BlockPos fromPos) {
		handleTE(state, H_UPDATE, world, pos, ITEBlockUpdate.class,
			te -> te.onNeighborBlockChange(fromPos, block, false));
	}

	@Override
	public boolean onBlockActivated(
		World world, BlockPos pos, IBlockState state, EntityPlayer player,
		EnumHand hand, EnumFacing side, float hitX, float hitY, float hitZ
	) {
		if (!hasTileEntity(state)) return false;
		TileEntity te = world.getTileEntity(pos);
		if((handlerFlags & H_INTERACT) != 0) {
			RayTraceResult hit = new RayTraceResult(
				new Vec3d(pos.getX() + hitX, pos.getY() + hitY, pos.getZ() + hitZ), side, pos
			);
			return te instanceof ITEInteract
				&& ((ITEInteract)te).onActivated(player, hand, hit) != EnumActionResult.PASS;
		}
		if ((handlerFlags & H_GUI) == 0 || !(te instanceof INamedContainerProvider)) return false;
		if (player.isSneaking() && !player.getHeldItem(hand).isEmpty()) return false;
		if (player instanceof EntityPlayerMP)
			GuiNetworkHandler.openGui((EntityPlayerMP)player, (INamedContainerProvider)te, pos);
		return true;
	}

	@Override
	public void onBlockClicked(World world, BlockPos pos, EntityPlayer player) {
		handleTE(world.getBlockState(pos), H_INTERACT, world, pos, ITEInteract.class,
			te -> te.onClicked(player));
	}

	@Override
	public void onEntityCollidedWithBlock(World world, BlockPos pos, IBlockState state, Entity entity) {
		handleTE(state, H_COLLIDE, world, pos, ITECollision.class,
			te -> te.onEntityCollided(entity));
	}

	@Override
	public boolean canProvidePower(IBlockState state) {
		return (handlerFlags & H_REDSTONE) != 0 && hasTileEntity(state);
	}

	@Override
	public boolean shouldCheckWeakPower(IBlockState state, IBlockAccess world, BlockPos pos, EnumFacing side) {
		return !canProvidePower(state) && super.shouldCheckWeakPower(state, world, pos, side);
	}

	@Override
	public int getWeakPower(IBlockState state, IBlockAccess world, BlockPos pos, EnumFacing side) {
		if(!canProvidePower(state)) return 0;
		TileEntity te = world.getTileEntity(pos);
		return te instanceof ITERedstone ? ((ITERedstone)te).redstoneSignal(side, false) : 0;
	}

	@Override
	public int getStrongPower(IBlockState state, IBlockAccess world, BlockPos pos, EnumFacing side) {
		if(!canProvidePower(state)) return 0;
		TileEntity te = world.getTileEntity(pos);
		return te instanceof ITERedstone ? ((ITERedstone)te).redstoneSignal(side, true) : 0;
	}

	@Override
	public boolean canConnectRedstone(IBlockState state, IBlockAccess world, BlockPos pos, @Nullable EnumFacing side) {
		if(!canProvidePower(state)) return false;
		if(side == null) return true;
		TileEntity te = world.getTileEntity(pos);
		return te instanceof ITERedstone && ((ITERedstone)te).redstoneConnection(side);
	}

	@Override
	public boolean hasComparatorInputOverride(IBlockState state) {
		return (handlerFlags & H_COMPARATOR) != 0 && hasTileEntity(state);
	}

	@Override
	public int getComparatorInputOverride(IBlockState state, World world, BlockPos pos) {
		if(!hasComparatorInputOverride(state)) return 0;
		TileEntity te = world.getTileEntity(pos);
		return te instanceof ITEComparator ? ((ITEComparator)te).comparatorSignal() : 0;
	}

	// shapes

	protected List<AxisAlignedBB> boxes(IBlockState state, IBlockAccess world, BlockPos pos) {
		if ((handlerFlags & H_SHAPE) != 0 && hasTileEntity(state)) {
			TileEntity te = world.getTileEntity(pos);
			if (te instanceof ITEShape)
				return ((ITEShape)te).getShape();
		}
		return null;
	}

	@Override
	public void addCollisionBoxToList(
		IBlockState state, World world, BlockPos pos, AxisAlignedBB entityBox,
		List<AxisAlignedBB> list, @Nullable Entity entity, boolean actualState
	) {
		List<AxisAlignedBB> boxes = boxes(state, world, pos);
		if (boxes == null) super.addCollisionBoxToList(state, world, pos, entityBox, list, entity, actualState);
		else for (AxisAlignedBB box : boxes)
			addCollisionBoxToList(pos, entityBox, list, box);
	}

	@Override
	public RayTraceResult collisionRayTrace(IBlockState state, World world, BlockPos pos, Vec3d start, Vec3d end) {
		List<AxisAlignedBB> boxes = boxes(state, world, pos);
		if (boxes == null) return super.collisionRayTrace(state, world, pos, start, end);
		RayTraceResult best = null;
		double d = Double.POSITIVE_INFINITY;
		for (AxisAlignedBB box : boxes) {
			RayTraceResult r = rayTrace(pos, start, end, box);
			if (r == null) continue;
			double d1 = r.hitVec.squareDistanceTo(start);
			if (d1 < d) {
				d = d1;
				best = r;
			}
		}
		return best;
	}

	@Override
	public AxisAlignedBB getBoundingBox(IBlockState state, IBlockAccess world, BlockPos pos) {
		List<AxisAlignedBB> boxes = boxes(state, world, pos);
		if (boxes == null) return super.getBoundingBox(state, world, pos);
		AxisAlignedBB u = null;
		for (AxisAlignedBB box : boxes)
			u = u == null ? box : u.union(box);
		return u == null ? NULL_AABB : u;
	}

	// items

	@Override
	public ItemStack getPickBlock(
		IBlockState state, RayTraceResult target, World world, BlockPos pos, EntityPlayer player
	) {
		if ((handlerFlags & H_ITEMDATA) != 0 && hasTileEntity(state)) {
			TileEntity te = world.getTileEntity(pos);
			if (te instanceof ITEPickItem)
				return ((ITEPickItem)te).getPickItem(target, player);
		}
		return new ItemStack(this);
	}

	/**@return item with TileEntity data or plain item */
	public ItemStack getItemWithData(IBlockAccess world, BlockPos pos, IBlockState state) {
		if ((handlerFlags & H_ITEMDATA) != 0 && hasTileEntity(state)) {
			TileEntity te = world.getTileEntity(pos);
			if (te instanceof ITEPickItem)
				return ((ITEPickItem)te).getItem();
		}
		return new ItemStack(this);
	}

	@Override
	public void getDrops(NonNullList<ItemStack> drops, IBlockAccess world, BlockPos pos, IBlockState state, int fortune) {
		if (hasTileEntity(state) && (handlerFlags & H_ITEMDATA) != 0) {
			ItemStack stack = getItemWithData(world, pos, state);
			if (!stack.isEmpty()) drops.add(stack);
			return;
		}
		super.getDrops(drops, world, pos, state, fortune);
	}

	@Override
	public boolean removedByPlayer(IBlockState state, World world, BlockPos pos, EntityPlayer player, boolean willHarvest) {
		if (willHarvest) return true; // delay removal so getDrops can still see the TileEntity
		return super.removedByPlayer(state, world, pos, player, willHarvest);
	}

	@Override
	public void harvestBlock(World world, EntityPlayer player, BlockPos pos, IBlockState state, @Nullable TileEntity te, ItemStack tool) {
		super.harvestBlock(world, player, pos, state, te, tool);
		world.setBlockToAir(pos);
	}

	@Override
	public void onBlockHarvested(World world, BlockPos pos, IBlockState state, EntityPlayer player) {
		super.onBlockHarvested(world, pos, state, player);
		if (world.isRemote || !player.isCreative()) return;
		if ((handlerFlags & H_ITEMDATA) == 0 || !hasTileEntity(state)) return;
		TileEntity te = world.getTileEntity(pos);
		if (!(te instanceof ITEPickItem)) return;
		ItemStack stack = ((ITEPickItem)te).getItem();
		if (stack.hasTagCompound()) ItemFluidUtil.dropStack(stack, world, pos);
	}

	@Override
	public void onBlockPlacedBy(World world, BlockPos pos, IBlockState state, EntityLivingBase entity, ItemStack stack) {
		NBTTagCompound nbt = stack.getSubCompound(TE_TAG);
		if (nbt != null) {
			TileEntity te = world.getTileEntity(pos);
			if (te != null) {
				NBTTagCompound tag = te.writeToNBT(new NBTTagCompound());
				tag.merge(nbt);
				tag.setInteger("x", pos.getX());
				tag.setInteger("y", pos.getY());
				tag.setInteger("z", pos.getZ());
				te.readFromNBT(tag);
				te.markDirty();
			}
		}
		handleTE(state, H_PLACE, world, pos, ITEPlace.class,
			te -> te.onPlace(state, stack, entity));
	}

	public static final String TE_TAG = "BlockEntityTag";

	/** TileEntity handler flags */
	public static final int
	H_BREAK = 1, H_NEIGHBOR = 2, H_UPDATE = 4, H_INTERACT = 8,
	H_COLLIDE = 16, H_REDSTONE = 32, H_COMPARATOR = 64, H_DROPS = 128,
	H_GUI = 256, H_SHAPE = 512, H_ITEMDATA = 1024, H_PLACE = 2048;

	/**@param c TileEntity class
	 * @return handler flags based on implemented interfaces */
	public static int flags(Class<?> c) {
		int f = 0;
		if(ITEBreak.class.isAssignableFrom(c)) f |= H_BREAK;
		if(ITENeighborChange.class.isAssignableFrom(c)) f |= H_NEIGHBOR;
		if(ITEBlockUpdate.class.isAssignableFrom(c)) f |= H_UPDATE;
		if(ITEInteract.class.isAssignableFrom(c)) f |= H_INTERACT;
		if(ITECollision.class.isAssignableFrom(c)) f |= H_COLLIDE;
		if(ITERedstone.class.isAssignableFrom(c)) f |= H_REDSTONE;
		if(ITEComparator.class.isAssignableFrom(c)) f |= H_COMPARATOR;
		if(INamedContainerProvider.class.isAssignableFrom(c)) f |= H_GUI;
		if(ITEShape.class.isAssignableFrom(c)) f |= H_SHAPE;
		if(ITEPickItem.class.isAssignableFrom(c)) f |= H_ITEMDATA;
		if(ITEPlace.class.isAssignableFrom(c)) f |= H_PLACE;
		return f;
	}

	public interface ITEBreak {
		void onBreak(IBlockState newState, boolean moving);
	}

	public interface ITENeighborChange {
		void onNeighborTEChange(BlockPos from);
	}

	public interface ITEBlockUpdate {
		void onNeighborBlockChange(BlockPos from, Block block, boolean moving);
	}

	public interface ITEInteract {
		EnumActionResult onActivated(EntityPlayer player, EnumHand hand, RayTraceResult hit);
		void onClicked(EntityPlayer player);
	}

	public interface ITECollision {
		void onEntityCollided(Entity entity);
	}

	public interface ITERedstone {
		/** @param side face of neighbor block to emit in
		 * @param strong whether requesting strong signal
		 * @return emitted redstone signal */
		int redstoneSignal(EnumFacing side, boolean strong);

		/** @param side face of neighbor block to emit in
		 * @return whether to connect */
		boolean redstoneConnection(@Nullable EnumFacing side);
	}

	public interface ITEComparator {
		int comparatorSignal();
	}

	public interface ISpecialContainerProvider extends INamedContainerProvider {
		/**Write extra data to be send to client for container creation. */
		void accept(net.minecraft.network.PacketBuffer extraData);
	}

	public interface ITEShape {
		/**@return block shape boxes (block relative) for collision, ray-trace and outline */
		List<AxisAlignedBB> getShape();
	}

	public interface ITEPickItem {
		/**@return item for creative harvest and pick block. */
		ItemStack getItem();

		default ItemStack getPickItem(RayTraceResult target, EntityPlayer player) {
			return getItem();
		}
	}

	public interface ITEPlace {
		void onPlace(IBlockState state, ItemStack stack, EntityLivingBase entity);
	}

}
