package cd4017be.rs_ctr2.part;


import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.math.Vec3d;
import static cd4017be.rs_ctr2.lib.network.Sync.ALL;
import static cd4017be.rs_ctr2.Content.SWITCH_FLIp;
import static cd4017be.rs_ctr2.Content.switcH;

import cd4017be.rs_ctr2.lib.compat.MatrixStack;

import cd4017be.rs_ctr2.api.grid.IDynamicPart;
import cd4017be.rs_ctr2.api.grid.port.ISignalReceiver;
import cd4017be.rs_ctr2.lib.network.Sync;
import cd4017be.rs_ctr2.lib.part.OrientedPart;
import cd4017be.rs_ctr2.lib.render.GridModels;
import cd4017be.rs_ctr2.lib.util.Orientation;
import cd4017be.rs_ctr2.Main;
import cd4017be.rs_ctr2.lib.compat.IRenderTypeBuffer;
import cd4017be.rs_ctr2.lib.compat.RenderType;
import net.minecraft.item.Item;
import net.minecraft.network.PacketBuffer;
import net.minecraft.util.*;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;


/**
 * @author CD4017BE */
public class Switch extends OrientedPart implements IDynamicPart {

	ISignalReceiver out = ISignalReceiver.NOP;
	@Sync(to = ALL) public byte state;

	public Switch() {
		super(1);
	}

	@Override
	public void set(int pos, Orientation orient) {
		super.set(pos, orient);
		setBounds(pos, pos);
		setPort(0, pos, EnumFacing.NORTH, ISignalReceiver.TYPE_ID);
	}

	@Override
	public EnumActionResult
	onInteract(EntityPlayer player, EnumHand hand, RayTraceResult hit, int pos) {
		if (hand == null || player.isSneaking())
			return super.onInteract(player, hand, hit, pos);
		if (player.world.isRemote) return EnumActionResult.SUCCESS;
		out.updateInput(state = (byte)~state);
		host.updateDisplay();
		Vec3d vec = hit.hitVec;
		player.world.playSound(null, vec.x, vec.y, vec.z, SWITCH_FLIp, SoundCategory.BLOCKS, 1F, 0.5F);
		return EnumActionResult.SUCCESS;
	}

	@Override
	public Item item() {
		return switcH;
	}

	@Override
	public Object getHandler(int port) {
		return null;
	}

	@Override
	public void setHandler(int port, Object handler) {
		(out = ISignalReceiver.of(handler)).updateInput(state);
	}

	@Override
	public boolean isMaster(int port) {
		return true;
	}

	@Override
	public byte getLayer() {
		return L_INNER;
	}

	public static final ResourceLocation BASE = Main.rl("part/switch"),
	ON = Main.rl("part/switch_on"), OFF = Main.rl("part/switch_off");

	@Override
	@SideOnly(Side.CLIENT)
	protected ResourceLocation model() {
		return BASE;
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
			-1, light, overlay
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

}
