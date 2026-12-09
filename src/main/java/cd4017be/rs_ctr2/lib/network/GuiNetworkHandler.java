package cd4017be.rs_ctr2.lib.network;

import java.util.ArrayDeque;
import java.util.function.Consumer;

import cd4017be.rs_ctr2.lib.Lib;
import cd4017be.rs_ctr2.lib.block.BlockTE.ISpecialContainerProvider;
import cd4017be.rs_ctr2.lib.container.ContainerType;
import cd4017be.rs_ctr2.lib.container.INamedContainerProvider;
import io.netty.buffer.Unpooled;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.inventory.Container;
import net.minecraft.network.PacketBuffer;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.ITextComponent;
import net.minecraftforge.client.event.GuiScreenEvent.InitGuiEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/**GUI communication + GUI opening (1.12 replacement for NetworkHooks.openGui).
 * Packet header: int windowId; windowId == -1 means "open container" packet.
 * @author CD4017BE */
public class GuiNetworkHandler extends NetworkHandler {

	public static GuiNetworkHandler GNH_INSTANCE;
	private static final int MAX_QUEUED = 16;
	private ArrayDeque<PacketBuffer> packetQueue = new ArrayDeque<PacketBuffer>(MAX_QUEUED);

	public static void register() {
		if (GNH_INSTANCE == null) GNH_INSTANCE = new GuiNetworkHandler("rs_ctr2_ui");
	}

	private GuiNetworkHandler(String channel) {
		super(channel);
		MinecraftForge.EVENT_BUS.register(this);
	}

	/**Open a container GUI for the given player (server side).
	 * @param extra writes extra data for the client side container factory */
	public static void openGui(EntityPlayerMP player, INamedContainerProvider ncp, Consumer<PacketBuffer> extra) {
		player.getNextWindowId();
		int id = player.currentWindowId;
		Container c = ncp.createMenu(id, player.inventory, player);
		if (c == null) return;
		if (!(c instanceof ContainerType.IHasType))
			throw new IllegalStateException("container without type " + c.getClass());
		player.closeContainer();
		PacketBuffer pkt = new PacketBuffer(Unpooled.buffer());
		pkt.writeInt(-1);
		pkt.writeVarInt(((ContainerType.IHasType)c).getType().id);
		pkt.writeVarInt(id);
		pkt.writeString(ITextComponent.Serializer.componentToJson(ncp.getDisplayName()));
		if (extra != null) extra.accept(pkt);
		GNH_INSTANCE.sendToPlayer(pkt, player);
		player.openContainer = c;
		c.windowId = id;
		c.addListener(player);
	}

	public static void openGui(EntityPlayerMP player, INamedContainerProvider ncp, BlockPos pos) {
		if (ncp instanceof ISpecialContainerProvider)
			openGui(player, ncp, pkt -> ((ISpecialContainerProvider)ncp).accept(pkt));
		else openGui(player, ncp, pkt -> pkt.writeBlockPos(pos));
	}

	@Override
	@SideOnly(Side.CLIENT)
	public void handleServerPacket(PacketBuffer pkt) throws Exception {
		Minecraft mc = Minecraft.getMinecraft();
		EntityPlayerSP player = mc.player;
		int id = pkt.markReaderIndex().readInt();
		if (id == -1) {
			ContainerType<?> type = ContainerType.TYPES.get(pkt.readVarInt());
			int wid = pkt.readVarInt();
			ITextComponent title = ITextComponent.Serializer.jsonToComponent(pkt.readString(32767));
			Container c = type.factory.create(wid, player.inventory, pkt);
			GuiScreen screen = type.makeScreen(c, player.inventory, title);
			mc.displayGuiScreen(screen);
			player.openContainer = c;
			c.windowId = wid;
			return;
		}
		Container container = player.openContainer;
		int curId = container.windowId;
		if ((curId == id || curId == 0) && container instanceof IServerPacketReceiver) {
			((IServerPacketReceiver)container).handleServerPacket(pkt);
		} else if (id > curId) {//packet received too early
			if (packetQueue.size() >= MAX_QUEUED) {
				packetQueue.remove();
				Lib.LOG.warn(NETWORK, "GUI packet queue overflow!");
			}
			pkt.resetReaderIndex();
			packetQueue.add(pkt);
		} else Lib.LOG.debug(NETWORK, "received packet for invalid GUI {} @CLIENT, expected id {} ({})", id, container.windowId, container.getClass());
	}

	@Override
	public void handlePlayerPacket(PacketBuffer pkt, EntityPlayerMP sender) throws Exception {
		int id = pkt.readInt();
		Container container = sender.openContainer;
		if (container.windowId == id && container instanceof IPlayerPacketReceiver)
			((IPlayerPacketReceiver)container).handlePlayerPacket(pkt, sender);
		else Lib.LOG.debug(NETWORK, "received packet for invalid GUI {} @SERVER, expected id {} ({})", id, container.windowId, container.getClass());
	}

	@SubscribeEvent
	@SideOnly(Side.CLIENT)
	public void onGuiOpened(InitGuiEvent.Post event) {
		if (event.getGui() instanceof net.minecraft.client.gui.inventory.GuiContainer)
			for (int i = packetQueue.size(); i > 0; i--) {
				PacketBuffer buf = packetQueue.remove();
				try {handleServerPacket(buf);}
				catch (Exception e) {logError(buf, "QUEUED", e);}
			}
	}

	public static PacketBuffer preparePacket(Container container) {
		PacketBuffer pkt = new PacketBuffer(Unpooled.buffer());
		pkt.writeInt(container.windowId);
		return pkt;
	}

	@Override
	protected String version() {
		return "0";
	}

}
