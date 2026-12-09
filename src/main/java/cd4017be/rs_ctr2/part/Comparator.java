package cd4017be.rs_ctr2.part;


import net.minecraft.util.EnumFacing;
import cd4017be.rs_ctr2.api.grid.port.ISignalReceiver;
import cd4017be.rs_ctr2.lib.util.Orientation;
import cd4017be.rs_ctr2.Content;
import net.minecraft.item.Item;
/**@author CD4017BE */
public class Comparator extends MultiInputGate {

	public Comparator() {
		super(2);
	}

	@Override
	public void set(int pos, Orientation orient) {
		super.set(pos, orient);
		setBounds(pos, pos);
		setPort(0, pos, EnumFacing.NORTH, ISignalReceiver.TYPE_ID);
		setPort(1, pos, EnumFacing.EAST, ISignalReceiver.TYPE_ID);
		setPort(2, pos, EnumFacing.WEST, ISignalReceiver.TYPE_ID);
	}

	@Override
	public boolean evaluate() {
		active = false;
		return host != null && state != (state = in[1] > in[0] ? -1 : 0);
	}

	@Override
	public Item item() {
		return Content.comparator;
	}

	@Override
	protected String info() {
		return "state.rs_ctr2.comp";
	}

}
