package cd4017be.rs_ctr2.part;


import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.math.Vec3d;
import static cd4017be.rs_ctr2.lib.network.Sync.ALL;
import static cd4017be.rs_ctr2.math.Linalg.dadd;
import static cd4017be.rs_ctr2.math.MCConv.blockRelVecF;
import static cd4017be.rs_ctr2.math.Orient.orient;
import static cd4017be.rs_ctr2.Content.SWITCH_FLIp;
import static cd4017be.rs_ctr2.Content.switch_array;
import static cd4017be.rs_ctr2.part.Switch.OFF;
import static cd4017be.rs_ctr2.part.Switch.ON;

import cd4017be.rs_ctr2.lib.compat.MatrixStack;
import cd4017be.rs_ctr2.lib.compat.IVertexBuilder;

import cd4017be.rs_ctr2.api.grid.IDynamicPart;
import cd4017be.rs_ctr2.api.grid.port.ISignalReceiver;
import cd4017be.rs_ctr2.lib.network.Sync;
import cd4017be.rs_ctr2.lib.render.GridModels;
import cd4017be.rs_ctr2.lib.util.Orientation;
import cd4017be.rs_ctr2.lib.compat.IRenderTypeBuffer;
import cd4017be.rs_ctr2.lib.compat.RenderType;
import net.minecraft.item.Item;
import net.minecraft.network.PacketBuffer;
import net.minecraft.util.*;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;


/**
 * @author CD4017BE */
public class SwitchArray extends ExtendablePart implements IDynamicPart {

	ISignalReceiver out = ISignalReceiver.NOP;
	@Sync(to = ALL) public byte state;

	public SwitchArray() {
		super(1);
	}

	@Override
	public void set(int pos, Orientation orient) {
		super.set(pos, orient);
		setPort(0, pos + (pos >> 6 & 3), EnumFacing.NORTH, ISignalReceiver.TYPE_ID);
	}

	@Override
	public Item item() {
		return switch_array;
	}

	@Override
	public EnumActionResult
	onInteract(EntityPlayer player, EnumHand hand, RayTraceResult hit, int pos) {
		EnumActionResult ret = super.onInteract(player, hand, hit, pos);
		if (ret != EnumActionResult.PASS || player.isSneaking()) return ret;
		if (player.world.isRemote) return EnumActionResult.SUCCESS;
		Vec3d vec = hit.hitVec;
		float[] v = dadd(3, blockRelVecF(vec, hit.getBlockPos()), -0.5F);
		orient(orient.inv().o, v);
		pos = ((this.pos << 1) + (this.pos >> 5) & 6) + 1 - (int)(v[0] * 8F + 4F);
		state ^= 1 << pos;
		out.updateInput(state & 0xff);
		host.updateDisplay();
		player.world.playSound(null, vec.x, vec.y, vec.z, SWITCH_FLIp, SoundCategory.BLOCKS, 1F, 0.5F);
		return EnumActionResult.SUCCESS;
	}

	@Override
	public Object getHandler(int port) {
		return null;
	}

	@Override
	public void setHandler(int port, Object handler) {
		(out = ISignalReceiver.of(handler)).updateInput(state & 0xff);
	}

	@Override
	public boolean isMaster(int port) {
		return true;
	}

	@Override
	public byte getLayer() {
		return L_INNER;
	}

	@Override
	@SideOnly(Side.CLIENT)
	public void render(MatrixStack ms, IRenderTypeBuffer rtb, int light, int overlay, float t, long opaque) {
		if ((bounds & ~opaque) == 0) return;
		ms.pushPose();
		transform(ms);
		ms.translate(-0.0625, 0, 0);
		IVertexBuilder vb = rtb.getBuffer(RenderType.solid());
		for (int i = pos >> 5 & 6 | 1; i >= 0; i--) {
			GridModels.draw(
				(state >> i & 1) != 0 ? ON : OFF, ms.last(),
				vb, -1, light, overlay
			);
			ms.translate(0.125, 0, 0);
		}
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
