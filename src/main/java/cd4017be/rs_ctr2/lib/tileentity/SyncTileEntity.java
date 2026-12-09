package cd4017be.rs_ctr2.lib.tileentity;


import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import static cd4017be.rs_ctr2.lib.tick.GateUpdater.GATE_UPDATER;

import java.util.ArrayList;

import cd4017be.rs_ctr2.lib.network.IPlayerPacketReceiver;
import cd4017be.rs_ctr2.lib.network.IServerPacketReceiver;
import cd4017be.rs_ctr2.lib.network.SyncNetworkHandler;
import cd4017be.rs_ctr2.lib.tick.IGate;
import net.minecraft.client.Minecraft;
import net.minecraft.network.PacketBuffer;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/**A TileEntity with special fast synchronisation to nearby players.
 * @author CD4017BE */
public abstract class SyncTileEntity extends BaseTileEntity
implements IServerPacketReceiver, IPlayerPacketReceiver {

	public static double CLIENT_RANGE = 16.0 * 16.0, SERVER_RANGE = 20.0 * 20.0; // lib defaults: min_sync_radius 16 + ext 4

	private final ArrayList<EntityPlayerMP> watching = new ArrayList<>();
	protected boolean update;

	public SyncTileEntity() {}

	@Override
	protected void onUnload() {
		super.onUnload();
		watching.clear();
	}

	/**Initiate a fast sync to near players */
	public void updateDisplay() {
		if (!update && !watching.isEmpty()) {
			update = true;
			GATE_UPDATER.add((IGate)this::sendSync);
		}
		this.saveDirty();
	}

	@Override
	@SideOnly(Side.CLIENT)
	public double getMaxRenderDistanceSquared() {
		if (!update) {
			@SuppressWarnings("resource")
			EntityPlayer player = Minecraft.getMinecraft().player;
			if (pos.distanceSqToCenter(player.posX, player.posY, player.posZ) < CLIENT_RANGE) {
				update = true;
				SyncNetworkHandler.instance.sendToServer(
					SyncNetworkHandler.preparePacket(this)
				);
			}
		}
		return super.getMaxRenderDistanceSquared();
	}

	@Override
	public void handlePlayerPacket(PacketBuffer pkt, EntityPlayerMP sender) {
		if (pkt.isReadable() && pkt.getByte(pkt.readerIndex()) == -1) {
			pkt.readByte(); // grid left click (see GridClickHandler)
			if (this instanceof cd4017be.rs_ctr2.lib.block.BlockTE.ITEInteract && sender.getDistanceSq(pos) < 64)
				((cd4017be.rs_ctr2.lib.block.BlockTE.ITEInteract)this).onClicked(sender);
			return;
		}
		if (!sender.isEntityAlive() || watching.contains(sender)) return;
		watching.add(sender);
		SyncNetworkHandler.instance.sendToPlayer(makeSyncPacket(true), sender);
	}

	@Override
	@SideOnly(Side.CLIENT)
	public void handleServerPacket(PacketBuffer pkt) throws Exception {
		byte n = pkt.readByte();
		if (n == 0) update = false;
		else readSync(pkt, n);
	}

	private boolean sendSync() {
		update = false;
		for (int i = watching.size() - 1; i >= 0; i--) {
			EntityPlayerMP player = watching.get(i);
			if (player.isEntityAlive() && pos.distanceSqToCenter(player.posX, player.posY, player.posZ) < SERVER_RANGE) continue;
			watching.remove(i);
			PacketBuffer pkt = SyncNetworkHandler.preparePacket(this);
			pkt.writeByte(0);
			SyncNetworkHandler.instance.sendToPlayer(pkt, player);
		}
		if (!watching.isEmpty())
			SyncNetworkHandler.instance.sendToPlayers(makeSyncPacket(false), watching);
		return false;
	}

	private PacketBuffer makeSyncPacket(boolean full) {
		PacketBuffer pkt = SyncNetworkHandler.preparePacket(this);
		int p = pkt.writerIndex();
		pkt.writeByte(0);
		pkt.setByte(p, writeSync(pkt, full));
		return pkt;
	}

	/**@param pkt packet to write
	 * @param init whether this is the initial transmission
	 * @return first byte != 0 */
	protected abstract byte writeSync(PacketBuffer pkt, boolean init);

	/**@param pkt packet to read
	 * @param n first byte != 0 */
	protected abstract void readSync(PacketBuffer pkt, byte n);

}
