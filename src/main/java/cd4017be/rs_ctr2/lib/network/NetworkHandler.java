package cd4017be.rs_ctr2.lib.network;

import java.util.Collection;

import org.apache.logging.log4j.Marker;
import org.apache.logging.log4j.MarkerManager;

import cd4017be.rs_ctr2.lib.Lib;
import io.netty.buffer.Unpooled;
import net.minecraft.client.Minecraft;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.network.NetHandlerPlayServer;
import net.minecraft.network.PacketBuffer;
import net.minecraftforge.fml.common.FMLCommonHandler;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.network.FMLEventChannel;
import net.minecraftforge.fml.common.network.FMLNetworkEvent.ClientCustomPacketEvent;
import net.minecraftforge.fml.common.network.FMLNetworkEvent.ServerCustomPacketEvent;
import net.minecraftforge.fml.common.network.NetworkRegistry;
import net.minecraftforge.fml.common.network.internal.FMLProxyPacket;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/**1.12 port: raw PacketBuffer channel on top of an {@link FMLEventChannel}.
 * Packets are handed to the main thread before processing.
 * @author CD4017BE */
public abstract class NetworkHandler implements IServerPacketReceiver, IPlayerPacketReceiver {

	private static final long LOG_INTERVAL = 1000;
	public static final Marker NETWORK = MarkerManager.getMarker("Network");

	public final FMLEventChannel eventChannel;
	public final String channel;
	private long lastErr;
	private int errCount;

	/**@param channel packet channel id (max 20 chars) */
	protected NetworkHandler(String channel) {
		this.channel = channel;
		this.eventChannel = NetworkRegistry.INSTANCE.newEventDrivenChannel(channel);
		eventChannel.register(this);
	}

	protected abstract String version();

	@SubscribeEvent
	public void onClientPacket(ClientCustomPacketEvent e) {
		PacketBuffer data = copy(e.getPacket().payload());
		clientTask(() -> {
			try {
				handleServerPacket(data);
			} catch (Exception ex) {
				logError(data, "SERVER", ex);
			}
		});
	}

	@SideOnly(Side.CLIENT)
	private static void clientTask(Runnable r) {
		Minecraft.getMinecraft().addScheduledTask(r);
	}

	@SubscribeEvent
	public void onServerPacket(ServerCustomPacketEvent e) {
		PacketBuffer data = copy(e.getPacket().payload());
		EntityPlayerMP player = ((NetHandlerPlayServer)e.getHandler()).player;
		player.getServerWorld().addScheduledTask(() -> {
			try {
				handlePlayerPacket(data, player);
			} catch (Exception ex) {
				logError(data, "PLAYER \"" + player.getName() + "\"", ex);
			}
		});
	}

	private static PacketBuffer copy(io.netty.buffer.ByteBuf buf) {
		PacketBuffer p = new PacketBuffer(Unpooled.buffer(buf.readableBytes()));
		p.writeBytes(buf, buf.readerIndex(), buf.readableBytes());
		return p;
	}

	protected void logError(PacketBuffer buf, String source, Exception e) {
		long t = System.currentTimeMillis();
		if (t - lastErr < LOG_INTERVAL) errCount++;
		else {
			lastErr = t;
			if (errCount > 0) {
				Lib.LOG.error(NETWORK, "suppressed {} additional packet processing errors", errCount);
				errCount = 0;
			}
			StringBuilder sb = new StringBuilder("failed processing packet from ").append(source).append(" @").append(channel).append(": \n");
			printPacketData(sb, buf);
			Lib.LOG.error(NETWORK, sb, e);
		}
	}

	public static void printPacketData(StringBuilder sb, PacketBuffer p) {
		int r = p.readerIndex(), l = p.writerIndex();
		sb.append("read ").append(r).append(" of ").append(l).append(" bytes [");
		for (int i = 0; i < l && i < 512; i++)
			sb.append(String.format("%02X ", p.getUnsignedByte(i)));
		sb.setCharAt(sb.length() - 1, ']');
	}

	private FMLProxyPacket proxy(PacketBuffer data) {
		return new FMLProxyPacket(new PacketBuffer(data.copy()), channel);
	}

	@SideOnly(Side.CLIENT)
	public void sendToServer(PacketBuffer pkt) {
		eventChannel.sendToServer(proxy(pkt));
	}

	public void sendToPlayer(PacketBuffer pkt, EntityPlayerMP player) {
		eventChannel.sendTo(proxy(pkt), player);
	}

	public void sendToPlayers(PacketBuffer pkt, Collection<EntityPlayerMP> players) {
		for (EntityPlayerMP player : players)
			eventChannel.sendTo(proxy(pkt), player);
	}

	public static boolean isServerThread() {
		return FMLCommonHandler.instance().getEffectiveSide().isServer();
	}

}
