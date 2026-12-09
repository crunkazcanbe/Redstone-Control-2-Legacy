package cd4017be.rs_ctr2.tileentity;


import cd4017be.rs_ctr2.lib.compat.LazyOptional;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.EnumFacing;
import static cd4017be.rs_ctr2.lib.network.Sync.GUI;
import static cd4017be.rs_ctr2.lib.network.Sync.SAVE;
import static cd4017be.rs_ctr2.lib.part.OrientedPart.port;
import static cd4017be.rs_ctr2.lib.tick.GateUpdater.GATE_UPDATER;
import static cd4017be.rs_ctr2.lib.util.ItemFluidUtil.canSlotStack;
import static cd4017be.rs_ctr2.Main.SERVER_CFG;
import static net.minecraft.util.EnumFacing.SOUTH;
import static net.minecraftforge.items.CapabilityItemHandler.ITEM_HANDLER_CAPABILITY;

import java.util.function.*;

import cd4017be.rs_ctr2.api.grid.ExtGridPorts;
import cd4017be.rs_ctr2.api.grid.port.IEnergyAccess;
import cd4017be.rs_ctr2.api.grid.port.IInventoryAccess;
import cd4017be.rs_ctr2.api.grid.port.ISignalReceiver;
import cd4017be.rs_ctr2.lib.block.BlockTE.ITEBreak;
import cd4017be.rs_ctr2.lib.capability.BasicInventory;
import cd4017be.rs_ctr2.lib.container.IUnnamedContainerProvider;
import cd4017be.rs_ctr2.lib.network.IPlayerPacketReceiver;
import cd4017be.rs_ctr2.lib.network.Sync;
import cd4017be.rs_ctr2.lib.tick.IGate;
import cd4017be.rs_ctr2.lib.util.ItemFluidUtil;
import cd4017be.rs_ctr2.lib.util.Orientation;
import cd4017be.rs_ctr2.api.IProbeInfo;
import cd4017be.rs_ctr2.container.ContainerAutoCraft;
import cd4017be.rs_ctr2.util.RefCraftingInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.IRecipe;
import net.minecraft.item.crafting.CraftingManager;
import net.minecraft.network.PacketBuffer;
import net.minecraft.util.NonNullList;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.util.Constants.NBT;
import net.minecraftforge.items.IItemHandler;

