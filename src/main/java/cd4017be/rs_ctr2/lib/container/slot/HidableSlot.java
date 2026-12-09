package cd4017be.rs_ctr2.lib.container.slot;


import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.IInventory;
import net.minecraft.inventory.Slot;
import net.minecraft.item.ItemStack;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;


/**
 * @author CD4017BE
 *
 */
public class HidableSlot extends Slot {

	private boolean hidden, locked;

	/**
	 * @param inventoryIn
	 * @param index
	 * @param xPosition
	 * @param yPosition
	 */
	public HidableSlot(IInventory inventoryIn, int index, int xPosition, int yPosition) {
		super(inventoryIn, index, xPosition, yPosition);
	}

	@Override
	public boolean isItemValid(ItemStack stack) {return !locked;}

	@Override
	public boolean canTakeStack(EntityPlayer playerIn) {return !locked;}

	@Override
	@SideOnly(Side.CLIENT)
	public boolean isEnabled() {
		return !hidden;
	}

	public void hideSlot(boolean hidden) {
		this.hidden = hidden; 
	}

	public void lock() {
		this.locked = true;
	}

}
