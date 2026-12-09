package cd4017be.rs_ctr2.lib.util;

import java.lang.reflect.Field;

import net.minecraft.nbt.NBTBase;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagLongArray;
import net.minecraftforge.fml.common.ObfuscationReflectionHelper;

/**1.12 has NBTTagLongArray but no accessor for its content. */
public class NBTCompat {

	private static final Field DATA = ObfuscationReflectionHelper.findField(NBTTagLongArray.class, "field_193587_b");

	public static long[] getLongArray(NBTBase tag) {
		if (!(tag instanceof NBTTagLongArray)) return new long[0];
		try {
			return (long[])DATA.get(tag);
		} catch (IllegalAccessException e) {
			throw new RuntimeException(e);
		}
	}

	public static long[] getLongArray(NBTTagCompound nbt, String key) {
		return getLongArray(nbt.getTag(key));
	}

	/** 1.16 cd4017be.rs_ctr2.lib.util.NBTCompat.tag(ItemStack) */
	public static NBTTagCompound tag(net.minecraft.item.ItemStack stack) {
		NBTTagCompound nbt = stack.getTagCompound();
		if (nbt == null) stack.setTagCompound(nbt = new NBTTagCompound());
		return nbt;
	}

	public static void putLongArray(NBTTagCompound nbt, String key, long[] arr) {
		nbt.setTag(key, new NBTTagLongArray(arr));
	}

}
