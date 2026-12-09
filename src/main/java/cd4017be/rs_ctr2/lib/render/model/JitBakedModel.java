package cd4017be.rs_ctr2.lib.render.model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import cd4017be.rs_ctr2.lib.compat.IRenderTypeBuffer;
import cd4017be.rs_ctr2.lib.compat.IVertexBuilder;
import cd4017be.rs_ctr2.lib.compat.MatrixStack.Entry;
import cd4017be.rs_ctr2.lib.compat.RenderType;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.block.model.IBakedModel;
import net.minecraft.client.renderer.block.model.ItemOverrideList;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.util.BlockRenderLayer;
import net.minecraft.util.EnumFacing;
import net.minecraftforge.client.MinecraftForgeClient;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/**A model whose quads are assembled at runtime (by grid parts).
 * @author CD4017BE (1.12 port) */
@SideOnly(Side.CLIENT)
public class JitBakedModel implements IBakedModel {

	public static final int INNER = 6, NONE = 7, AOC = 1, GUI3D = 2, LIT = 3, LAYERED = 4;
	public static final int L_SOLID = 0, L_CUTOUT = 8, L_CUTMIP = 16, L_TRANSP = 24;
	/** same order as the L_* constants */
	public static final BlockRenderLayer[] LAYERS = {
		BlockRenderLayer.SOLID, BlockRenderLayer.CUTOUT,
		BlockRenderLayer.CUTOUT_MIPPED, BlockRenderLayer.TRANSLUCENT
	};
	private static final RenderType[] TYPES = {
		RenderType.solid(), RenderType.cutout(), RenderType.cutoutMipped(), RenderType.translucent()
	};

	public static JitBakedModel make(ModelData data, int mode) {
		JitBakedModel jm = new JitBakedModel(mode);
		data.jit = jm;
		return jm;
	}

	public static JitBakedModel make(ModelData data) {
		return make(data, 0);
	}

	public static int renderTypeIdx(BlockRenderLayer t) {
		for(int i = 0; i < LAYERS.length; i++)
			if(LAYERS[i] == t) return i << 3;
		return 0;
	}

	@SuppressWarnings("unchecked")
	private final ArrayList<BakedQuad>[] quads = new ArrayList[32];
	public TextureAtlasSprite particle;
	private final byte mode;

	public JitBakedModel(int mode) {
		this.mode = (byte)mode;
	}

	public JitBakedModel clear() {
		for (ArrayList<?> q : quads)
			if (q != null) q.clear();
		return this;
	}

	public ArrayList<BakedQuad> inner() {
		return quads(INNER);
	}

	public ArrayList<BakedQuad> inner(int layer) {
		return quads(INNER | layer);
	}

	public ArrayList<BakedQuad> face(EnumFacing side, int layer) {
		return quads(side.ordinal() | layer);
	}

	public ArrayList<BakedQuad> quads(int i) {
		ArrayList<BakedQuad> fq = quads[i];
		return fq != null ? fq : (quads[i] = new ArrayList<>());
	}

	private List<BakedQuad> getQuads(int i) {
		return quads[i] == null ? Collections.emptyList() : quads[i];
	}

	/**@return whether there are quads to render in the given layer */
	public boolean hasLayer(BlockRenderLayer layer) {
		if ((mode & LAYERED) == 0) return layer == BlockRenderLayer.SOLID;
		int l = renderTypeIdx(layer);
		for (int i = 0; i <= INNER; i++)
			if (quads[l | i] != null && !quads[l | i].isEmpty()) return true;
		return false;
	}

	@Override
	public List<BakedQuad> getQuads(IBlockState state, EnumFacing side, long rand) {
		int s = side == null ? INNER : side.ordinal();
		if ((mode & LAYERED) == 0) return getQuads(s);
		BlockRenderLayer t = MinecraftForgeClient.getRenderLayer();
		if (t != null) return getQuads(renderTypeIdx(t) | s);
		List<BakedQuad> q = null;
		for (boolean mod = false; s < quads.length; s+=8)
			if (q == null) q = quads[s];
			else if (quads[s] != null) {
				(mod ? q : (q = new ArrayList<>(q))).addAll(quads[s]);
				mod = true;
			}
		return q == null ? Collections.emptyList() : q;
	}

	@Override public boolean isAmbientOcclusion() { return (mode & AOC) != 0; }
	@Override public boolean isGui3d() { return (mode & GUI3D) != 0; }
	@Override public boolean isBuiltInRenderer() { return false; }
	@Override public TextureAtlasSprite getParticleTexture() { return particle; }
	@Override public ItemOverrideList getOverrides() { return ItemOverrideList.NONE; }

	public void render(IRenderTypeBuffer rtb, Entry mat, int light, int overlayColor) {
		for (int i = 0; i < LAYERS.length; i++) {
			IVertexBuilder vb = rtb.getBuffer(TYPES[i]);
			for (int j = 0; j <= INNER; j++) {
				ArrayList<BakedQuad> q = quads[i << 3 | j];
				if (q == null) continue;
				for (BakedQuad quad : q)
					vb.addVertexData(mat, quad, 1, 1, 1, 1, light, overlayColor);
			}
		}
	}

}
