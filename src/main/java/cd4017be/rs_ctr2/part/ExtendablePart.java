package cd4017be.rs_ctr2.part;


import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.RayTraceResult;
import cd4017be.rs_ctr2.api.grid.IGridHost;
import cd4017be.rs_ctr2.lib.part.OrientedPart;
import cd4017be.rs_ctr2.lib.util.Orientation;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.*;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import net.minecraftforge.client.model.ModelLoader;


/**
 * @author CD4017BE */
public abstract class ExtendablePart extends OrientedPart {

	public ExtendablePart(int ports) {
		super(ports);
	}

	@Override
	public void set(int pos, Orientation orient) {
		super.set(pos, orient);
		setBounds(pos, pos + (pos >> 6 & 3));
	}

	@Override
	public ItemStack asItemStack() {
		return new ItemStack(item(), (pos >> 6 & 3) + 1);
	}

	@Override
	public EnumActionResult
	onInteract(EntityPlayer player, EnumHand hand, RayTraceResult hit, int pos) {
		ItemStack stack;
		if (hand == null || (stack = player.getHeldItem(hand)).getItem() != item())
			return super.onInteract(player, hand, hit, pos);
		EnumFacing d = hit.sideHit, r = orient.r;
		if (d != r && d != r.getOpposite()) return EnumActionResult.PASS;
		if (player.world.isRemote) return EnumActionResult.SUCCESS;
		pos = this.pos;
		if (d == r) {
			if ((pos & 3) + (pos >> 6 & 3) >= 3) return EnumActionResult.FAIL;
			pos += 64;
		} else {
			if ((pos & 3) == 0) return EnumActionResult.FAIL;
			pos += 63;
		}
		if (!player.isCreative()) stack.shrink(1);
		IGridHost host = this.host;
		host.removePart(this);
		set(pos, orient);
		host.addPart(this);
		return EnumActionResult.SUCCESS;
	}

	@Override
	protected ResourceLocation model() {
		ResourceLocation res = item().getRegistryName();
		return new ResourceLocation(res.getResourceDomain(), "part/" + res.getResourcePath() + (pos >> 6 & 3));
	}

	@SideOnly(Side.CLIENT)
	public static void registerModels(Item item) {
		ResourceLocation res = item.getRegistryName();
		for (int i = 0; i < 4; i++)
			cd4017be.rs_ctr2.lib.render.GridModels.addSpecialModel(new ResourceLocation(
				res.getResourceDomain(), "part/" + res.getResourcePath() + i
			));
	}

}
