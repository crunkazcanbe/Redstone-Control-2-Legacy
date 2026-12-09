package cd4017be.rs_ctr2.part;


import net.minecraft.util.EnumFacing;
import static cd4017be.rs_ctr2.Content.product_gate;

import cd4017be.rs_ctr2.api.grid.port.ISignalReceiver;
import cd4017be.rs_ctr2.lib.util.Orientation;
import net.minecraft.item.Item;
/**@author CD4017BE */
public class MultiplyGate extends MultiInputGate {

	public MultiplyGate() {
		super(3);
	}

	@Override
	public void set(int pos, Orientation orient) {
		super.set(pos, orient);
		setBounds(pos, pos);
		setPort(0, pos, EnumFacing.NORTH, ISignalReceiver.TYPE_ID);
		setPort(1, pos, EnumFacing.SOUTH, ISignalReceiver.TYPE_ID);
		setPort(2, pos, EnumFacing.WEST, ISignalReceiver.TYPE_ID);
		setPort(3, pos, EnumFacing.EAST, ISignalReceiver.TYPE_ID);
	}

	@Override
	public boolean evaluate() {
		active = false;
		return host != null && state != (state = (int)((long)in[0] * (long)in[1] >> in[2]));
	}

	@Override
	public Item item() {
		return product_gate;
	}

	@Override
	protected String info() {
		return "state.rs_ctr2.multiply";
	}

}
