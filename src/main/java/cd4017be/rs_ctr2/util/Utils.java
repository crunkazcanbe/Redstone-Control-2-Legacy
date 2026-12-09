package cd4017be.rs_ctr2.util;


import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.EnumDyeColor;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumHand;
import javax.annotation.Nullable;

import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.item.ItemStack;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/**
 * @author CD4017BE */
public class Utils {

	/**@param quad to be colored (gets modified)
	 * @param c 0xAABBGGRR color
	 * @return quad
	 * @see #RGBtoBGR(int) */
	@SideOnly(Side.CLIENT)
	public static BakedQuad colorQuad(BakedQuad quad, int c) {
		int[] vert = quad.getVertexData();
		int stride = vert.length >> 2;
		for (int i = 3; i < vert.length; i += stride) vert[i] = c;
		return quad;
	}

	/**@param player
	 * @param hand
	 * @return color for held item */
	public static @Nullable EnumDyeColor heldColor(EntityPlayer player, @Nullable EnumHand hand) {
		if (hand == null) return null;
		ItemStack stack = player.getHeldItem(hand);
		return stack.isEmpty() ? null : cd4017be.rs_ctr2.lib.util.Utils.dyeColor(stack);
	}

	/**@param player
	 * @param action to run only on server side
	 * @return {@link EnumActionResult#sidedSuccess(client)} */
	public static EnumActionResult serverAction(EntityPlayer player, Runnable action) {
		return serverAction(player.world.isRemote, action);
	}

	/**@param client
	 * @param action to run only on server side
	 * @return {@link EnumActionResult#sidedSuccess(client)} */
	public static EnumActionResult serverAction(boolean client, Runnable action) {
		if (client) return EnumActionResult.SUCCESS;
		action.run();
		return EnumActionResult.SUCCESS;
	}

	/**@param c color in 1: 0xAARRGGBB or 2: 0xAABBGGRR format
	 * @return the given color converted from format 1 to 2 or vice versa. */
	public static int RGBtoBGR(int c) {
		return c & 0xff00ff00 | c << 16 & 0xff0000 | c >> 16 & 0xff;
	}

}