/**@author CD4017BE */
public class AutoCrafter extends Machine
implements ITEBreak, IUnnamedContainerProvider, IGate, IProbeInfo,
ISignalReceiver, IInventoryAccess, IPlayerPacketReceiver {

	private static final byte R_SUCCESS = 0, R_MISSING_INGRED = 1,
	R_INVALID_RECIPE = 2, R_OUT_FULL = 4, R_NO_ENERGY = 8;

	public final BasicInventory inv = new BasicInventory(16);
	public final RefCraftingInventory craftInv;
	private LazyOptional<IItemHandler> invCap;
	ISignalReceiver out = ISignalReceiver.NOP;
	IEnergyAccess energy = IEnergyAccess.NOP;
	IRecipe last;
	@Sync(to=SAVE|GUI)
	public long pattern;
	@Sync(to=SAVE|GUI)
	public int p2, p1;
	@Sync public int clk, res, e;
	@Sync public byte slotI, slot, active;

	public AutoCrafter() {
		super();
		this.craftInv = new RefCraftingInventory(3, 3, inv.items, this::index, null);
		p1 = 0x321;
		p2 = 0x00987654;
		e = -SERVER_CFG.craft.get();
		updatePattern();
	}

	public int index(int slot) {
		return (int)(pattern >>> (slot << 2)) & 15;
	}

	private int craft() {
		{//check input slots
			int[] n = new int[16];
			for (int i = 0; i < 9; i++) n[index(i)]++;
			for (int i = 1; i < 16; i++) {
				int ni = n[i], m;
				if (ni > 0 && (m = inv.items[i].getCount()) > 0 && m < ni)
					return R_MISSING_INGRED;
			}
		}
		//check recipe
		if (last == null || !last.matches(craftInv, world)) {
			last = CraftingManager.findMatchingRecipe(craftInv, world);
			if (last == null) return R_INVALID_RECIPE;
		}
		//check result
		ItemStack out = last.getCraftingResult(craftInv);
		if (!inv.insertItem(index(10), out, true).isEmpty()) return R_OUT_FULL;
		//check remainders
		boolean hasRem = false;
		NonNullList<ItemStack> rem = last.getRemainingItems(craftInv);
		int x = index(9);
		ItemStack stackR = x != 0 ? inv.items[x] : ItemStack.EMPTY;
		for (int i = 0; i < rem.size(); i++) {
			ItemStack stack = rem.get(i);
			int n = stack.getCount();
			if (n <= 0) continue;
			hasRem = true;
			if (craftInv.getStackInSlot(i).getCount() <= 1) continue;
			if (x == 0 || !canSlotStack(stackR, stack)) return R_OUT_FULL;
			if (stackR.isEmpty())
				stackR = stack.copy();
			else if ((n += stackR.getCount()) <= stackR.getMaxStackSize())
				stackR.setCount(n);
			else return R_OUT_FULL;
		}
		//craft
		for (int i = 0; i < 9; i++) craftInv.decrStackSize(i, 1);
		inv.insertItem(index(10), out, false);
		if (hasRem)
			for (int i = 0; i < rem.size(); i++) {
				ItemStack stack = rem.get(i);
				int n = stack.getCount();
				if (n <= 0) continue;
				if (craftInv.getStackInSlot(i).isEmpty()) {
					if (x == 0 || !canSlotStack(stackR, stack)
					|| (n += stackR.getCount()) > stack.getMaxStackSize()) {
						craftInv.setInventorySlotContents(i, stack);
						continue;
					}
					stackR.setCount(n);
				}
				inv.insertItem(x, stack, false);
			}
		e = -SERVER_CFG.craft.get();
		return R_SUCCESS;
	}

	@Override
	public Object getHandler(int port) {
		switch(port) {
		case 0: return (ISignalReceiver)this::updateClock;
		case 1: return (ISignalReceiver)(v, r)-> p2 = v;
		case 2: return (ISignalReceiver)(v, r)-> p1 = v;
		case 3: case 4: return this;
		default: return null;
		}
	}

	@Override
	public void setHandler(int port, Object handler) {
		switch(port) {
		case 5: (out = ISignalReceiver.of(handler)).updateInput(res); break;
		case 6: energy = IEnergyAccess.of(handler); break;
		}
	}

	public void updateClock(int value, int rec) {
		if ((~clk & (clk = value)) == 0) return;
		if (e < 0 && (e -= energy.transferEnergy(e, false)) < 0) {
			if (res != R_NO_ENERGY && --rec >= 0)
				out.updateInput(res = R_NO_ENERGY, rec);
			return;
		}
		if (active == 0) GATE_UPDATER.add(this);
		active |= 2;
	}

	@Override
	public void updateInput(int value, int rec) {
		if (slotI == (slotI = (byte)(value & 15))) return;
		if (active == 0) GATE_UPDATER.add(this);
		active |= 1;
	}

	@Override
	public boolean evaluate() {
		if (unloaded) return false;
		if ((active & 1) != 0) slot = slotI;
		if ((active & 2) == 0) {
			active = 0;
			return false;
		}
		active = 0;
		updatePattern();
		return res != (res = craft());
	}

	private void updatePattern() {
		pattern = p1 & 0xfff | (long)p2 << 12;
	}

	@Override
	public void latchOut() {
		out.updateInput(res);
	}

	@Override
	public void getContent(ObjIntConsumer<ItemStack> inspector, int rec) {
		inspector.accept(inv.items[slot & 15], 64);
	}

	@Override
	public int transfer(
		int amount, Predicate<ItemStack> filter, ToIntFunction<ItemStack> target, int rec
	) {
		ItemStack stack = inv.extractItem(slot & 15, amount, true);
		if (stack.isEmpty() || !filter.test(stack)) return 0;
		amount = target.applyAsInt(stack);
		if (amount > 0) inv.extractItem(slot & 15, amount, false);
		return amount;
	}

	@Override
	public int insert(ItemStack stack, int rec) {
		return stack.getCount() - inv.insertItem(slot & 15, stack, false).getCount();
	}

	@Override
	public void storeState(NBTTagCompound nbt, int mode) {
		super.storeState(nbt, mode);
		if ((mode & SAVE) != 0)
			nbt.setTag("inv", inv.write());
	}

	@Override
	public void loadState(NBTTagCompound nbt, int mode) {
		super.loadState(nbt, mode);
		if ((mode & SAVE) != 0)
			inv.read(nbt.getTagList("inv", NBT.TAG_COMPOUND));
	}

	@Override
	protected void init(ExtGridPorts ports, Orientation o) {
		ports.createPort(port(o, 0x32, SOUTH, ISignalReceiver.TYPE_ID), false, true);
		ports.createPort(port(o, 0x30, SOUTH, ISignalReceiver.TYPE_ID), false, true);
		ports.createPort(port(o, 0x31, SOUTH, ISignalReceiver.TYPE_ID), false, true);
		ports.createPort(port(o, 0x33, SOUTH, ISignalReceiver.TYPE_ID), false, true);
		ports.createPort(port(o, 0x37, SOUTH, IInventoryAccess.TYPE_ID), false, true);
		ports.createPort(port(o, 0x34, SOUTH, ISignalReceiver.TYPE_ID), true, true);
		ports.createPort(port(o, 0x36, SOUTH, IEnergyAccess.TYPE_ID), true, true);
	}

	@Override
	public void onLoad() {
		if (!world.isRemote && active != 0)
			GATE_UPDATER.add(this);
		super.onLoad();
	}

	@Override
	protected void onUnload() {
		super.onUnload();
		if (invCap != null) {
			invCap.invalidate();
			invCap = null;
		}
	}

	@Override
	public void onBreak(IBlockState newState, boolean moving) {
		for (ItemStack stack : inv.items)
			ItemFluidUtil.dropStack(stack, world, pos);
	}

	@Override
	public ContainerAutoCraft createMenu(int id, InventoryPlayer inv, EntityPlayer player) {
		return new ContainerAutoCraft(id, inv, this);
	}

	@Override
	public void handlePlayerPacket(PacketBuffer pkt, EntityPlayerMP sender)
	throws Exception {
		switch(pkt.readByte()) {
		case 0: p2 = pkt.readInt(); break;
		case 1: p1 = pkt.readInt(); break;
		default: return;
		}
		updatePattern();
	}

	@Override
	public Object[] stateInfo() {
		return new Object[] {
			"state.rs_ctr2.autocraft", clk, p2, p1, slotI, res,
			-energy.transferEnergy(-Integer.MAX_VALUE, true)
		};
	}

	@Override
	public boolean hasCapability(Capability<?> cap, EnumFacing side) {
		return cap == ITEM_HANDLER_CAPABILITY || super.hasCapability(cap, side);
	}

	@Override
	public <T> T getCapability(Capability<T> cap, EnumFacing side) {
		if (cap == ITEM_HANDLER_CAPABILITY)
			return ITEM_HANDLER_CAPABILITY.cast(inv);
		return super.getCapability(cap, side);
	}

}
