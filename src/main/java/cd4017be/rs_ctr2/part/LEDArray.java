package cd4017be.rs_ctr2.part;


import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.EnumDyeColor;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.RayTraceResult;
import static cd4017be.rs_ctr2.lib.network.Sync.ALL;
import static cd4017be.rs_ctr2.lib.network.Sync.Type.Enum;
import static cd4017be.rs_ctr2.Content.led_array;
import static cd4017be.rs_ctr2.util.Utils.heldColor;
import static cd4017be.rs_ctr2.util.Utils.serverAction;

import cd4017be.rs_ctr2.lib.compat.MatrixStack;
import cd4017be.rs_ctr2.lib.compat.IVertexBuilder;

import cd4017be.rs_ctr2.api.grid.IDynamicPart;
import cd4017be.rs_ctr2.api.grid.port.ISignalReceiver;
import cd4017be.rs_ctr2.lib.network.Sync;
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
public class LEDArray extends ExtendablePart implements IDynamicPart, ISignalReceiver {

	@Sync(to = ALL)
	public byte state;
	@Sync(to = ALL, type = Enum)
	public EnumDyeColor color = EnumDyeColor.RED;

	public LEDArray() {
		super(1);
	}

	@Override
	public void set(int pos, Orientation orient) {
		super.set(pos, orient);
		setPort(0, pos + (pos >> 6 & 3), EnumFacing.NORTH, ISignalReceiver.TYPE_ID);
	}

	@Override
	public Item item() {
		return led_array;
	}

	@Override
	public byte getLayer() {
		return L_INNER;
	}

	@Override
	public EnumActionResult
	onInteract(EntityPlayer player, EnumHand hand, RayTraceResult hit, int pos) {
		EnumDyeColor color = heldColor(player, hand);
		return color != null ? serverAction(player, ()-> {
			this.color = color;
			host.onPartChange();
		}) : super.onInteract(player, hand, hit, pos);
	}

	@Override
	public Object getHandler(int port) {
		return this;
	}

	@Override
	public void setHandler(int port, Object handler) {}

	@Override
	public boolean isMaster(int port) {
		return false;
	}

	@Override
	public void updateInput(int value, int rec) {
		if (state != (state = (byte)value) && host != null)
			host.updateDisplay();
	}

	@Override
	@SideOnly(Side.CLIENT)
	protected ResourceLocation model() {
		return Main.rl("part/switch_array" + (pos >> 6 & 3));
	}

	@Override
	@SideOnly(Side.CLIENT)
	public void render(
		MatrixStack ms, IRenderTypeBuffer rtb, int light, int overlay, float t, long opaque
	) {
		if ((bounds & ~opaque) == 0) return;
		ms.pushPose();
		transform(ms);
		int color = this.color.getColorValue() | 0xff000000;
		ms.translate(-0.0625, 0, 0);
		IVertexBuilder vb = rtb.getBuffer(RenderType.solid());
		for (int i = pos >> 5 & 6 | 1; i >= 0; i--) {
			boolean active = (state >> i & 1) != 0;
			GridModels.draw(
				LED.LED, ms.last(), vb,
				active ? color : color >> 2 & 0xff3f3f3f,
				active ? 0xf0 : light, overlay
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
