package cd4017be.rs_ctr2.tileentity;


import cd4017be.rs_ctr2.lib.compat.LazyOptional;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.profiler.Profiler;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.WorldServer;
import static cd4017be.rs_ctr2.lib.network.Sync.GUI;
import static cd4017be.rs_ctr2.lib.network.Sync.SAVE;
import static cd4017be.rs_ctr2.lib.part.OrientedPart.port;
import static cd4017be.rs_ctr2.lib.tick.GateUpdater.GATE_UPDATER;
import static cd4017be.rs_ctr2.lib.util.Orientation.*;
import static cd4017be.rs_ctr2.math.Linalg.*;
import static cd4017be.rs_ctr2.math.Orient.orient;
import static cd4017be.rs_ctr2.Main.SERVER_CFG;
import static net.minecraft.util.EnumFacing.NORTH;
import static net.minecraft.util.EnumFacing.SOUTH;
import static net.minecraft.util.EnumHand.MAIN_HAND;
import static net.minecraft.util.EnumHand.OFF_HAND;
import static net.minecraftforge.items.ItemHandlerHelper.canItemStacksStack;

import java.util.UUID;

import org.apache.commons.lang3.tuple.ImmutablePair;

import com.mojang.authlib.GameProfile;

import cd4017be.rs_ctr2.api.grid.ExtGridPorts;
import cd4017be.rs_ctr2.api.grid.port.*;
import cd4017be.rs_ctr2.lib.block.BlockTE.ITEPlace;
import cd4017be.rs_ctr2.lib.container.IUnnamedContainerProvider;
import cd4017be.rs_ctr2.lib.network.Sync;
import cd4017be.rs_ctr2.lib.tick.IGate;
import cd4017be.rs_ctr2.lib.util.Orientation;
import cd4017be.rs_ctr2.lib.util.SaferFakePlayer;
import cd4017be.rs_ctr2.api.IProbeInfo;
import cd4017be.rs_ctr2.container.ContainerItemPlacer;
import net.minecraft.item.ItemStack;
import net.minecraft.server.management.PlayerInteractionManager;
import net.minecraft.util.*;
import net.minecraft.util.math.BlockPos;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.util.Constants.NBT;
import net.minecraftforge.common.util.FakePlayer;


/**
 * @author CD4017BE */
