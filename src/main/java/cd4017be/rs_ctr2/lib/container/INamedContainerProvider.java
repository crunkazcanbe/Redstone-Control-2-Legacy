package cd4017be.rs_ctr2.lib.container;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.inventory.Container;
import net.minecraft.util.text.ITextComponent;

/**1.16 INamedContainerProvider stand-in. */
public interface INamedContainerProvider {

	Container createMenu(int id, InventoryPlayer inv, EntityPlayer player);

	ITextComponent getDisplayName();

}
