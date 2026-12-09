package cd4017be.rs_ctr2.part;


import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.RayTraceResult;
import static cd4017be.rs_ctr2.lib.network.Sync.GUI;
import static cd4017be.rs_ctr2.lib.network.Sync.SAVE;
import static cd4017be.rs_ctr2.Content.constant;

import cd4017be.rs_ctr2.api.grid.port.ISignalReceiver;
import cd4017be.rs_ctr2.lib.container.IUnnamedContainerProvider;
import cd4017be.rs_ctr2.lib.network.IPlayerPacketReceiver;
import cd4017be.rs_ctr2.lib.network.Sync;
import cd4017be.rs_ctr2.lib.part.OrientedPart;
import cd4017be.rs_ctr2.lib.util.Orientation;
import cd4017be.rs_ctr2.api.IProbeInfo;
import cd4017be.rs_ctr2.container.ContainerConstant;
import net.minecraft.item.Item;
import net.minecraft.network.PacketBuffer;
/**@author CD4017BE */
public class Constant extends OrientedPart
implements IUnnamedContainerProvider, IPlayerPacketReceiver, IProbeInfo {

	ISignalReceiver out = ISignalReceiver.NOP;
	@Sync(to = SAVE|GUI)
	public int value;

	public Constant() {
		super(1);
	}

	@Override
	public void set(int pos, Orientation orient) {
		super.set(pos, orient);
		setBounds(pos, pos);
		setPort(0, pos, EnumFacing.NORTH, ISignalReceiver.TYPE_ID);
	}

	@Override
	public Object getHandler(int port) {
		return null;
	}

	@Override
	public void setHandler(int port, Object handler) {
		if (handler instanceof ISignalReceiver)
			(out = (ISignalReceiver)handler).updateInput(value);
		else out = ISignalReceiver.NOP;
	}

	@Override
	public boolean isMaster(int channel) {
		return true;
	}

	@Override
	public Item item() {
		return constant;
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
	public ContainerConstant createMenu(int id, InventoryPlayer inv, EntityPlayer player) {
		return new ContainerConstant(id, inv, this);
	}

	@Override
	public void handlePlayerPacket(PacketBuffer pkt, EntityPlayerMP sender)
	throws Exception {
		int v = pkt.readInt();
		if (v != value)
			out.updateInput(value = v);
	}

	@Override
	public Object[] stateInfo() {
		return new Object[]{"state.rs_ctr2.in", value};
	}

}
