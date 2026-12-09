package cd4017be.rs_ctr2.render;

import static cd4017be.rs_ctr2.api.grid.IGridHost.posOfport;
import static cd4017be.rs_ctr2.lib.text.TooltipUtil.format;
import static cd4017be.rs_ctr2.lib.text.TooltipUtil.translate;
import static java.lang.Math.max;

import cd4017be.rs_ctr2.api.grid.GridPart;
import cd4017be.rs_ctr2.api.grid.IGridHost;
import cd4017be.rs_ctr2.item.SignalProbeItem;
import cd4017be.rs_ctr2.lib.compat.IRenderTypeBuffer;
import cd4017be.rs_ctr2.lib.compat.MatrixStack;
import cd4017be.rs_ctr2.lib.compat.Quaternion;
import cd4017be.rs_ctr2.lib.compat.Vector3f;
import cd4017be.rs_ctr2.lib.render.GridModels;
import cd4017be.rs_ctr2.lib.render.model.JitBakedModel;
import cd4017be.rs_ctr2.lib.util.NBTCompat;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.block.model.IBakedModel;
import net.minecraft.client.renderer.block.model.ItemCameraTransforms.TransformType;
import net.minecraft.client.renderer.tileentity.TileEntityItemStackRenderer;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.BlockPos;
import net.minecraftforge.common.util.Constants.NBT;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/**Signal probe in-hand display: shows the probed block/part with its port numbers and state info.
 * @author CD4017BE (1.12 port: TEISR, the transform type is captured by {@link ProbeModel}) */
@SideOnly(Side.CLIENT)
public class SignalProbeRenderer extends TileEntityItemStackRenderer {

	/** set by the item model's handlePerspective right before rendering */
	public static TransformType TRANSFORM = TransformType.NONE;
	private static final Quaternion[] ROTATIONS = new Quaternion[6];
	static {
		Quaternion q = new Quaternion(90, 0, 0, true);
		for (EnumFacing d : EnumFacing.values()) {
			Quaternion r = rotation(d);
			r.mul(q);
			ROTATIONS[d.ordinal() & 1 | d.getAxis().ordinal() << 1] = r;
		}
	}
	private long grid;
	private final JitBakedModel model;

	public SignalProbeRenderer() {
		this.model = new JitBakedModel(0);
	}

	/** 1.16 Direction.getRotation() */
	private static Quaternion rotation(EnumFacing d) {
		switch(d) {
		case DOWN: return new Quaternion(Vector3f.XP, 180F, true);
		case UP: return new Quaternion(0, 0, 0, 1);
		case NORTH: return new Quaternion(Vector3f.XP, 90F, true);
		case SOUTH: { Quaternion q = new Quaternion(Vector3f.XP, 90F, true); q.mul(new Quaternion(Vector3f.YP, 180F, true)); return q; }
		case WEST: { Quaternion q = new Quaternion(Vector3f.XP, 90F, true); q.mul(new Quaternion(Vector3f.YP, 90F, true)); return q; }
		default: { Quaternion q = new Quaternion(Vector3f.XP, 90F, true); q.mul(new Quaternion(Vector3f.YP, -90F, true)); return q; }
		}
	}

	public static ResourceLocation baseModel(Item item) {
		ResourceLocation model = item.getRegistryName();
		return new ResourceLocation(model.getResourceDomain(), "item/" + model.getResourcePath() + "_base");
	}

	@Override
	public void renderByItem(ItemStack stack, float partialTicks) {
		Minecraft mc = Minecraft.getMinecraft();
		TransformType transform = TRANSFORM;
		IBakedModel model = GridModels.MODELS.getModel(baseModel(stack.getItem()));
		GlStateManager.pushMatrix();
		GlStateManager.translate(0.5F, 0.5F, 0.5F); // RenderItem.renderItem translates back by -0.5
		mc.getRenderItem().renderItem(stack, model);
		GlStateManager.popMatrix();
		if (transform != TransformType.FIRST_PERSON_LEFT_HAND
			&& transform != TransformType.FIRST_PERSON_RIGHT_HAND
			&& transform != TransformType.THIRD_PERSON_LEFT_HAND
			&& transform != TransformType.THIRD_PERSON_RIGHT_HAND
		) return;
		IRenderTypeBuffer vb = new IRenderTypeBuffer();
		MatrixStack mat = new MatrixStack();
		mat.translate(0.5, 0.5, 0.5);
		mat.pushPose();
		mat.translate(-0.1875, 0.4375, 0.032);
		mat.scale(1F/256F, -1F/256F, 1F/256F);
		Printer p = new Printer(vb, mat, 0xf000f0).color(0xffffff00);
		mat.popPose();
		mc.getTextureManager().bindTexture(TextureMap.LOCATION_BLOCKS_TEXTURE);
		drawDisplay(NBTCompat.tag(stack), p, mat, vb, 0xf000f0, 0);
		vb.endBatch();
	}

