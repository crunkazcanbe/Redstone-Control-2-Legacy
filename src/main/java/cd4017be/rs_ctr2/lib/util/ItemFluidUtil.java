package cd4017be.rs_ctr2.lib.util;


import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.inventory.InventoryCrafting;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import static net.minecraftforge.fluids.Fluid.BUCKET_VOLUME;

import java.io.IOException;
import java.util.*;
import java.util.function.Predicate;
import java.util.function.ToIntFunction;

import net.minecraft.block.*;
import net.minecraft.block.material.Material;
import net.minecraft.entity.Entity;
import net.minecraftforge.fluids.Fluid;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.network.PacketBuffer;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraftforge.common.util.Constants.NBT;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.FluidUtil;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemHandlerHelper;
import net.minecraftforge.fml.common.registry.ForgeRegistries;

/**
 * 
 * @author CD4017BE
 */
public class ItemFluidUtil {

	public static final String Tag_ItemList = "Items", Tag_ItemIndex = "ItIdx", Tag_FluidList = "Fluids", Tag_FluidIndex = "FlIdx";

	public static boolean canSlotStack(ItemStack slot, ItemStack stack) {
		if (stack.isEmpty()) return false;
		if (slot.isEmpty()) return true;
		return slot.isItemEqual(stack) && (slot.hasTagCompound()
			? slot.getTagCompound().equals(stack.getTagCompound()) && slot.areCapsCompatible(stack)
			: !stack.hasTagCompound()
		);
	}

	public static void loadInventory(NBTTagList list, ItemStack[] inv) {
		Arrays.fill(inv, ItemStack.EMPTY);
		for (int i = 0; i < list.tagCount(); i++) {
			NBTTagCompound tag = list.getCompoundTagAt(i);
			int s = tag.getByte("slot") & 0xff;
			if (s < inv.length) inv[s] = new ItemStack(tag);
		}
	}

	public static NBTTagList saveInventory(ItemStack[] inv) {
		NBTTagList list = new NBTTagList();
		for (int i = 0; i < inv.length; i++)
			if (!inv[i].isEmpty()) {
				NBTTagCompound tag = new NBTTagCompound();
				inv[i].writeToNBT(tag);
				tag.setByte("slot", (byte)i);
				list.appendTag(tag);
			}
		return list;
	}

	public static ItemStack[] loadItems(NBTTagList list) {
		ItemStack[] items = new ItemStack[list.tagCount()];
		for (int i = 0; i < items.length; i++)
			items[i] = new ItemStack(list.getCompoundTagAt(i));
		return items;
	}

	public static void loadItems(NBTTagList list, ItemStack[] items) {
		int m = Math.min(items.length, list.tagCount());
		for (int i = 0; i < m; i++)
			items[i] = new ItemStack(list.getCompoundTagAt(i));
		Arrays.fill(items, m, items.length, ItemStack.EMPTY);
	}

	public static NBTTagList saveItems(ItemStack[] items) {
		NBTTagList list = new NBTTagList();
		for (ItemStack item : items)
			if (!item.isEmpty()) {
				NBTTagCompound tag = new NBTTagCompound();
				item.writeToNBT(tag);
				list.appendTag(tag);
			}
		return list;
	}

	/**
	 * writes an ItemStack to NBT using 32 bit stacksize resolution
	 * @param item
	 * @return
	 */
	public static NBTTagCompound saveItemHighRes(ItemStack item) {
		NBTTagCompound nbt = new NBTTagCompound();
		item.writeToNBT(nbt);
		nbt.removeTag("Count");
		nbt.setInteger("Num", item.getCount());
		return nbt;
	}

	/**
	 * loads an ItemStack from NBT using 32 bit stacksize resolution
	 * @param nbt
	 * @return
	 */
	public static ItemStack loadItemHighRes(NBTTagCompound nbt) {
		ItemStack item = new ItemStack(nbt);
		item.setCount(nbt.getInteger("Num"));
		return item;
	}

