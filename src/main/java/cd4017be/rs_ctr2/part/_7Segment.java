package cd4017be.rs_ctr2.part;


import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.EnumDyeColor;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.RayTraceResult;
import static cd4017be.rs_ctr2.lib.network.Sync.ALL;
import static cd4017be.rs_ctr2.lib.network.Sync.Type.Enum;
import static cd4017be.rs_ctr2.Content._7segment;
import static cd4017be.rs_ctr2.util.Utils.heldColor;
import static cd4017be.rs_ctr2.util.Utils.serverAction;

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
public class _7Segment extends ExtendablePart implements IDynamicPart, ISignalReceiver {

	@Sync(to = ALL)
	public int state;
	@Sync(to = ALL, type = Enum)
	public EnumDyeColor color = EnumDyeColor.RED;

	public _7Segment() {
		super(1);
	}

	@Override
	public void set(int pos, Orientation orient) {
		super.set(pos, orient);
		setPort(0, pos + (pos >> 6 & 3), EnumFacing.NORTH, ISignalReceiver.TYPE_ID);
	}

	@Override
	public Item item() {
		return _7segment;
	}

	@Override
	public EnumActionResult
	onInteract(EntityPlayer player, EnumHand hand, RayTraceResult hit, int pos) {
		EnumDyeColor color = heldColor(player, hand);
		return color != null ?
			serverAction(player, ()-> {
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
		if (state != (state = value) && host != null)
			host.updateDisplay();
	}

	public static final ResourceLocation[] MODELS = new ResourceLocation[16];

	@Override
	@SideOnly(Side.CLIENT)
	public void render(
		MatrixStack ms, IRenderTypeBuffer rtb, int light, int overlay, float t, long opaque
	) {
		ms.pushPose();
		transform(ms);
		int color = this.color.getColorValue() | 0xff000000;
		IVertexBuilder vb = rtb.getBuffer(RenderType.cutout());
		for (int i = pos >> 5 & 6 | 1; i >= 0; i--) {
			int seg = state >> (i << 2) & 15;
			GridModels.draw(MODELS[seg], ms.last(), vb, color, 0xf0, overlay);
			ms.translate(0.125, 0, 0);
		}
		ms.popPose();
	}

	@Override
	public void readSync(PacketBuffer pkt) {
		state = pkt.readInt();
	}

	@Override
	public void writeSync(PacketBuffer pkt, boolean init) {
		pkt.writeInt(state);
	}

}