public class ItemPlacer extends Machine
implements IGate, IBlockSupplier, ISignalReceiver, ITEPlace,
IUnnamedContainerProvider, IProbeInfo {

	private static final int R_SUCCESS = 0, R_UNLOADED = 1,
	R_UNBREAKABLE = 2, R_INV_FULL = 4, R_NO_ENERGY = 8;
	private static final Orientation[] AIM_ORIENTS = {
		S12, W12, N12, E12,
		UN , UE , US , UW ,
		N6 , E6 , S6 , W6 ,
		DS , DW , DN , DE ,
	};
	private static final NBTTagCompound DEFAULT_DATA = new NBTTagCompound();
	static {
		DEFAULT_DATA.setString("name", "FakePlayer");
		DEFAULT_DATA.setUniqueId("uuid", new UUID(0, 0));
	}

	private NBTTagCompound playerData = DEFAULT_DATA;
	private FakePlayer player = null;
	IBlockSupplier target = this;
	public ItemStack oldStack;
	IEnergyAccess energy = IEnergyAccess.NOP;
	ISignalReceiver out = ISignalReceiver.NOP;
	IInventoryAccess inv = IInventoryAccess.NOP;
	@Sync public int clk, res;
	@Sync(to = SAVE|GUI)
	public int aim0;
	/**bit[0-5]: hotbarSlot, bit[7]: no restock,
	 * bit[8,9]: yaw, bit[10,11]: pitch, bit[12]: sneak, bit[14]: replaceBlock, bit[15]: airUse,
	 * bit[16-19]: pixelX, bit[20-23]: pixelY */
	public int aim;
	@Sync public boolean active;

	public ItemPlacer() {
		super();
	}

	@Override
	public void onPlace(IBlockState state, ItemStack stack, EntityLivingBase entity) {
		if (world instanceof WorldServer && entity instanceof EntityPlayer) {
			player = new SaferFakePlayer((WorldServer)world, ((EntityPlayer)entity).getGameProfile());
			if (playerData != null) {
				player.inventory.readFromNBT(playerData.getTagList("inv", NBT.TAG_COMPOUND));
				player.inventory.currentItem = playerData.getByte("sel") & 0xff;
				playerData = null;
			}
		}
	}

	@Override
	public ISignalReceiver getHandler(int port) {
		return port == 5 ? (v, r) -> aim0 = v
			: port == 0 ? this : null;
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
		ports.createPort(port(o, 0x01, NORTH, ISignalReceiver.TYPE_ID), false, true);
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
		aim = aim0;
		return !unloaded;
	}

	@Override
	public void latchOut() {
		Profiler profiler = world.profiler;
		profiler.startSection("rs_ctr2:ItemPlacer");
		int res = process(profiler, getPlayer());
		profiler.endSection();
		if (res != this.res) out.updateInput(this.res = res);
	}

	private int process(Profiler profiler, FakePlayer player) {
		if (oldStack != null) {
			if (!restock(player)) return R_INV_FULL;
			oldStack = null;
			return R_SUCCESS;
		}
		ImmutablePair<BlockPos, WorldServer> b = target.getBlock();
		if (b == null) return R_UNLOADED;
		BlockPos pos = b.left;
		WorldServer world = b.right;
		int e = -SERVER_CFG.item_place.get();
		if (energy.transferEnergy(e, true) != e) return R_NO_ENERGY;
		RayTraceResult res = setupInteraction(player, world, pos, orientation(), aim);
		EnumHand hand = player.inventory.currentItem < 36 ? MAIN_HAND : OFF_HAND;
		ItemStack stack = player.getHeldItem(hand);
		oldStack = stack.copy();
		EnumActionResult ar = interact(player, stack, hand, res, (aim & 0x4000) != 0);
		if (ar == null) return R_UNBREAKABLE;
		energy.transferEnergy(e, false);
		if ((aim & 0x80) == 0 && !restock(player)) return R_INV_FULL;
		oldStack = null;
		return ar != EnumActionResult.PASS ? R_SUCCESS : R_UNBREAKABLE;
	}

	private boolean restock(FakePlayer player) {
		InventoryPlayer pinv = player.inventory;
		int i = pinv.currentItem;
		ItemStack stack = pinv.getStackInSlot(i), old = oldStack;
		if (ItemStack.areItemsEqual(stack, old)) return true;
		if (!stack.isEmpty()) {
			stack.shrink(inv.applyAsInt(stack));
			if (!stack.isEmpty()) return false;
		}
		if (old.isEmpty()) return true;
		return inv.transfer(old.getMaxStackSize(), old::isItemEqual, s -> {
			ItemStack s1 = pinv.getStackInSlot(i);
			if (s1.isEmpty()) pinv.setInventorySlotContents(i, s.copy());
			else if (!canItemStacksStack(s1, s)) return 0;
			else s1.grow(s.getCount());
			return s.getCount();
		}) > 0;
	}

	public void resetRestock(int slot) {
		if (slot == player.inventory.currentItem)
			oldStack = null;
	}

	private static RayTraceResult setupInteraction(
		FakePlayer player, WorldServer world, BlockPos pos, Orientation o, int aim
	) {
		int i = aim & 0x3f;
		player.inventory.currentItem = i < 36 ? i : 40;
		player.setSneaking((aim & 0x1000) != 0);
		boolean air = (aim & 0x8000) != 0;
		//create aim vector
		float[] p = {
			.46875F - (aim >> 16 & 15) * .0625F,
			(aim >> 20 & 15) * .0625F - .46875F,
			air ? 0 : -2
		};
		aim >>= 8;
		aim = aim & 12 | aim + (o.ordinal() >> 2) & 3;
		o = AIM_ORIENTS[aim];
		dadd(3, orient(o.o, p), .5F);
		Vec3d vec = new Vec3d(
			(double)p[0] + pos.getX(),
			(double)p[1] + pos.getY(),
			(double)p[2] + pos.getZ()
		);
		//position & orient player
		player.world = world;
		player.setLocationAndAngles(
			vec.x, vec.y - player.getEyeHeight(), vec.z,
			(aim + 2 & 3) * 90, (((aim >> 2) + 1 & 3) - 1) * -90
		);
		player.prevRotationPitch = player.rotationPitch;
		player.prevRotationYawHead = player.rotationYawHead =
		player.prevRenderYawOffset = player.renderYawOffset =
		player.prevRotationYaw = player.rotationYaw;
		//ray trace
		if (air) return null;
		p = orient(o.o, vec(0, 0, 2.5F));
		Vec3d dir = vec.addVector(p[0], p[1], p[2]);
		IBlockState state = world.getBlockState(pos);
		RayTraceResult res = state.getBlock() == net.minecraft.init.Blocks.AIR ? null : state.collisionRayTrace(world, pos, vec, dir);
		if (res != null && res.typeOfHit == RayTraceResult.Type.BLOCK) return res;
		return new RayTraceResult(dir, o.b.getOpposite(), pos);
	}

	private static EnumActionResult interact(
		FakePlayer player, ItemStack stack, EnumHand hand,
		RayTraceResult res, boolean replace
	) {
		PlayerInteractionManager pim = player.interactionManager;
		if (res == null)
			return stack.isEmpty() ? EnumActionResult.PASS
				: pim.processRightClick(player, player.world, stack, hand);
		BlockPos pos = res.getBlockPos();
		if (replace && !player.world.getBlockState(pos).getBlock().isReplaceable(player.world, pos))
			return null;
		Vec3d h = res.hitVec;
		return pim.processRightClickBlock(player, player.world, stack, hand, pos, res.sideHit,
			(float)(h.x - pos.getX()), (float)(h.y - pos.getY()), (float)(h.z - pos.getZ()));
	}

	@Override
	public ImmutablePair<BlockPos, WorldServer> getBlock(int rec) {
		return ports.isLinked(4) ? null //prevent interacting connected cables
			: new ImmutablePair<>(pos.offset(orientation().b), (WorldServer)world);
	}

	@Override
	public void storeState(NBTTagCompound nbt, int mode) {
		super.storeState(nbt, mode);
		if ((mode & SAVE) != 0) {
			if (oldStack != null) nbt.setTag("stock", oldStack.serializeNBT());
			if (player != null) {
				NBTTagCompound tag = new NBTTagCompound();
				tag.setTag("inv", player.inventory.writeToNBT(new NBTTagList()));
				tag.setUniqueId("uuid", player.getGameProfile().getId());
				tag.setString("name", player.getGameProfile().getName());
				tag.setByte("sel", (byte)player.inventory.currentItem);
				nbt.setTag("FP", tag);
			} else if (playerData != null) nbt.setTag("FP", playerData);
		}
	}

	@Override
	public void loadState(NBTTagCompound nbt, int mode) {
		super.loadState(nbt, mode);
		if ((mode & SAVE) != 0) {
			oldStack = !nbt.hasKey("stock", NBT.TAG_COMPOUND) ? null
				: new ItemStack(nbt.getCompoundTag("stock"));
			playerData = nbt.getCompoundTag("FP");
			aim = aim0;
		}
	}

	@Override
	public void onLoad() {
		if (active && !world.isRemote)
			GATE_UPDATER.add(this);
		super.onLoad();
	}

	public FakePlayer getPlayer() {
		if (player != null) return player;
		NBTTagCompound nbt = playerData;
		if (!nbt.hasKey("uuid", NBT.TAG_INT_ARRAY))
			nbt.setTag("uuid", DEFAULT_DATA.getTag("uuid"));
		GameProfile gp = new GameProfile(nbt.getUniqueId("uuid"), nbt.getString("name"));
		player = new SaferFakePlayer((WorldServer)world, gp);
		player.inventory.readFromNBT(nbt.getTagList("inv", NBT.TAG_COMPOUND));
		player.inventory.currentItem = nbt.getByte("sel") & 0xff;
		playerData = null;
		return player;
	}

	@Override
	public boolean hasCapability(Capability<?> cap, EnumFacing side) {
		return getPlayer().hasCapability(cap, side) || super.hasCapability(cap, side);
	}

	@Override
	public <T> T getCapability(Capability<T> cap, EnumFacing side) {
		FakePlayer p = getPlayer();
		return p.hasCapability(cap, side) ? p.getCapability(cap, side) : super.getCapability(cap, side);
	}

	@Override
	public ContainerItemPlacer createMenu(int id, InventoryPlayer inv, EntityPlayer player) {
		return new ContainerItemPlacer(id, inv, this);
	}

	@Override
	public Object[] stateInfo() {
		return new Object[] {
			"state.rs_ctr2.item_placer", clk, aim0, res,
			-energy.transferEnergy(-Integer.MAX_VALUE, true),
			inv != IInventoryAccess.NOP,
			IBlockSupplier.toString(target)
		};
	}

}
