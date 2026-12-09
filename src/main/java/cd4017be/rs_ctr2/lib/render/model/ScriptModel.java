package cd4017be.rs_ctr2.lib.render.model;

import java.io.*;
import java.util.*;
import java.util.function.Function;

import javax.script.ScriptException;

import com.google.common.collect.ImmutableList;
import com.google.common.collect.ImmutableMap;

import cd4017be.rs_ctr2.lib.Lib;
import cd4017be.rs_ctr2.lib.render.model.ScriptModelBuilder.Quad;
import cd4017be.rs_ctr2.lib.script.ScriptLoader;
import cd4017be.rs_ctr2.lib.script.obj.IOperand;
import cd4017be.rs_ctr2.lib.script.obj.Nil;
import net.minecraft.client.renderer.block.model.*;
import net.minecraft.client.renderer.block.model.ItemCameraTransforms.TransformType;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.renderer.vertex.VertexFormat;
import net.minecraft.client.resources.IResource;
import net.minecraft.client.resources.IResourceManager;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.client.model.IModel;
import net.minecraftforge.client.model.PerspectiveMapWrapper;
import net.minecraftforge.common.model.IModelState;
import net.minecraftforge.common.model.TRSRTransformation;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/**A model that generates its quads with script code (1.12 port of the 1.16 "rcp" model loader).
 * @author CD4017BE */
@SideOnly(Side.CLIENT)
public class ScriptModel implements IModel {

	final Quad[] quads;
	final Map<String, String> textures;
	final ItemCameraTransforms display;
	final boolean ao, gui3d;

	public ScriptModel(List<Quad> list, Map<String, String> textures, ItemCameraTransforms display, boolean ao, boolean gui3d) {
		this.quads = list.toArray(new Quad[list.size()]);
		this.textures = textures;
		this.display = display;
		this.ao = ao;
		this.gui3d = gui3d;
	}

	/**@return the texture location for a script texture name, following #references */
	public static ResourceLocation resolve(Map<String, String> textures, String name) {
		String s = name;
		for (int i = 0; i < 8 && s != null; i++) {
			if (s.startsWith("#")) s = s.substring(1);
			String t = textures.get(s);
			if (t == null) break;
			if (!t.startsWith("#")) return new ResourceLocation(t);
			s = t;
		}
		return new ResourceLocation("missingno");
	}

	@Override
	public Collection<ResourceLocation> getTextures() {
		HashSet<ResourceLocation> set = new HashSet<>();
		for (Quad q : quads) set.add(resolve(textures, q.tex));
		set.add(resolve(textures, "particle"));
		return set;
	}

	@Override
	public IBakedModel bake(IModelState state, VertexFormat format, Function<ResourceLocation, TextureAtlasSprite> getter) {
		TRSRTransformation t = state.apply(Optional.empty()).orElse(TRSRTransformation.identity());
		boolean iden = t.isIdentity();
		javax.vecmath.Matrix4f mat = iden ? null : t.getMatrix();
		Function<String, TextureAtlasSprite> resolver = n -> getter.apply(resolve(textures, n));
		List<BakedQuad> general = new ArrayList<>();
		Map<EnumFacing, List<BakedQuad>> faces = new EnumMap<>(EnumFacing.class);
		for (EnumFacing f : EnumFacing.values()) faces.put(f, new ArrayList<>());
		for (Quad q : quads) q.bake(general, faces, mat, iden ? null : t::rotate, resolver);
		return new Baked(general, faces, resolver.apply("particle"), display, ao, gui3d);
	}

	@Override
	public IModelState getDefaultState() {
		return TRSRTransformation.identity();
	}

	@SideOnly(Side.CLIENT)
	public static class Baked implements IBakedModel {
		final List<BakedQuad> general;
		final Map<EnumFacing, List<BakedQuad>> faces;
		final TextureAtlasSprite particle;
		final ImmutableMap<TransformType, TRSRTransformation> transforms;
		final ItemCameraTransforms display;
		final boolean ao, gui3d;

		public Baked(List<BakedQuad> general, Map<EnumFacing, List<BakedQuad>> faces, TextureAtlasSprite particle,
			ItemCameraTransforms display, boolean ao, boolean gui3d) {
			this.general = ImmutableList.copyOf(general);
			this.faces = faces;
			this.particle = particle;
			this.display = display;
			this.transforms = PerspectiveMapWrapper.getTransforms(display);
			this.ao = ao;
			this.gui3d = gui3d;
		}

		@Override
		public List<BakedQuad> getQuads(net.minecraft.block.state.IBlockState state, EnumFacing side, long rand) {
			return side == null ? general : faces.get(side);
		}

		@Override public boolean isAmbientOcclusion() { return ao; }
		@Override public boolean isGui3d() { return gui3d; }
		@Override public boolean isBuiltInRenderer() { return false; }
		@Override public TextureAtlasSprite getParticleTexture() { return particle; }
		@SuppressWarnings("deprecation")
		@Override public ItemCameraTransforms getItemCameraTransforms() { return display; }
		@Override public ItemOverrideList getOverrides() { return ItemOverrideList.NONE; }

		@Override
		public org.apache.commons.lang3.tuple.Pair<? extends IBakedModel, javax.vecmath.Matrix4f> handlePerspective(TransformType type) {
			return PerspectiveMapWrapper.handlePerspective(this, transforms, type);
		}
	}

	/** compiles model scripts and loads .rcp script files */
	@SideOnly(Side.CLIENT)
	public static class Loader extends ScriptLoader {

		public static final Loader INSTANCE = new Loader();
		IResourceManager manager;
		private final ScriptModelBuilder builder = new ScriptModelBuilder();

		public void reload(IResourceManager rm) {
			manager = rm;
			scripts.clear();
		}

		public List<Quad> compileQuads(Reader r, String name) {
			try {
				return new ArrayList<>(builder.run(compile(name, r)));
			} catch(ScriptException | IOException e) {
				throw new RuntimeException(e);
			}
		}

		@Override
		protected IOperand load(String name) {
			ResourceLocation rl = new ResourceLocation(name);
			rl = new ResourceLocation(rl.getResourceDomain(), "models/" + rl.getResourcePath() + ".rcp");
			try(IResource r = manager.getResource(rl)) {
				return compile(name, new InputStreamReader(r.getInputStream()));
			} catch(IOException | ScriptException e) {
				Lib.LOG.error("Failed to load model script " + rl, e);
				return Nil.NIL;
			}
		}
	}

}
