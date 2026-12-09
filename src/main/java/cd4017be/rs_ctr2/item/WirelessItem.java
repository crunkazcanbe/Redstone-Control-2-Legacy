package cd4017be.rs_ctr2.item;


import net.minecraft.client.util.ITooltipFlag;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.EnumRarity;
import net.minecraft.nbt.NBTTagCompound;
import java.util.List;
import java.util.function.Supplier;

import cd4017be.rs_ctr2.api.grid.Link;
import cd4017be.rs_ctr2.lib.text.TooltipUtil;
import cd4017be.rs_ctr2.lib.util.ItemFluidUtil;
import cd4017be.rs_ctr2.part.Wireless;
import cd4017be.rs_ctr2.part.WirelessMaster;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.world.World;
import net.minecraftforge.common.util.Constants.NBT;
import net.minecraftforge.registries.IForgeRegistry;

/**
 * @author CD4017BE */
public class WirelessItem extends OrientedPartItem<Wireless> {

	public final WirelessItem pair;
	public final int type;

	public WirelessItem(Properties p, Supplier<Wireless> factory, int type) {
		super(p, factory);
		this.type = type;
		this.pair = new WirelessItem(p, this);
	}

	private WirelessItem(Properties p, WirelessItem item) {
		super(p, null);
		this.type = item.type;
		this.pair = item;
	}

	public void register(
		IForgeRegistry<Item> registry,
		ResourceLocation main, ResourceLocation master
	) {
		registry.registerAll(
			this.setRegistryName(main),
			pair.setRegistryName(master)
		);
	}

	@Override
	public EnumRarity getRarity(ItemStack stack) {
		return hasLink(stack) ? EnumRarity.RARE : EnumRarity.COMMON;
	}

	@Override
	public void addInformation(
		ItemStack stack, World world, List<String> tooltip, ITooltipFlag flag
	) {
		if (hasLink(stack)) tooltip.add(
			TooltipUtil.format("item.wireless.link", stack.getTagCompound().getInteger("link"))
		);
		super.addInformation(stack, world, tooltip, flag);
	}

	@Override
	public Wireless createPart() {
		return factory != null ? factory.get() : new WirelessMaster(this);
	}

	@Override
	protected void onPlace(Wireless part, ItemStack stack, EntityPlayer player) {
		if (hasLink(stack)) part.link = stack.getTagCompound().getInteger("link");
		else {
			ItemStack stack1 = new ItemStack(pair);
			cd4017be.rs_ctr2.lib.util.NBTCompat.tag(stack1).setInteger("link", part.link = Link.newId());
			ItemFluidUtil.dropStack(stack1, player);
		}
		super.onPlace(part, stack, player);
	}

	public static boolean hasLink(ItemStack stack) {
		NBTTagCompound nbt = stack.getTagCompound();
		return nbt != null && nbt.hasKey("link", NBT.TAG_INT);
	}

}
