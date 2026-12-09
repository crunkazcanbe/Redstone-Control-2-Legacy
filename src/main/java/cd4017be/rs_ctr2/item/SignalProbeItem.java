package cd4017be.rs_ctr2.item;


import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.nbt.NBTBase;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagIntArray;
import net.minecraft.nbt.NBTTagLongArray;
import net.minecraft.nbt.NBTTagString;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.world.IBlockAccess;
import java.util.Objects;

import org.apache.commons.lang3.ArrayUtils;

import cd4017be.rs_ctr2.api.grid.*;
import cd4017be.rs_ctr2.lib.item.DocumentedItem;
import cd4017be.rs_ctr2.lib.text.TooltipUtil;
import cd4017be.rs_ctr2.api.IProbeInfo;
import net.minecraft.entity.Entity;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.*;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraftforge.common.util.Constants.NBT;

/** @author CD4017BE */
public class SignalProbeItem extends DocumentedItem implements IGridItem {

	public SignalProbeItem(Properties p) {
		super(p);
	}

	@Override
	public GridPart createPart() {
		return null;
	}

	@Override
	public boolean
	doesSneakBypassUse(ItemStack stack, IBlockAccess world, BlockPos pos, EntityPlayer player) {
		return world.getTileEntity(pos) instanceof IGridHost;
	}

	@Override
	public EnumActionResult onInteract(
		IGridHost grid, ItemStack stack, EntityPlayer player, EnumHand hand, RayTraceResult hit
	) {
		if (hand == null) return EnumActionResult.PASS;
		int pos = IGridHost.target(hit, false);
		if (pos < 0) return EnumActionResult.PASS;
		if (player.world.isRemote) return EnumActionResult.SUCCESS;
		
		NBTTagCompound nbt = cd4017be.rs_ctr2.lib.util.NBTCompat.tag(stack);
		nbt.setByte("gp", (byte)pos);
		nbt.setLong("bp", hit.getBlockPos().toLong());
		return EnumActionResult.SUCCESS;
	}

	@SuppressWarnings("resource")
	@Override
	public EnumActionResult onItemUse(
		EntityPlayer player, World world, BlockPos pos, EnumHand hand,
		net.minecraft.util.EnumFacing facing, float hitX, float hitY, float hitZ
	) {
		if (world.isRemote) return EnumActionResult.SUCCESS;
		TileEntity te = world.getTileEntity(pos);
		if (te instanceof IGridHost) {
			EnumActionResult r = onInteract((IGridHost)te, player.getHeldItem(hand), player, hand,
				new RayTraceResult(new net.minecraft.util.math.Vec3d(pos.getX() + hitX, pos.getY() + hitY, pos.getZ() + hitZ), facing, pos));
			if (r != EnumActionResult.PASS) return r;
		}
		NBTTagCompound nbt = cd4017be.rs_ctr2.lib.util.NBTCompat.tag(player.getHeldItem(hand));
		nbt.setByte("gp", (byte)-1);
		nbt.setLong("bp", pos.toLong());
		if (player instanceof net.minecraft.entity.player.EntityPlayerMP)
			cd4017be.rs_ctr2.Main.ITEM_USED_ON_BLOCK.trigger((net.minecraft.entity.player.EntityPlayerMP)player, player.getHeldItem(hand));
		return EnumActionResult.SUCCESS;
	}

	@Override
	public void onUpdate(
		ItemStack stack, World world, Entity entity, int slot, boolean sel
	) {
		if(!sel || world.isRemote) return;
		NBTTagCompound nbt = cd4017be.rs_ctr2.lib.util.NBTCompat.tag(stack);
		BlockPos pos = BlockPos.fromLong(nbt.getLong("bp"));
		if (pos.distanceSqToCenter(entity.posX, entity.posY, entity.posZ) > 64) {
			nbt.removeTag("ports");
			nbt.removeTag("info");
			return;
		}
		TileEntity te = world.getTileEntity(pos);
		byte gp = nbt.getByte("gp");
		if (gp >= 0 && te instanceof IGridHost) {
			IGridHost host = (IGridHost)te;
			long m = 1L << gp;
			GridPart part = host.findPart(p -> (p.bounds & m) != 0 && p.ports.length > 0);
			if (part != null) {
				packInfo(nbt, part);
				return;
			} else nbt.setByte("gp", (byte)-1);
		}
		packInfo(nbt, te);
	}

