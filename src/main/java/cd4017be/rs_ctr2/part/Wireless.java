package cd4017be.rs_ctr2.part;


import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.RayTraceResult;
import cd4017be.rs_ctr2.api.grid.*;
import cd4017be.rs_ctr2.lib.network.Sync;
import cd4017be.rs_ctr2.lib.part.OrientedPart;
import cd4017be.rs_ctr2.lib.util.ItemFluidUtil;
import cd4017be.rs_ctr2.lib.util.Orientation;
import cd4017be.rs_ctr2.api.IProbeInfo;
import cd4017be.rs_ctr2.item.WirelessItem;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
/**
 * @author CD4017BE */
public abstract class Wireless extends OrientedPart implements IProbeInfo {

	private final WirelessItem item;
	@Sync public int link;

	public Wireless(WirelessItem item) {
		super(1);
		this.item = item;
	}

	@Override
	public Item item() {
		return item;
	}

	@Override
	public void set(int pos, Orientation orient) {
		super.set(pos, orient);
		setBounds(pos, pos);
		setPort(0, pos, EnumFacing.NORTH, item.type);
	}

	@Override
	public Object getHandler(int port) {
		return this;
	}

	@Override
	public boolean isMaster(int port) {
		return false;
	}

	@Override
	public GridPart setHost(IGridHost host) {
		if (host != null) Link.load(this, 1, link);
		else Link.unload(this, 1, link);
		return super.setHost(host);
	}

	@Override
	public ItemStack asItemStack() {
		ItemStack stack = super.asItemStack();
		cd4017be.rs_ctr2.lib.util.NBTCompat.tag(stack).setInteger("link", link);
		return stack;
	}

	@Override
	public EnumActionResult
	onInteract(EntityPlayer player, EnumHand hand, RayTraceResult hit, int pos) {
		ItemStack stack = player.getHeldItemMainhand();
		if (hand != null) return EnumActionResult.PASS;
		if (!player.world.isRemote && stack.getItem() instanceof IGridItem) {
			IGridHost host = this.host;
			host.removePart(this);
			host.removeIfEmpty();
			if (stack.getItem() == item.pair && WirelessItem.hasLink(stack)) {
				stack.shrink(1);
				ItemFluidUtil.dropStack(super.asItemStack(), player);
			} else ItemFluidUtil.dropStack(asItemStack(), player);
		}
		return EnumActionResult.SUCCESS;
	}

}
