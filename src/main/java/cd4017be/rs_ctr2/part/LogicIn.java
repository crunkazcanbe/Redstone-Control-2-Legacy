package cd4017be.rs_ctr2.part;


import net.minecraft.util.EnumFacing;
import static cd4017be.rs_ctr2.Content.logic_in;

import net.minecraft.item.Item;
/**@author CD4017BE */
public class LogicIn extends AnalogIn {

	@Override
	public Item item() {
		return logic_in;
	}

	@Override
	public boolean evaluate() {
		active = false;
		if (host == null) return false;
		EnumFacing dir = orient.b.getOpposite();
		int old = state;
		return (state =
			(host.world().getRedstonePower(host.pos().offset(dir), dir) > 0) ? -1 : 0
		) != old;
	}

}
