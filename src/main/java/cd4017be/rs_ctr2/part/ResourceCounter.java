package cd4017be.rs_ctr2.part;


import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.text.TextComponentTranslation;
import cd4017be.rs_ctr2.api.grid.port.ISignalReceiver;
import cd4017be.rs_ctr2.lib.network.Sync;
import cd4017be.rs_ctr2.lib.part.OrientedPart;
import cd4017be.rs_ctr2.lib.util.Orientation;
import cd4017be.rs_ctr2.api.IProbeInfo;
/**
 * @author CD4017BE */
public abstract class ResourceCounter extends OrientedPart
implements ISignalReceiver, IProbeInfo {

	ISignalReceiver out = ISignalReceiver.NOP;
	@Sync public int clk, state;
	@Sync public boolean empty;

	public ResourceCounter() {
		super(3);
	}

	@Override
	public void set(int pos, Orientation orient) {
		super.set(pos, orient);
		setBounds(pos, pos);
		setPort(0, pos, EnumFacing.SOUTH, TYPE_ID);
		setPort(1, pos, EnumFacing.NORTH, type());
		setPort(2, pos, EnumFacing.WEST, TYPE_ID);
	}


	@Override
	public Object getHandler(int port) {
		return port == 2 ? this : null;
	}

	@Override
	public void setHandler(int port, Object handler) {
		if (port == 0) (out = ISignalReceiver.of(handler)).updateInput(state);
		else if (port == 1) setSource(handler);
	}


	@Override
	public boolean isMaster(int port) {
		return port < 2;
	}

	@Override
	public void updateInput(int value, int rec) {
		if (--rec < 0 || (~clk & (clk = value)) == 0) return;
		value = state;
		count();
		if (state != value) out.updateInput(state, rec);
	}


	@Override
	public EnumActionResult
	onInteract(EntityPlayer player, EnumHand hand, RayTraceResult hit, int pos) {
		if (hand == null || !player.getHeldItem(hand).isEmpty())
			return super.onInteract(player, hand, hit, pos);
		if (player.world.isRemote) return EnumActionResult.SUCCESS;
		player.sendStatusMessage(new TextComponentTranslation(message(empty = !empty)), true);
		return EnumActionResult.SUCCESS;
	}

	protected abstract int type();
	protected abstract void setSource(Object handler);
	protected abstract void count();
	protected abstract String message(boolean empty);

}