	private void drawDisplay(
		NBTTagCompound nbt, Printer pr, MatrixStack mat,
		IRenderTypeBuffer rtb, int light, int overlay
	) {
		int[] ports = SignalProbeItem.readPorts(nbt);
		if (ports == null) {
			pr.row(5).col(2).print(translate("state.rs_ctr2.no_connection"));
			return;
		}
		mat.pushPose();
		mat.scale(1, 1, 0.5F);
		mat.translate(-0.0625, 0.3125, 0.125);
		Minecraft mc = Minecraft.getMinecraft();
		mat.mulPose(new Quaternion(mc.player.rotationPitch, mc.player.rotationYaw + 180, 0, true));
		pr.row(5).col(64).print(drawBlock(
			mat, mc, BlockPos.fromLong(nbt.getLong("bp")),
			nbt.getByte("gp"), rtb, light, overlay
		).getDisplayName(), 96);
		long b = grid;
		mat.scale(1F/32F, 1F/32F, 1F/32F);
		FontRenderer fr = mc.fontRenderer;
		int n = 0;
		for (int i = 0; i < ports.length; i++) {
			int port = ports[i];
			if (port == 0) continue;
			n++;
			mat.pushPose();
			mat.translate(port << 2 & 60, port >> 2 & 60, port >> 6 & 60);
			int ax = (Integer.numberOfTrailingZeros(~port & 0x111) >> 1);
			int p = posOfport(port - 0x111);
			if (p >= 0 && ((b >> p & 1) != 0 || posOfport(port) < 0)) ax |= 1;
			mat.mulPose(ROTATIONS[ax % 6]);
			mat.translate(0, 0, -.5);
			String s = Integer.toString(i);
			mat.glPush();
			fr.drawString(s, (fr.getStringWidth(s)-1) * -.5F, -3.5F, port << 1 < 0 ? 0xffffff80 : -1, false);
			MatrixStack.glPop();
			mat.popPose();
		}
		mat.popPose();
		pr.row(48).col(64).color(-1).print(format("state.rs_ctr2.ports", n));
		pr.row(64);
		for (String s : SignalProbeItem.readInfo(nbt).split("\n"))
			pr.col(2).print(s).nl();
		if (!mc.gameSettings.showDebugInfo || !nbt.hasKey("ports", NBT.TAG_LONG_ARRAY)) return;
		long[] arr = NBTCompat.getLongArray(nbt, "ports");
		pr.nl().col(2).print(translate("state.rs_ctr2.links"));
		long used = 0;
		for (int i = 0; i < arr.length; i++) {
			long x = arr[i];
			if (x == 0) continue;
			String s;
			boolean nl = true;
			switch((int)(x >> 60) & 3) {
			case 0:
				s = format("state.rs_ctr2.link0", i, x >> 48 & 0xff);
				used |= 1L << i;
				break;
			case 1:
				s = format("state.rs_ctr2.link1", i, (int)x, x >> 48 & 0xff);
				used |= 1L << i;
				break;
			case 2:
				int j = (int)x >> 16 & 0xff;
				if (j > i || (used >> j & 1) != 0) continue;
				s = format("state.rs_ctr2.link2", i, j);
				break;
			default:
				s = format("state.rs_ctr2.link3", i, (int)x);
				if (pr.x < 75) {
					pr.col(80);
					nl = false;
				}
			}
			if (nl) pr.nl().col(2);
			pr.color(x << 1 < 0 ? 0xffffff80 : 0xffc0c0c0).print(s);
		}
	}

	private ItemStack drawBlock(
		MatrixStack mat, Minecraft mc, BlockPos pos, byte gp,
		IRenderTypeBuffer rtb, int light, int overlay
	) {
		if (gp < 0) {
			IBlockState state = mc.world.getBlockState(pos);
			mat.scale(.125F, .125F, .125F);
			mat.translate(-.5, -.5, -.5);
			IBakedModel bm = mc.getBlockRendererDispatcher().getModelForState(state);
			IBlockState ext = state.getBlock().getExtendedState(state.getActualState(mc.world, pos), mc.world, pos);
			cd4017be.rs_ctr2.lib.compat.IVertexBuilder vb = rtb.getBuffer(cd4017be.rs_ctr2.lib.compat.RenderType.cutout());
			for (EnumFacing f : EnumFacing.values())
				for (net.minecraft.client.renderer.block.model.BakedQuad q : bm.getQuads(ext, f, 0L))
					vb.addVertexData(mat.last(), q, 1, 1, 1, 1, light, overlay);
			for (net.minecraft.client.renderer.block.model.BakedQuad q : bm.getQuads(ext, null, 0L))
				vb.addVertexData(mat.last(), q, 1, 1, 1, 1, light, overlay);
			grid = System.currentTimeMillis() << 54 >> 63;
			return state.getBlock().getPickBlock(state, mc.objectMouseOver, mc.world, pos, mc.player);
		}
		TileEntity te = mc.world.getTileEntity(pos);
		if (!(te instanceof IGridHost)) return ItemStack.EMPTY;
		long m = 1L << gp;
		GridPart part = ((IGridHost)te).findPart(p -> (p.bounds & m) != 0 && p.ports.length != 0);
		if (part == null) return ItemStack.EMPTY;
		grid = part.bounds;
		int x0 = 4, y0 = 4, z0 = 4, x1 = 0, y1 = 0, z1 = 0;
		for (long g = grid; g != 0; g &= g - 1) {
			int i = Long.numberOfTrailingZeros(g), x = i & 3, y = i >> 2 & 3, z = i >> 4 & 3;
			x0 = Math.min(x0, x); y0 = Math.min(y0, y); z0 = Math.min(z0, z);
			x1 = Math.max(x1, x + 1); y1 = Math.max(y1, y + 1); z1 = Math.max(z1, z + 1);
		}
		float scale = .5F / max(max(x1-x0, y1-y0), z1-z0);
		mat.scale(scale, scale, scale);
		mat.translate((x0+x1) * -.125, (y0+y1) * -.125, (z0+z1) * -.125);
		part.fillModel(model.clear(), part.getLayer() >= 0 ? part.bounds : 0L);
		model.render(rtb, mat.last(), light, overlay);
		return part.asItemStack();
	}

}
