package cd4017be.rs_ctr2.part;


import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.item.EnumDyeColor;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.RayTraceResult;
import static cd4017be.rs_ctr2.lib.network.Sync.ALL;
import static cd4017be.rs_ctr2.lib.network.Sync.GUI;
import static cd4017be.rs_ctr2.lib.network.Sync.Type.Enum;
import static cd4017be.rs_ctr2.math.Linalg.*;
import static cd4017be.rs_ctr2.math.MCConv.blockRelVecF;
import static cd4017be.rs_ctr2.math.Orient.orient;
import static cd4017be.rs_ctr2.Content.label;
import static cd4017be.rs_ctr2.util.Utils.*;

import java.util.ArrayList;

import cd4017be.rs_ctr2.lib.compat.MatrixStack;

import cd4017be.rs_ctr2.api.grid.IDynamicPart;
import cd4017be.rs_ctr2.lib.container.IUnnamedContainerProvider;
import cd4017be.rs_ctr2.lib.network.IPlayerPacketReceiver;
import cd4017be.rs_ctr2.lib.network.Sync;
import cd4017be.rs_ctr2.lib.render.MicroBlockFace;
import cd4017be.rs_ctr2.lib.render.model.JitBakedModel;
import cd4017be.rs_ctr2.Main;
import cd4017be.rs_ctr2.container.ContainerLabel;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;
import cd4017be.rs_ctr2.lib.compat.IRenderTypeBuffer;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.item.Item;
import net.minecraft.network.PacketBuffer;
import net.minecraft.util.ResourceLocation;
import cd4017be.rs_ctr2.lib.compat.Matrix4f;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;


/**
 * @author CD4017BE */
public class Label extends ExtendablePart
implements IDynamicPart, IPlayerPacketReceiver, IUnnamedContainerProvider {

	@Sync(to=ALL|GUI)
	public String text = "Label text";
	@Sync(to = ALL, type = Enum)
	public EnumDyeColor lc = EnumDyeColor.WHITE, tc = EnumDyeColor.BLACK;

	public Label() {
		super(0);
	}

	@Override
	public Item item() {
		return label;
	}

	@Override
	public byte getLayer() {
		return L_INNER;
	}

	@Override
	public EnumActionResult
	onInteract(EntityPlayer player, EnumHand hand, RayTraceResult hit, int pos) {
		EnumActionResult ret = super.onInteract(player, hand, hit, pos);
		if (ret != EnumActionResult.PASS) return ret;
		EnumDyeColor color = heldColor(player, hand);
		return color != null ?
			serverAction(player, ()-> {
				float[] vec = blockRelVecF(hit.hitVec, hit.getBlockPos());
				vec = orient(orient.inv().o, dadd(3, subsca(3, vec, vec(pos), .25F), -.125F));
				if (Math.abs(vec[1]) < 0.0625F)
					tc = color;
				else lc = color;
				host.onPartChange();
			})
		: player.getHeldItem(hand).isEmpty() ?
			serverAction(player, ()-> cd4017be.rs_ctr2.lib.network.GuiNetworkHandler.openGui((net.minecraft.entity.player.EntityPlayerMP)player, this, (java.util.function.Consumer<net.minecraft.network.PacketBuffer>)null))
		: EnumActionResult.PASS;
	}

	@Override
	public Object getHandler(int port) {
		return null;
	}

	@Override
	public void setHandler(int port, Object handler) {}

	@Override
	public boolean isMaster(int port) {
		return false;
	}

	@Override
	public void readSync(PacketBuffer pkt) {}

	@Override
	public void writeSync(PacketBuffer pkt, boolean init) {}

	@SideOnly(Side.CLIENT)
	private int w, h;

	@SideOnly(Side.CLIENT)
	private void updateSize() {
		@SuppressWarnings("resource")
		FontRenderer fr = Minecraft.getMinecraft().fontRenderer;
		int w = 0, h = 1;
		for(String line : text.split("\n", 4)) {
			h += fr.FONT_HEIGHT;
			w = Math.max(fr.getStringWidth(line), w);
		}
		this.w = w + 1;
		this.h = h;
	}

	public static final ResourceLocation MODEL = Main.rl("part/label");

	@Override
	@SideOnly(Side.CLIENT)
	public void fillModel(JitBakedModel model, long opaque) {
		if ((bounds & ~opaque) == 0) return;
		updateSize();
		float[] size = {((pos >> 6 & 3) + 1) * 0.25F, 0.25F, 0.005F};
		float scale = Math.min((size[0] - 0.03125F) / w, (size[1] - 0.03125F) / h);
		float[] p = sca(3, vec(pos), 0.25F), q = {w * scale, h * scale, size[2]};
		int o = orient.o;
		if ((o<<31 ^ o<<27 ^ o<<23) < 0) q[0] = -q[0];
		add(3, p, sca(3, sub(3, size, q), .5F));
		p = dadd(3, orient(o, dadd(3, p, -0.5F)), 0.5F);
		q = orient(o, q);
		ArrayList<BakedQuad> quads = model.inner();
		MicroBlockFace[] faces = MicroBlockFace.facesOf(MODEL);
		int f = orient.b.ordinal();
		int c = RGBtoBGR(lc.getColorValue());
		quads.add(colorQuad(faces[f].makeRect(p, q), c));
		quads.add(colorQuad(faces[f^1].makeRect(p, q), c));
	}

	@Override
	@SideOnly(Side.CLIENT)
	public void render(
		MatrixStack ms, IRenderTypeBuffer rtb, int light, int overlay, float t, long opaque
	) {
		ms.pushPose();
		transform(ms);
		float scale = ((pos >> 6 & 3) + 1) * 0.25F;
		ms.translate(scale * 0.5F, 0.125, 0.01F);
		scale = Math.min((scale - 0.03125F) / w, 0.21875F / h);
		ms.scale(scale, -scale, 1F);
		Matrix4f mat = ms.last().pose();
		@SuppressWarnings("resource")
		FontRenderer fr = Minecraft.getMinecraft().fontRenderer;
		int c = tc.getColorValue();
		float y = h * -.5F + 1;
		for (String line : text.split("\n", 4)) {
			float x = (1 - fr.getStringWidth(line)) * .5F;
			MatrixStack.glPush(mat);
			net.minecraft.client.renderer.OpenGlHelper.setLightmapTextureCoords(net.minecraft.client.renderer.OpenGlHelper.lightmapTexUnit, light & 0xffff, light >>> 16);
			fr.drawString(line, x, y, c, false);
			MatrixStack.glPop();
			y += fr.FONT_HEIGHT;
		}
		ms.popPose();
	}

	@Override
	public void handlePlayerPacket(PacketBuffer pkt, EntityPlayerMP sender)
	throws Exception {
		text = pkt.readString(256);
		host.onPartChange();
	}

	@Override
	public ContainerLabel createMenu(int id, InventoryPlayer inv, EntityPlayer player) {
		return new ContainerLabel(id, inv, this);
	}

}
