package cd4017be.rs_ctr2;

import cd4017be.rs_ctr2.api.grid.IGridHost;
import cd4017be.rs_ctr2.api.grid.IGridItem;
import cd4017be.rs_ctr2.lib.block.BlockTE.ITEInteract;
import cd4017be.rs_ctr2.lib.network.SyncNetworkHandler;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.tileentity.TileEntity;
import net.minecraftforge.event.entity.player.PlayerInteractEvent.LeftClickBlock;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

/**1.16 GridItem.canAttackBlock: left-clicking a microblock structure while holding a
 * grid item removes the clicked part instead of mining the whole block.
 * Client cancels the dig and sends a sync packet to the TileEntity (byte -1 = left click),
 * the server side event is cancelled so creative mode doesn't destroy the block. */
public class GridClickHandler {

	@SubscribeEvent(priority = EventPriority.HIGH)
	public void onLeftClick(LeftClickBlock ev) {
		EntityPlayer player = ev.getEntityPlayer();
		if (!(player.getHeldItemMainhand().getItem() instanceof IGridItem)) return;
		TileEntity te = ev.getWorld().getTileEntity(ev.getPos());
		if (!(te instanceof IGridHost && te instanceof ITEInteract)) return;
		ev.setCanceled(true);
		if (ev.getWorld().isRemote && Main.proxy.leftClickCooldown()) {
			net.minecraft.network.PacketBuffer pkt = SyncNetworkHandler.preparePacket(te.getPos());
			pkt.writeByte(-1);
			SyncNetworkHandler.instance.sendToServer(pkt);
		}
	}

}
