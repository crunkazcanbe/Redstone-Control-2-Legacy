package cd4017be.rs_ctr2.lib.util;


import net.minecraft.util.EnumHand;
import net.minecraft.world.WorldServer;
import static cd4017be.rs_ctr2.lib.Lib.CFG_SERVER;

import java.util.UUID;

import com.mojang.authlib.GameProfile;

import net.minecraft.advancements.PlayerAdvancements;
import net.minecraftforge.common.util.FakePlayer;


/**
 * This should fix problems with unsupported methods (involving network communication attempts) that were overseen by Forge's FakePlayer implementation.
 * @author CD4017BE
 */
public class SaferFakePlayer extends FakePlayer {

	public static final GameProfile DEFAULT_PROFILE
	= new GameProfile(new UUID(0, 0), "FakePlayer");

	public final boolean hasAdvancements;

	public SaferFakePlayer(WorldServer world, GameProfile name) {
		super(world, name);
		this.inventory = new FullHotbarInventory(this);
		this.hasAdvancements = CFG_SERVER.fakePlayerAdvancements;
		setNetHandler(this);
	}

	@Override
	public PlayerAdvancements getAdvancements() {
		return hasAdvancements ? super.getAdvancements() : null;
	}

	@Override public void sendAllContents(net.minecraft.inventory.Container c, net.minecraft.util.NonNullList<net.minecraft.item.ItemStack> list) {}
	@Override public void sendSlotContents(net.minecraft.inventory.Container c, int slot, net.minecraft.item.ItemStack stack) {}

	private static void setNetHandler(SaferFakePlayer player) {
		if (FAKE_NET_HANDLER == null) {
			FAKE_NET_HANDLER = new net.minecraft.network.NetHandlerPlayServer(
				player.mcServer, new net.minecraft.network.NetworkManager(net.minecraft.network.EnumPacketDirection.SERVERBOUND), player
			) {
				@Override public void sendPacket(net.minecraft.network.Packet<?> packetIn) {}
				@Override public void update() {}
				@Override public void disconnect(net.minecraft.util.text.ITextComponent textComponent) {}
				@Override public void setPlayerLocation(double x, double y, double z, float yaw, float pitch, java.util.Set<net.minecraft.network.play.server.SPacketPlayerPosLook.EnumFlags> relativeSet) {}
				@Override public void onDisconnect(net.minecraft.util.text.ITextComponent reason) {}
			};
		}
		player.connection = FAKE_NET_HANDLER;
	}

	/**dummy net handler shared across all FakePlayer instances (avoids NPEs when items try to send packets) */
	private static net.minecraft.network.NetHandlerPlayServer FAKE_NET_HANDLER;

}
