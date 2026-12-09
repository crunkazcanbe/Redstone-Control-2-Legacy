package cd4017be.rs_ctr2.part;


import net.minecraft.util.EnumFacing;
import static cd4017be.rs_ctr2.Content.power_splitter;

import cd4017be.rs_ctr2.api.grid.port.IEnergyAccess;
import cd4017be.rs_ctr2.lib.part.OrientedPart;
import cd4017be.rs_ctr2.lib.util.Orientation;
import cd4017be.rs_ctr2.api.IProbeInfo;
import net.minecraft.item.Item;
/**@author CD4017BE */
public class SplitterP extends OrientedPart
implements IEnergyAccess, IProbeInfo {

	IEnergyAccess src = IEnergyAccess.NOP;

	public SplitterP() {
		super(6);
	}

	@Override
	public void set(int pos, Orientation orient) {
		super.set(pos, orient);
		setBounds(pos, pos);
		setPort(0, pos, EnumFacing.NORTH, TYPE_ID);
		setPort(1, pos, EnumFacing.SOUTH, TYPE_ID);
		setPort(2, pos, EnumFacing.DOWN, TYPE_ID);
		setPort(3, pos, EnumFacing.UP, TYPE_ID);
		setPort(4, pos, EnumFacing.WEST, TYPE_ID);
		setPort(5, pos, EnumFacing.EAST, TYPE_ID);
	}

	@Override
	public Object getHandler(int port) {
		return port == 0 ? null : this;
	}

	@Override
	public void setHandler(int port, Object handler) {
		if (port == 0) src = IEnergyAccess.of(handler);
	}

	@Override
	public boolean isMaster(int channel) {
		return channel == 0;
	}

	@Override
	public int transferEnergy(int amount, boolean test, int rec) {
		return --rec < 0 ? 0 : src.transferEnergy(amount, test, rec);
	}

	@Override
	public Item item() {
		return power_splitter;
	}

	@Override
	public Object[] stateInfo() {
		int sto = -src.transferEnergy(-Integer.MAX_VALUE, true);
		int cap = src.transferEnergy(Integer.MAX_VALUE, true) + sto;
		return new Object[] {
			"state.rs_ctr2.power_splitter", sto, cap
		};
	}

}
