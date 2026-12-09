package cd4017be.rs_ctr2.lib.render.model;

import java.util.*;
import java.util.function.Function;

import com.google.common.collect.ImmutableMap;

import net.minecraft.block.state.IBlockState;
import net.minecraft.client.renderer.block.model.*;
import net.minecraft.client.renderer.block.model.ItemCameraTransforms.TransformType;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.renderer.vertex.VertexFormat;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.client.model.IModel;
import net.minecraftforge.client.model.ModelLoaderRegistry;
import net.minecraftforge.client.model.PerspectiveMapWrapper;
import net.minecraftforge.common.model.IModelState;
import net.minecraftforge.common.model.TRSRTransformation;
import net.minecraftforge.common.property.IExtendedBlockState;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/**Model whose quads come from the TileEntity ({@link ModelData} in the extended block state)
 * or from the item ({@link ModelDataItemOverride}). 1.12 port of the 1.16 "te" model loader.
 * @author CD4017BE */
@SideOnly(Side.CLIENT)
public class TileEntityModel implements IModel {

	private final Map<String, IModel> partModels;
	private final Map<String, String> textures;
	private final ItemCameraTransforms display;

	public TileEntityModel(Map<String, IModel> partModels, Map<String, String> textures, ItemCameraTransforms display) {
		this.partModels = partModels;
		this.textures = textures;
		this.display = display;
	}

	@Override
	public Collection<ResourceLocation> getTextures() {
		Set<ResourceLocation> set = new HashSet<>();
		set.add(ScriptModel.resolve(textures, "particle"));
		for (IModel m : partModels.values())
			set.addAll(m.getTextures());
		return set;
	}

	@Override
	public Collection<ResourceLocation> getDependencies() {
		Set<ResourceLocation> set = new HashSet<>();
		for (IModel m : partModels.values())
			set.addAll(m.getDependencies());
		return set;
	}

	@Override
	public IBakedModel bake(IModelState state, VertexFormat format, Function<ResourceLocation, TextureAtlasSprite> getter) {
		HashMap<String, IBakedModel> map = new HashMap<>(partModels.size());
		for (Map.Entry<String, IModel> e : partModels.entrySet())
			map.put(e.getKey(), e.getValue().bake(state, format, getter));
		return new Baked(map, getter.apply(ScriptModel.resolve(textures, "particle")), display);
	}

	@Override
	public IModelState getDefaultState() {
		return TRSRTransformation.identity();
	}

	/**@param loc model location
	 * @return model or missing model */
	public static IModel ref(ResourceLocation loc) {
		return ModelLoaderRegistry.getModelOrMissing(loc);
	}

	@SideOnly(Side.CLIENT)
	public static class Baked implements IBakedModel {
		final Map<String, IBakedModel> partMap;
		final TextureAtlasSprite particle;
		final ItemCameraTransforms transforms;
		final ImmutableMap<TransformType, TRSRTransformation> tmap;
		final ModelData itemData;

		public Baked(Map<String, IBakedModel> partMap, TextureAtlasSprite particle, ItemCameraTransforms transforms) {
			this(partMap, particle, transforms, null);
		}

		Baked(Map<String, IBakedModel> partMap, TextureAtlasSprite particle, ItemCameraTransforms transforms, ModelData itemData) {
			this.partMap = partMap;
			this.particle = particle;
			this.transforms = transforms;
			this.tmap = PerspectiveMapWrapper.getTransforms(transforms);
			this.itemData = itemData;
		}

		/**@return copy of this model that renders the given data (for items) */
		public Baked withData(ModelData data) {
			return new Baked(partMap, particle, transforms, data);
		}

		@Override
		public List<BakedQuad> getQuads(IBlockState state, EnumFacing side, long rand) {
			ModelData data = itemData;
			if (data == null && state instanceof IExtendedBlockState)
				data = ((IExtendedBlockState)state).getValue(ModelData.PROPERTY);
			if (data == null) return Collections.emptyList();
			List<PartModel> parts = data.parts;
			IBakedModel jitModel = data.jit;
			if (parts == null)
				return jitModel == null ? Collections.emptyList()
					: jitModel.getQuads(state, side, rand);
			ArrayList<BakedQuad> quads = new ArrayList<>();
			for (PartModel part : parts) {
				IBakedModel m = partMap.get(part.name);
				if (m == null) continue;
				List<BakedQuad> list = m.getQuads(state, part.getSource(side), rand);
				if (!part.hasTransform())
					quads.addAll(list);
				else for (BakedQuad q : list)
					quads.add(part.transform(q));
			}
			if (jitModel != null)
				quads.addAll(jitModel.getQuads(state, side, rand));
			return quads;
		}

		@Override public boolean isAmbientOcclusion() { return itemData == null; }
		@Override public boolean isGui3d() { return true; }
		@Override public boolean isBuiltInRenderer() { return false; }

		@Override
		public TextureAtlasSprite getParticleTexture() {
			if (itemData != null && itemData.jit != null && itemData.jit.particle != null)
				return itemData.jit.particle;
			return particle;
		}

		@SuppressWarnings("deprecation")
		@Override public ItemCameraTransforms getItemCameraTransforms() { return transforms; }
		@Override public ItemOverrideList getOverrides() { return ModelDataItemOverride.INSTANCE; }

		@Override
		public org.apache.commons.lang3.tuple.Pair<? extends IBakedModel, javax.vecmath.Matrix4f> handlePerspective(TransformType type) {
			return PerspectiveMapWrapper.handlePerspective(this, tmap, type);
		}
	}

	private static final ArrayList<Runnable> invalidateCaches = new ArrayList<>();

	/**@param cache a function to run when models reload */
	public static void registerCacheInvalidate(Runnable cache) {
		invalidateCaches.add(cache);
	}

	public static void invalidateCaches() {
		for (Runnable r : invalidateCaches) r.run();
	}

}
