package cd4017be.rs_ctr2.part;


import net.minecraft.util.EnumFacing;
import static cd4017be.rs_ctr2.Content.schmitt_trigger;

import cd4017be.rs_ctr2.api.grid.port.ISignalReceiver;
import cd4017be.rs_ctr2.lib.util.Orientation;
import net.minecraft.item.Item;
/**@author CD4017BE */
public class SchmittTrigger extends MultiInputGate {

	public SchmittTrigger() {
		super(3);
	}

	@Override
	public void set(int pos, Orientation orient) {
		super.set(pos, orient);
		setBounds(pos, pos);
		setPort(0, pos, EnumFacing.NORTH, ISignalReceiver.TYPE_ID);
		setPort(1, pos, EnumFacing.SOUTH, ISignalReceiver.TYPE_ID);
		setPort(2, pos, EnumFacing.EAST, ISignalReceiver.TYPE_ID);
		setPort(3, pos, EnumFacing.WEST, ISignalReceiver.TYPE_ID);
	}

	@Override
	public boolean evaluate() {
		active = false;
		if (host == null) return false;
		int s = ~state >> 31, v = in[0];
		int l = in[1 - s], h = in[2 + s];
		if (h > l ? v > l : v < l) return false;
		state = s;
		return true;
	}

	@Override
	public Item item() {
		return schmitt_trigger;
	}

	@Override
	protected String info() {
		return "state.rs_ctr2.schmitt_trigger";
	}

}
