package cd4017be.rs_ctr2.part;


import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.item.EnumDyeColor;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.RayTraceResult;
import static cd4017be.rs_ctr2.lib.network.Sync.ALL;
import static cd4017be.rs_ctr2.lib.network.Sync.GUI;
import static cd4017be.rs_ctr2.lib.network.Sync.Type.Enum;
import static cd4017be.rs_ctr2.lib.tick.GateUpdater.GATE_UPDATER;
import static cd4017be.rs_ctr2.math.Linalg.dadd;
import static cd4017be.rs_ctr2.math.Linalg.sca;
import static cd4017be.rs_ctr2.Content.*;
import static cd4017be.rs_ctr2.util.Utils.heldColor;
import static cd4017be.rs_ctr2.util.Utils.serverAction;
import static java.lang.Math.max;
import static java.lang.Math.min;

import cd4017be.rs_ctr2.lib.compat.MatrixStack;

import cd4017be.rs_ctr2.api.grid.IDynamicPart;
import cd4017be.rs_ctr2.api.grid.port.ISignalReceiver;
import cd4017be.rs_ctr2.lib.container.IUnnamedContainerProvider;
import cd4017be.rs_ctr2.lib.network.IPlayerPacketReceiver;
import cd4017be.rs_ctr2.lib.network.Sync;
import cd4017be.rs_ctr2.lib.part.OrientedPart;
import cd4017be.rs_ctr2.lib.render.GridModels;
import cd4017be.rs_ctr2.lib.tick.IGate;
import cd4017be.rs_ctr2.lib.util.Orientation;
import cd4017be.rs_ctr2.Main;
import cd4017be.rs_ctr2.container.ContainerButton;
import cd4017be.rs_ctr2.lib.compat.IRenderTypeBuffer;
import cd4017be.rs_ctr2.lib.compat.RenderType;
import net.minecraft.item.Item;
import net.minecraft.network.PacketBuffer;
import net.minecraft.util.*;
import net.minecraft.util.math.BlockPos;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;


/**
 * @author CD4017BE */
public class Button extends OrientedPart
implements IDynamicPart, IGate, IUnnamedContainerProvider, IPlayerPacketReceiver {

	ISignalReceiver out = ISignalReceiver.NOP;
	@Sync(to = ALL|GUI) public byte delay = 5;
	@Sync(to = ALL) public byte state;
	@Sync(to = ALL, type = Enum)
	public EnumDyeColor color = EnumDyeColor.RED;

	public Button() {
		super(1);
	}

	@Override
	public void set(int pos, Orientation orient) {
		super.set(pos, orient);
		setBounds(pos, pos);
		setPort(0, pos, EnumFacing.NORTH, ISignalReceiver.TYPE_ID);
	}

	@Override
	public Item item() {
		return button;
	}

	@Override
	public byte getLayer() {
		return L_INNER;
	}

	@Override
	public Object getHandler(int port) {
		return null;
	}

	@Override
	public void setHandler(int port, Object handler) {
		(out = ISignalReceiver.of(handler)).updateInput(state != 0 ? -1 : 0);
	}

	@Override
	public boolean isMaster(int port) {
		return true;
	}

	@Override
	public EnumActionResult
	onInteract(EntityPlayer player, EnumHand hand, RayTraceResult hit, int pos) {
		boolean crouch = player.isSneaking();
		if (hand == null || crouch && !player.getHeldItem(hand).isEmpty())
			return super.onInteract(player, hand, hit, pos);
		EnumDyeColor color = heldColor(player, hand);
		return serverAction(player,
			color != null ? ()-> {
				this.color = color;
				host.onPartChange();
			} :
			crouch ? ()-> cd4017be.rs_ctr2.lib.network.GuiNetworkHandler.openGui((net.minecraft.entity.player.EntityPlayerMP)player, this, (java.util.function.Consumer<net.minecraft.network.PacketBuffer>)null) :
			()-> {
				if (state == 0) {
					GATE_UPDATER.add(this);
					state = -1;
				} else state = delay;
			}
		);
	}

	@Override
	public boolean evaluate() {
		if (host == null) return false;
		return true;
	}

	@Override
	public void latchOut() {
		if (state == -1) {
			state = delay;
			changeState(-1);
		} else if (--state == 0) {
			changeState(0);
			return;
		}
		GATE_UPDATER.add(this);
	}

	private void changeState(int state) {
		float[] vec = sca(3, dadd(3, vec(pos(pos, orient)), .5F), .25F);
		BlockPos bp = host.pos();
		host.world().playSound(null,
			(double)bp.getX() + vec[0],
			(double)bp.getY() + vec[1],
			(double)bp.getZ() + vec[2],
			state < 0 ? BUTTON_PRESs : BUTTON_RELEASe,
			SoundCategory.BLOCKS, 3F, 2F
		);
		host.updateDisplay();
		out.updateInput(state);
	}

	public static final ResourceLocation
	ON = Main.rl("part/button_on"), OFF = Main.rl("part/button_off");

	@Override
	@SideOnly(Side.CLIENT)
	protected ResourceLocation model() {
		return Switch.BASE;
	}

	@Override
	@SideOnly(Side.CLIENT)
	public void render(MatrixStack ms, IRenderTypeBuffer rtb, int light, int overlay, float t, long opaque) {
		if ((bounds & ~opaque) == 0) return;
		ms.pushPose();
		transform(ms);
		GridModels.draw(
			state != 0 ? ON : OFF, ms.last(),
			rtb.getBuffer(RenderType.solid()),
			color.getColorValue(),
			state != 0 ? 0xf0 : light, overlay
		);
		ms.popPose();
	}

	@Override
	public void readSync(PacketBuffer pkt) {
		state = pkt.readByte();
	}

	@Override
	public void writeSync(PacketBuffer pkt, boolean init) {
		pkt.writeByte(state);
	}

	@Override
	public ContainerButton createMenu(int id, InventoryPlayer inv, EntityPlayer player) {
		return new ContainerButton(id, inv, this);
	}

	@Override
	public void handlePlayerPacket(PacketBuffer pkt, EntityPlayerMP sender)
	throws Exception {
		int d = min(max(pkt.readByte() & 0xff, 1), 250);
		delay = (byte)d;
		if ((state + 1 & 0xff) - 1 > d) state = delay;
	}

}
