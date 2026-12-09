package cd4017be.rs_ctr2.lib.container;


import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.inventory.EntityEquipmentSlot;
import static cd4017be.rs_ctr2.lib.network.GuiNetworkHandler.GNH_INSTANCE;
import static cd4017be.rs_ctr2.lib.network.GuiNetworkHandler.preparePacket;

import java.util.ArrayList;
import java.util.BitSet;
import java.util.List;

import cd4017be.rs_ctr2.lib.Lib;
import cd4017be.rs_ctr2.lib.container.slot.*;
import cd4017be.rs_ctr2.lib.network.*;
import cd4017be.rs_ctr2.lib.container.ContainerType;
import cd4017be.rs_ctr2.lib.util.ItemFluidUtil;
import cd4017be.rs_ctr2.lib.util.Utils;
import net.minecraft.inventory.*;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.network.PacketBuffer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import net.minecraftforge.items.ItemHandlerHelper;

/**A Container that offers improved data synchronization features
 * and support for {@link ISpecialSlot}s and {@link IFluidSlot}s.
 * @author CD4017BE */
public class AdvancedContainer extends Container
implements IServerPacketReceiver, IPlayerPacketReceiver, ContainerType.IHasType {

	protected final StateSyncAdv sync;
	public final InventoryPlayer inv;
	protected final int idxCount;
	private int playerInvS;
	private int playerInvE;
	private BitSet syncSlots = new BitSet();
	boolean hardInvUpdate = false;
	public final ArrayList<IQuickTransferHandler> transferHandlers = new ArrayList<>();
	private final ContainerType<?> menuType;

	public AdvancedContainer(
		ContainerType<?> type, int id, InventoryPlayer inv,
		StateSyncAdv sync, int idxCount
	) {
		this.menuType = type;
		this.windowId = id;
		this.sync = sync;
		this.inv = inv;
		this.idxCount = idxCount;
	}

	@Override
	public ContainerType<?> getType() {
		return menuType;
	}

	@Override
	public void addListener(IContainerListener listener) {
		if (listener instanceof EntityPlayerMP)
			sync.set.set(0);
		super.addListener(listener);
	}

	public void addPlayerInventory(int x, int y) {
		this.addPlayerInventory(x, y, false);
	}

	public void addPlayerInventory(int x, int y, boolean armor) {
		playerInvS = this.inventorySlots.size();
		playerInvE = playerInvS + (armor ? 41 : 36);
		for (int i = 0; i < 3; i++)
			for (int j = 0; j < 9; j++)
				this.addSlotToContainer(new HidableSlot(inv, i * 9 + j + 9, x + j * 18, y + i * 18));
		for (int i = 0; i < 9; i++)
			this.addSlotToContainer(new HidableSlot(inv, i, x + i * 18, y + 58));
		if (armor) {
			for (int i = 0; i < 4; i++)
				this.addSlotToContainer(new SlotArmor(inv, i + 36, x - 18, y - i * 18 + 36, EntityEquipmentSlot.values()[5 - i]));
			this.addSlotToContainer(new SlotArmor(inv, 40, x - 18, y + 58, EntityEquipmentSlot.OFFHAND));
		}
	}

	/** 1.16 name */
	@Override
	public Slot addSlotToContainer(Slot slot) {
		return super.addSlotToContainer(slot);
	}

	public void addSlotToContainer(Slot slot, boolean sync) {
		this.addSlotToContainer(slot);
		if (sync) {
			int n = syncSlots.cardinality();
			if (n < idxCount) {
				syncSlots.set(slot.slotNumber);
				this.sync.set(n, ItemStack.EMPTY);
			} else Lib.LOG.error(
				"Can't add another synced ItemSlot in {}, only {} channels reserved!",
				getClass(), idxCount
			);
		}
	}

	public void hardInvUpdate() {
		this.hardInvUpdate = true;
	}

	public boolean hasPlayerInv() {
		return playerInvS != playerInvE;
	}

	public int playerInvStart() {
		return playerInvS;
	}

	@Override
	public boolean mergeItemStack(ItemStack item, int ss, int se, boolean d) {
		ItemStack item1 = item.copy();
		if (item1.isStackable())
			for (int i = se - ss; i > 0 && item1.getCount() > 0; i--) {
				Slot slot = inventorySlots.get(d ? i + ss - 1 : se - i);
				ItemStack stack = slot.getStack();
				if (stack.isEmpty()) continue;
				if (slot instanceof ISpecialSlot) {
					ISpecialSlot s = (ISpecialSlot)slot;
					if ((item1 = s.insertItem(item1, false)).isEmpty()) {
						item.setCount(0);
						return true;
					} else if (s.insertHereOnly(item1)) {
						item.setCount(item1.getCount());
						return true;
					}
				} else if (ItemHandlerHelper.canItemStacksStack(stack, item1)) {
					int j = stack.getCount() + item1.getCount();
					int mxs = Math.min(item1.getMaxStackSize(), slot.getSlotStackLimit());
					if (j <= mxs) {
						item.setCount(0);
						stack.setCount(j);
						slot.onSlotChanged();
						return true;
					} else if (stack.getCount() < mxs) {
						item1.shrink(mxs - stack.getCount());
						stack.setCount(mxs);
						slot.onSlotChanged();
					}
				}
			}
		if (item1.getCount() > 0)
			for (int i = se - ss; i > 0; i--) {
				Slot slot = inventorySlots.get(d ? i + ss - 1 : se - i);
				if (slot.getStack().getCount() != 0) continue;
				if (slot instanceof ISpecialSlot) {
					ISpecialSlot s = (ISpecialSlot)slot;
					if ((item1 = s.insertItem(item1, false)).getCount() == 0) {
						item.setCount(0);
						return true;
					} else if (s.insertHereOnly(item1)) {
						item.setCount(item1.getCount());
						return true;
					}
				} else if (slot.isItemValid(item1)) {
					int mxs = slot.getItemStackLimit(item1);
					if (item1.getCount() <= mxs) {
						slot.putStack(item1.copy());
						slot.onSlotChanged();
						item.setCount(0);
						return true;
					} else {
						slot.putStack(item1.splitStack(mxs));
						slot.onSlotChanged();
					}
				}
			}
		if (item1.getCount() != item.getCount()) {
			item.setCount(item1.getCount());
			return true;
		} else return false;
	}

	@Override
	public ItemStack transferStackInSlot(EntityPlayer player, int id) {
		Slot slot = inventorySlots.get(id);
		if (slot == null || !slot.getHasStack()) return ItemStack.EMPTY;
		ItemStack stack = slot.getStack();
		ItemStack item = stack.copy();
		if (id >= playerInvS && id < playerInvE) {
			for (IQuickTransferHandler h : transferHandlers)
				if (h.transfer(stack, this)) break;
		} else mergeItemStack(stack, playerInvS, playerInvE, false);
		if (stack.getCount() == item.getCount()) return ItemStack.EMPTY;
		slot.onSlotChange(stack, item);
		slot.onSlotChanged();
		slot.onTake(player, stack);
		return item;
	}

	@Override
	public ItemStack slotClick(int s, int b, ClickType m, EntityPlayer player) {
		Slot slot = s >= 0 && s < inventorySlots.size() ? inventorySlots.get(s) : null;
		if (slot instanceof ISpecialSlot) {
			ISpecialSlot ss = (ISpecialSlot)slot;
			return ss.onClick(b, m, player, this);
		} else return super.slotClick(s, b, m, player);
	}

	@Override
	public void detectAndSendChanges() {
		if (hardInvUpdate && inv.player instanceof EntityPlayerMP) {
			((EntityPlayerMP)inv.player).isChangingQuantityOnly = false;
			hardInvUpdate = false;
		}
		super.detectAndSendChanges();
		if (inv.player.world.isRemote) return;
		detectChanges(sync.clear());
		sync.detectChanges();
		if(!sync.isEmpty()) {
			PacketBuffer pkt = preparePacket(this);
			sync.write(pkt);
			writeChanges(sync.set, pkt);
			sync.writeChanges(pkt);
			GNH_INSTANCE.sendToPlayer(pkt, (EntityPlayerMP)inv.player);
		}
	}

	protected void detectChanges(BitSet chng) {
		BitSet slots = syncSlots;
		for (int i = slots.nextSetBit(0), j = 0; i >= 0; i = slots.nextSetBit(i + 1), j++) {
			Slot slot = this.inventorySlots.get(i);
			ItemStack itemN = slot.getStack();
			ItemStack itemO = sync.get(j);
			if (!ItemStack.areItemStacksEqual(itemO, itemN))
				sync.set(j, itemN.copy());
		}
	}

	protected void writeChanges(BitSet chng, PacketBuffer pkt) {
		int i0 = sync.objIdxOfs();
		for (int i = chng.nextSetBit(i0); i > 0 && i - i0 < idxCount; i = chng.nextSetBit(i + 1)) {
			Object o = sync.get(i - i0);
			if (o instanceof ItemStack)
				ItemFluidUtil.writeItemHighRes(pkt, (ItemStack)o);
		}
	}

	protected void readChanges(BitSet chng, PacketBuffer pkt) throws Exception {
		BitSet slots = syncSlots;
		for (int i = slots.nextSetBit(0), j = sync.objIdxOfs(); i >= 0; i = slots.nextSetBit(i + 1), j++)
			if (chng.get(j))
				this.inventorySlots.get(i).putStack(ItemFluidUtil.readItemHighRes(pkt));
	}

	@Override
	public void putStackInSlot(int slotID, ItemStack stack) {
		if (syncSlots.get(slotID)) return;
		getSlot(slotID).putStack(stack);
	}

	@Override
	@SideOnly(Side.CLIENT)
	public void setAll(List<ItemStack> items) {
		int m = Math.min(items.size(), inventorySlots.size());
		for (int i = 0; i < m; ++i)
			putStackInSlot(i, items.get(i));
	}

	@Override
	public void handleServerPacket(PacketBuffer pkt) throws Exception {
		readChanges(sync.read(pkt), pkt);
		sync.readChanges(pkt);
	}

	@Override
	public void handlePlayerPacket(PacketBuffer pkt, EntityPlayerMP sender)
	throws Exception {
		for(Object e : sync.holders)
			if(e instanceof IPlayerPacketReceiver) {
				((IPlayerPacketReceiver)e).handlePlayerPacket(pkt, sender);
				return;
			}
	}

	@Override
	public boolean canInteractWith(EntityPlayer playerIn) {
		for(Object e : sync.holders)
			if(e instanceof TileEntity) {
				TileEntity te = (TileEntity)e;
				if(te.isInvalid() || te.getWorld() != playerIn.world) return false;
				if(te.getPos().distanceSqToCenter(playerIn.posX, playerIn.posY, playerIn.posZ) > 64) return false;
			}
		return true;
	}

	public BlockPos getPos() {
		for(Object e : sync.holders)
			if(e instanceof TileEntity)
				return ((TileEntity)e).getPos();
		return Utils.NOWHERE;
	}

	/** 1.16 Container.removed */
	@Override
	public void onContainerClosed(EntityPlayer player) {
		removed(player);
	}

	public void removed(EntityPlayer player) {
		super.onContainerClosed(player);
	}

	/** 1.16 Container.clearContainer */
	protected void clearContainer(EntityPlayer player, net.minecraft.world.World world, IInventory inv) {
		super.clearContainer(player, world, inv);
	}

}