	private static void packInfo(NBTTagCompound nbt, Object info) {
		//ports:
		if (info instanceof IGridPortHolder)
			nbt.setTag("ports", ((IGridPortHolder)info).extPorts().serializeNBT());
		else if (info instanceof GridPart) {
			short[] ports = ((GridPart)info).ports;
			int[] arr = new int[ports.length];
			for (int i = 0; i < ports.length; i++)
				arr[i] = ports[i] & 0xffff
				| (((GridPart)info).isMaster(i) ? 0x90000000 : 0x10000000);
			nbt.setIntArray("ports", arr);
		} else nbt.setIntArray("ports", ArrayUtils.EMPTY_INT_ARRAY);
		//info:
		Object[] args = info instanceof IProbeInfo ?
			((IProbeInfo)info).stateInfo() : null;
		if (args == null || args.length < 1) {
			nbt.removeTag("info");
			return;
		}
		NBTTagCompound tag = new NBTTagCompound();
		tag.setString("key", Objects.toString(args[0]));
		for (int i = 1; i < args.length; i++) {
			String key = Integer.toString(i - 1);
			Object o = args[i];
			if (o instanceof Double || o instanceof Float)
				tag.setDouble(key, ((Number)o).doubleValue());
			else if (o instanceof Long)
				tag.setLong(key, (Long)o);
			else if (o instanceof Number)
				tag.setInteger(key, ((Number)o).intValue());
			else if (o instanceof Boolean)
				tag.setBoolean(key, (Boolean)o);
			else tag.setString(key, Objects.toString(o));
		}
		nbt.setTag("info", tag);
	}

	public static int[] readPorts(NBTTagCompound nbt) {
		NBTBase tag = nbt.getTag("ports");
		if (tag instanceof NBTTagIntArray)
			return ((NBTTagIntArray)tag).getIntArray();
		if (tag instanceof NBTTagLongArray) {
			long[] arr = cd4017be.rs_ctr2.lib.util.NBTCompat.getLongArray(tag);
			int[] ports = new int[arr.length];
			for (int i = 0; i < arr.length; i++)
				ports[i] = (int)(arr[i] >> 32);
			return ports;
		}
		return null;
	}

	public static String readInfo(NBTTagCompound nbt) {
		nbt = nbt.getCompoundTag("info");
		if (nbt.hasNoTags()) return TooltipUtil.translate("state.rs_ctr2.none");
		String key = nbt.getString("key");
		Object[] args = new Object[nbt.getSize() - 1];
		for (String k : nbt.getKeySet()) {
			try {
				int i = Integer.parseInt(k);
				if (i >= args.length) continue;
				NBTBase tag = nbt.getTag(k);
				switch(tag.getId()) {
				case NBT.TAG_BYTE: args[i] = ((NBTPrimitive)tag).getByte() != 0; break;
				case NBT.TAG_INT: args[i] = ((NBTPrimitive)tag).getInt(); break;
				case NBT.TAG_LONG: args[i] = ((NBTPrimitive)tag).getLong(); break;
				case NBT.TAG_DOUBLE: args[i] = ((NBTPrimitive)tag).getDouble(); break;
				case NBT.TAG_STRING: args[i] = TooltipUtil.translate(((NBTTagString)tag).getString()); break;
				default: continue;
				}
			} catch (NumberFormatException e) {}
		}
		return TooltipUtil.format(key, args);
	}

	@Override
	public boolean shouldCauseReequipAnimation(ItemStack oldStack, ItemStack newStack, boolean slotChanged) {
		return slotChanged || oldStack.getItem() != newStack.getItem();
	}

	@Override
	public boolean canDestroyBlockInCreative(World world, BlockPos pos, ItemStack stack, EntityPlayer player) {
		return false;
	}

}
