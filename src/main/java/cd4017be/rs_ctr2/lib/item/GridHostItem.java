package cd4017be.rs_ctr2.lib.item;

import cd4017be.rs_ctr2.lib.block.BlockTE;
import cd4017be.rs_ctr2.lib.container.ContainerGrid;
import cd4017be.rs_ctr2.lib.container.IUnnamedContainerProvider;
import cd4017be.rs_ctr2.lib.network.GuiNetworkHandler;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.inventory.Container;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ActionResult;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumHand;
import net.minecraft.world.World;

/**Microblock structure item: right-click in air opens the structure editor (rotate/shift/merge).
 * @author CD4017BE (1.12 port) */
public class GridHostItem extends TEModeledItem implements IUnnamedContainerProvider {

	public GridHostItem(BlockTE<?> id, DocumentedItem.Properties p) {
		super(id, p);
	}

	@Override
	public ActionResult<ItemStack> onItemRightClick(World world, EntityPlayer player, EnumHand hand) {
		if (hand == EnumHand.OFF_HAND) return super.onItemRightClick(world, player, hand);
		if (!world.isRemote) {
			int slot = player.inventory.currentItem;
			GuiNetworkHandler.openGui((EntityPlayerMP)player, this, pkt -> pkt.writeByte(slot));
		}
		return new ActionResult<>(EnumActionResult.SUCCESS, player.getHeldItem(hand));
	}

	@Override
	public Container createMenu(int id, InventoryPlayer inv, EntityPlayer player) {
		return new ContainerGrid(id, inv, inv.currentItem);
	}

}