	/**Like {@link PacketBuffer#writeItemStack(ItemStack)} but stores
	 * stacksize with 32-bit precision instead of just 8-bit.
	 * @param buf packet to write
	 * @param stack ItemStack to serialize */
	public static void writeItemHighRes(PacketBuffer buf, ItemStack stack) {
		if (stack.isEmpty()) buf.writeBoolean(false);
		else {
			buf.writeBoolean(true);
			Item item = stack.getItem();
			buf.writeVarInt(Item.getIdFromItem(item));
			buf.writeVarInt(stack.getCount());
			buf.writeCompoundTag(
				item.isDamageable() || item.getShareTag()
					? item.getNBTShareTag(stack) : null
			);
		}
	}

	/**Like {@link PacketBuffer#readItemStack()} but loads
	 * stacksize with 32-bit precision instead of just 8-bit.
	 * @param buf packet to write
	 * @return deserialized ItemStack
	 * @throws IOException */
	public static ItemStack readItemHighRes(PacketBuffer buf) throws IOException {
		if (!buf.readBoolean()) return ItemStack.EMPTY;
		int i = buf.readVarInt();
		int j = buf.readVarInt();
		ItemStack itemstack = new ItemStack(Item.getItemById(i), j);
		itemstack.getItem().readNBTShareTag(itemstack, buf.readCompoundTag());
		return itemstack;
	}

	public static NBTTagList saveFluids(FluidStack[] fluids) {
		NBTTagList list = new NBTTagList();
		for (FluidStack fluid : fluids)
			if (fluid != null) {
				NBTTagCompound tag = new NBTTagCompound();
				fluid.writeToNBT(tag);
				list.appendTag(tag);
			}
		return list;
	}

	public static FluidStack[] loadFluids(NBTTagList list) {
		FluidStack[] fluids = new FluidStack[list.tagCount()];
		for (int i = 0; i < fluids.length; i++)
			fluids[i] = FluidStack.loadFluidStackFromNBT(list.getCompoundTagAt(i));
		return fluids;
	}

	public static void readBytes(byte[] dst, byte[] src, byte fallback) {
		int sl = src.length, dl = dst.length;
		System.arraycopy(src, 0, dst, 0, Math.min(sl, dl));
		if (sl < dl) Arrays.fill(dst, sl, dl, fallback);
	}

	/*public static InventoryCrafting craftingInventory(ItemStack[] grid, int size) {
		InventoryCrafting icr = new InventoryCrafting(CraftContDummy, size, size);
		int m = Math.min(grid.length, icr.getSizeInventory());
		for (int i = 0; i < m; i++)
			icr.setInventorySlotContents(i, grid[i]);
		return icr;
	}*/

	public static int transferItems(IItemHandler src, IItemHandler dst, IFilter<ItemStack, IItemHandler> extr, IFilter<ItemStack, IItemHandler> ins) {
		ItemStack stack;
		int n, m = 0;
		for (int i = 0; i < src.getSlots(); i++) {
			if ((n = (stack = src.extractItem(i, 65536, true)).getCount()) == 0) continue;
			if (extr != null && (n = (stack = extr.getExtract(stack, src)).getCount()) == 0) continue;
			if (ins != null) {
				if ((n = ins.insertAmount(stack, dst)) == 0) continue;
				stack = ItemHandlerHelper.copyStackWithSize(stack, n);
			}
 			if ((n -= ItemHandlerHelper.insertItemStacked(dst, stack, false).getCount()) > 0) {
 				src.extractItem(i, n, false);
 				m += n;
 			}
		}
		return m;
	}

	public static int findStack(ItemStack item, IItemHandler inv, int p) {
		if (item.isEmpty()) return -1;
		for (int i = p; i < inv.getSlots(); i++)
			if (ItemStack.areItemStacksEqual(item, inv.getStackInSlot(i))) return i;
		return -1;
	}

	public static ItemStack putInSlots(IItemHandler inv, ItemStack stack, int... slots) {
		for (int s : slots)
			if (inv.getStackInSlot(s).getCount() > 0 && (stack = inv.insertItem(s, stack, false)).getCount() == 0)
				return stack;
		for (int s : slots)
			if (inv.getStackInSlot(s).getCount() == 0 && (stack = inv.insertItem(s, stack, false)).getCount() == 0)
				break;
		return stack;
	}

	public static int drain(IItemHandler inv, ItemStack type, int am) {
		int m = 0;
		for (int i = 0; i < inv.getSlots() && m < am; i++) 
			if (ItemHandlerHelper.canItemStacksStack(type, inv.getStackInSlot(i))) {
				ItemStack stack = inv.extractItem(i, am - m, false);
				m += stack.getCount();
			}
		return m;
	}

