package cd4017be.rs_ctr2.part;


import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.RayTraceResult;
import static cd4017be.rs_ctr2.lib.network.Sync.GUI;
import static cd4017be.rs_ctr2.lib.network.Sync.SAVE;
import static cd4017be.rs_ctr2.Content.const_inc;

import cd4017be.rs_ctr2.lib.container.IUnnamedContainerProvider;
import cd4017be.rs_ctr2.lib.network.IPlayerPacketReceiver;
import cd4017be.rs_ctr2.lib.network.Sync;
import cd4017be.rs_ctr2.container.ContainerConstant;
import net.minecraft.inventory.Container;
import net.minecraft.item.Item;
import net.minecraft.network.PacketBuffer;
/**
 * @author CD4017BE */
public class ConstInc  extends DirectGate
implements IUnnamedContainerProvider, IPlayerPacketReceiver {

	@Sync(to = SAVE|GUI)
	public int value = 1;

	@Override
	public Item item() {
		return const_inc;
	}

	protected int result() {
		return in + value;
	}

	@Override
	public EnumActionResult
	onInteract(EntityPlayer player, EnumHand hand, RayTraceResult hit, int pos) {
		if (hand == null || player.isSneaking())
			return super.onInteract(player, hand, hit, pos);
		if (player.world.isRemote) return EnumActionResult.SUCCESS;
		cd4017be.rs_ctr2.lib.network.GuiNetworkHandler.openGui((net.minecraft.entity.player.EntityPlayerMP)player, this, (java.util.function.Consumer<net.minecraft.network.PacketBuffer>)null);
		return EnumActionResult.SUCCESS;
	}

	@Override
	public Container createMenu(int id, InventoryPlayer inv, EntityPlayer player) {
		return new ContainerConstant(id, inv, this);
	}

	@Override
	public void handlePlayerPacket(PacketBuffer pkt, EntityPlayerMP sender)
	throws Exception {
		int v = pkt.readInt();
		if (v != value) {
			value = v;
			out.updateInput(result());
		}
	}

	@Override
	public Object[] stateInfo() {
		return new Object[]{
			"state.rs_ctr2.const_inc",
			value, in, result()
		};
	}

}
