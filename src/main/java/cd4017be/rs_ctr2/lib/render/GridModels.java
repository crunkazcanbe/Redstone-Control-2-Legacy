package cd4017be.rs_ctr2.lib.render;


import net.minecraft.util.EnumFacing;
import static cd4017be.rs_ctr2.api.grid.GridPart.vec;
import static cd4017be.rs_ctr2.lib.Lib.rl;
import static cd4017be.rs_ctr2.math.Linalg.*;
import static cd4017be.rs_ctr2.math.Orient.*;

import java.util.*;

import cd4017be.rs_ctr2.lib.compat.MatrixStack.Entry;
import cd4017be.rs_ctr2.lib.compat.IVertexBuilder;

import cd4017be.rs_ctr2.api.grid.GridPart;
import cd4017be.rs_ctr2.api.grid.IGridHost;
import cd4017be.rs_ctr2.lib.render.model.JitBakedModel;
import cd4017be.rs_ctr2.lib.util.Orientation;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.block.model.*;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraftforge.client.event.ModelBakeEvent;
import net.minecraftforge.client.event.TextureStitchEvent;
import net.minecraftforge.client.model.IModel;
import net.minecraftforge.client.model.ModelLoader;
import net.minecraftforge.client.model.ModelLoaderRegistry;
import net.minecraftforge.common.model.TRSRTransformation;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/**
 * @author CD4017BE */
@SideOnly(Side.CLIENT)
public class GridModels {

	public static final GridModels MODELS = new GridModels();
	private static final HashSet<ResourceLocation> SPECIAL = new HashSet<>();
	private static final HashMap<ResourceLocation, IBakedModel> BAKED = new HashMap<>();

	/** 1.16 ModelLoader.addSpecialModel stand-in: model gets baked on resource reload */
	public static void addSpecialModel(ResourceLocation loc) {
		if (loc != null) SPECIAL.add(loc);
	}

	/**@param loc special model or ModelResourceLocation (item/block variant)
	 * @return the baked model (missing model if not available) */
	public IBakedModel getModel(ResourceLocation loc) {
		ModelManager mm = Minecraft.getMinecraft().getRenderItem().getItemModelMesher().getModelManager();
		if (loc instanceof ModelResourceLocation)
			return mm.getModel((ModelResourceLocation)loc);
		IBakedModel m = BAKED.get(loc);
		return m != null ? m : mm.getMissingModel();
	}

	@SubscribeEvent
	public void onTextureStitch(TextureStitchEvent.Pre event) {
		if (event.getMap() != Minecraft.getMinecraft().getTextureMapBlocks()) return;
		for (ResourceLocation loc : SPECIAL)
			for (ResourceLocation tex : ModelLoaderRegistry.getModelOrMissing(loc).getTextures())
				event.getMap().registerSprite(tex);
	}

	@SubscribeEvent
	public void onModelBake(ModelBakeEvent event) {
		BAKED.clear();
		for (ResourceLocation loc : SPECIAL) {
			IModel m = ModelLoaderRegistry.getModelOrMissing(loc);
			BAKED.put(loc, m.bake(m.getDefaultState(), DefaultVertexFormats.ITEM, ModelLoader.defaultTextureGetter()));
		}
	}
	public static final ResourceLocation[] PORTS;
	static {
		ResourceLocation obj_p = rl("part/obj_p"), obj_u = rl("part/obj_u");
		PORTS = new ResourceLocation[] {
			rl("part/data_in"), rl("part/data_out"),
			rl("part/power_p"), rl("part/power_u"),
			rl("part/item_p"), rl("part/item_u"),
			rl("part/fluid_p"), rl("part/fluid_u"),
			obj_p, obj_u, obj_p, obj_u, obj_p, obj_u, obj_p, obj_u
		};
	}

	private static final int[] ORIENTS = {
		Orientation.W12.o, Orientation.E12.o,
		Orientation.DS.o, Orientation.UN.o,
		Orientation.N12.o, Orientation.S12.o
	};

	public static void drawPort(JitBakedModel model, short port, boolean master, long b, long opaque) {
		opaque |= b;
		int p = IGridHost.posOfport(port);
		int q = IGridHost.posOfport(port - 0x111);
		int o = Integer.numberOfTrailingZeros(0x111 & ~port) >> 1 & 6;
		if (o >= 6 || p >= 0 && q >= 0 && (opaque >> p & opaque >> q & 1) != 0) return;
		boolean outer = p < 0 || q < 0;
		if (p < 0 || (b >> p & 1) == 0) {
			if (q < 0 || (b >> q & 1) == 0) return;
			p = q;
			o |= 1;
		}
		o = ORIENTS[o];
		float[] vec = dadd(3, sca(3, vec(p), .25F), -.375F);
		orient(inv(o), vec);
		origin(o, dadd(3, vec, .375F), 0.5F, 0.5F, 0.5F);
		addOriented(
			model.quads(outer ? orient(o, 3) : JitBakedModel.INNER),
			MODELS.getModel(PORTS[port >> 11 & 14 | (master ? 1:0)]),
			null, o, vec
		);
	}

	public static void putCube(ResourceLocation key, JitBakedModel model, long b, long opaque, int ofs, int orient) {
		IBakedModel faces = MODELS.getModel(key);
		float[] v = originOf(orient, ofs);
		if ((b & ~opaque) != 0)
			addOriented(model.inner(), faces, null, orient, v);
		for (int i = 0; i < 6; i++) {
			int j = targetFace(i, opaque, b, orient);
			if (j == JitBakedModel.NONE) continue;
			addOriented(model.quads(j), faces, EnumFacing.getFront(i), orient, v);
		}
	}

	public static void addOriented(
		ArrayList<BakedQuad> dest, IBakedModel model, EnumFacing face, int o, float[] v
	) {
		for (BakedQuad quad : model.getQuads(null, face, 0L))
			dest.add(orient(o, quad, v));
	}

	public static int targetFace(int i, long opaque, long b, int orient) {
		opaque = ~(opaque | b);
		int j = orient(orient, i);
		if ((b & GridPart.FACES[j]) != 0) return j;
		else {
			int s = GridPart.step(j);
			if ((((j & 1) != 0 ? b << s : b >>> s) & opaque) == 0) return JitBakedModel.NONE;
			return JitBakedModel.INNER;
		}
	}

	private static float[] originOf(int orient, int ofs) {
		return origin(orient, sca(3, vec(ofs), .25F), .5F, .5F, .5F);
	}

	private static final float _255 = 1F/255F;

	public static void draw(ResourceLocation key, Entry mat, IVertexBuilder vb, int color, int light, int overlay) {
		float r = (color >> 16 & 0xff) * _255,
		      g = (color >> 8  & 0xff) * _255,
		      b = (color       & 0xff) * _255,
		      a = (color >>> 24      ) * _255;
		for (BakedQuad quad : MODELS.getModel(key).getQuads(null, null, 0L))
			vb.addVertexData(mat, quad, r, g, b, a, light, overlay);
	}

}