	public static void addToList(ArrayList<ItemStack> list, ItemStack item) {
		for (ItemStack stack : list)
			if (ItemHandlerHelper.canItemStacksStack(item, stack)) {
				stack.grow(item.getCount());
				return;
			}
		list.add(item);
	}

	public static void addToList(ArrayList<FluidStack> list, FluidStack fluid) {
		for (FluidStack stack : list)
			if (fluid.isFluidEqual(stack)) {
				stack.amount += fluid.amount;
				return;
			}
		list.add(fluid);
	}

	public static ItemStack drain(IItemHandler inv, int am) {
		boolean mss = am < 0;
		if (mss) am = 65536;
		for (int i = 0; i < inv.getSlots(); i++) {
			ItemStack stack = inv.extractItem(i, am, true);
			if (stack.getCount() == 0) continue;
			return ItemHandlerHelper.copyStackWithSize(stack, drain(inv, stack, mss ? stack.getMaxStackSize() : am));
		}
		return ItemStack.EMPTY;
	}

	public static ItemStack drain(IItemHandler inv, ToIntFunction<ItemStack> filter) {
		for (int i = 0; i < inv.getSlots(); i++) {
			ItemStack stack = inv.extractItem(i, 1, true);
			int m;
			if (stack.getCount() > 0 && (m = filter.applyAsInt(stack)) > 0) {
				int n = inv.extractItem(i, m, false).getCount();
				while (n < m && ++i < inv.getSlots())
					if (ItemHandlerHelper.canItemStacksStack(inv.getStackInSlot(i), stack))
						n += inv.extractItem(i, m, false).getCount();
				stack.setCount(n);
				return stack;
			}
		}
		return ItemStack.EMPTY;
	}

	/*public static class StackedFluidAccess implements IFluidHandler {

		public final IFluidHandlerItem acc;
		private final int n;

		public StackedFluidAccess(ItemStack item) {
			this.n = item.getCount();
			if (n > 0) {
				this.acc = FluidUtil.getFluidHandler(ItemHandlerHelper.copyStackWithSize(item, 1));
			} else {
				this.acc = null;
			}
		}

		public boolean valid() {
			return acc != null;
		}

		@Override
		public int fill(FluidStack resource, boolean doFill) {
			if (n > 1) resource = new FluidStack(resource, resource.getAmount() / n);
			return acc.fill(resource, doFill) * n;
		}

		@Override
		public FluidStack drain(FluidStack resource, boolean doDrain) {
			if (n > 1) resource = new FluidStack(resource, resource.getAmount() / n);
			FluidStack stack = acc.drain(resource, doDrain);
			if (stack != null) stack.getAmount() *= n;
			return stack;
		}

		@Override
		public FluidStack drain(int maxDrain, boolean doDrain) {
			FluidStack stack = acc.drain(maxDrain / n, doDrain);
			if (stack != null) stack.getAmount() *= n;
			return stack;
		}

		public ItemStack result() {
			ItemStack item = acc.getContainer();
			item.setCount(item.getCount() * n);
			return item;
		}

	}*/

	/**
	 * drops an ItemStack at the position of given entity
	 * @param stack dropped stack
	 * @param entity entity to drop at
	 */
	public static void dropStack(ItemStack stack, Entity entity) {
		if (stack.isEmpty()) return;
		EntityItem ei = new EntityItem(entity.world, entity.posX, entity.posY, entity.posZ, stack);
		entity.world.spawnEntity(ei);
	}

	/**
	 * drops an ItemStack at the given block position
	 * @param stack dropped stack
	 * @param world the world
	 * @param pos position to drop at
	 */
	public static void dropStack(ItemStack stack, World world, BlockPos pos) {
		if (stack.isEmpty()) return;
		EntityItem ei = new EntityItem(world, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, stack);
		ei.setDefaultPickupDelay();
		world.spawnEntity(ei);
	}

	public static void writeFluidStack(PacketBuffer buf, FluidStack stack) {
		buf.writeCompoundTag(stack == null ? null : stack.writeToNBT(new NBTTagCompound()));
	}

	public static FluidStack readFluidStack(PacketBuffer buf) throws IOException {
		NBTTagCompound nbt = buf.readCompoundTag();
		return nbt == null ? null : FluidStack.loadFluidStackFromNBT(nbt);
	}

	public static NBTTagCompound createTag(ItemStack stack) {
		NBTTagCompound nbt = stack.getTagCompound();
		if (nbt == null) stack.setTagCompound(nbt = new NBTTagCompound());
		return nbt;
	}

	public static NBTTagCompound createTag(NBTTagCompound nbt, String key) {
		if (nbt.hasKey(key, NBT.TAG_COMPOUND)) return nbt.getCompoundTag(key);
		NBTTagCompound tag = new NBTTagCompound();
		nbt.setTag(key, tag);
		return tag;
	}

	public static Item item(String id) {
		return ForgeRegistries.ITEMS.getValue(new ResourceLocation(id));
	}

	/**@return source fluid at the given position (1 bucket) or null */
	public static FluidStack fluidAt(World world, BlockPos pos) {
		IFluidHandler h = FluidUtil.getFluidHandler(world, pos, null);
		if (h == null) return null;
		return h.drain(BUCKET_VOLUME, false);
	}

	public static FluidStack drainFluid(World world, BlockPos pos, Predicate<FluidStack> filter) {
		IFluidHandler h = FluidUtil.getFluidHandler(world, pos, null);
		if (h == null) return null;
		FluidStack fs = h.drain(BUCKET_VOLUME, false);
		if (fs == null || fs.amount < BUCKET_VOLUME || !filter.test(fs)) return null;
		return h.drain(BUCKET_VOLUME, true);
	}

	public static boolean placeFluid(World world, BlockPos pos, FluidStack stack) {
		if (stack == null || stack.getFluid() == null || !stack.getFluid().canBePlacedInWorld()) return false;
		IBlockState state = world.getBlockState(pos);
		Material material = state.getMaterial();
		if (!world.isAirBlock(pos) && material.isSolid() && !state.getBlock().isReplaceable(world, pos)) return false;
		return FluidUtil.tryPlaceFluid(null, world, pos, new net.minecraftforge.fluids.FluidTank(stack.copy(), stack.amount), stack.copy());
	}

/*
	public static class ItemType {
		public final ItemStack[] types;
		public final boolean meta;
		public final boolean nbt;
		public final int[] ores;
		/**
		 * An ItemType that matches all items
		 */
/*		public ItemType() 
		{
			this.types = null;
			this.ores = null;
			this.meta = false;
			this.nbt = false;
		}
		/**
		 * An ItemType that matches only the exact given items
		 * @param types the items to match
		 */
/*		public ItemType(ItemStack... types)
		{
			this.types = types;
			this.ores = null;
			this.meta = true;
			this.nbt = true;
		}
		/**
		 * This ItemType matches the given items with special flags
		 * @param meta Metadata flag (false = ignore different metadata)
		 * @param nbt NBT-data flag (false = ignore different NBT-data)
		 * @param ore OreDictionary flag (true = also matches if equal ore types)
		 * @param types the items to match
		 */
/*		public ItemType(boolean meta, boolean nbt, boolean ore, ItemStack... types)
		{
			this.types = types;
			this.meta = meta;
			this.nbt = nbt;
			if (ore) {
				Set<Integer> list = new HashSet<Integer>();
				for (int i = 0; i < types.length; i++)
					for (int j : OreDictionary.getOreIDs(types[i])) 
						list.appendTag(j);
				ores = new int[list.tagCount()];
				int n = 0;
				for (int i : list) ores[n++] = i;
			} else ores = null;
		}
		
		public boolean matches(ItemStack item) 
		{
			return getMatch(item) >= 0;
		}
		
		public int getMatch(ItemStack item)
		{
			if (item.isEmpty()) return -1;
			else if (types == null) return -1;
			for (int i = 0; i < types.length; i++) {
				ItemStack type = types[i];
				if (item.getItem() == type.getItem() && 
					(!meta || item.getItemDamage() == type.getItemDamage()) &&
					(!nbt || ItemStack.areItemStackTagsEqual(item, type)))
					return i;
			}
			if (ores == null) return -1;
			for (int o : OreDictionary.getOreIDs(item))
				for (int i = 0; i < ores.length; i++)
					if (ores[i] == o) return i;
			return -1;
		}
		
	}
*/

}
