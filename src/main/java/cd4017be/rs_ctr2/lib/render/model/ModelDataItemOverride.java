package cd4017be.rs_ctr2.lib.render.model;

import java.util.Collections;
import java.util.function.Supplier;

import it.unimi.dsi.fastutil.ints.Int2ObjectLinkedOpenHashMap;
import net.minecraft.client.renderer.block.model.IBakedModel;
import net.minecraft.client.renderer.block.model.ItemOverrideList;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/**Feeds item specific {@link ModelData} into a {@link TileEntityModel.Baked} for item rendering.
 * @author CD4017BE (1.12 port) */
@SideOnly(Side.CLIENT)
public class ModelDataItemOverride extends ItemOverrideList {

	public static final ModelDataItemOverride INSTANCE = new ModelDataItemOverride();
	private static final int MAX_CACHE = 256;
	private static final Int2ObjectLinkedOpenHashMap<ModelData> MODEL_CACHE = new Int2ObjectLinkedOpenHashMap<>();
	static {
		TileEntityModel.registerCacheInvalidate(MODEL_CACHE::clear);
	}

	private ModelDataItemOverride() {
		super(Collections.emptyList());
	}

	public static ModelData getCached(int hash, Supplier<ModelData> generate) {
		ModelData data = MODEL_CACHE.getAndMoveToFirst(hash);
		if (data == null) {
			while (MODEL_CACHE.size() >= MAX_CACHE) MODEL_CACHE.removeLast();
			MODEL_CACHE.putAndMoveToFirst(hash, data = generate.get());
		}
		return data;
	}

	@Override
	public IBakedModel handleItemState(IBakedModel model, ItemStack stack, World world, EntityLivingBase entity) {
		Item item = stack.getItem();
		if (!(item instanceof IModelDataItem) || !(model instanceof TileEntityModel.Baked)) return model;
		ModelData data = ((IModelDataItem)item).getModelData(stack, world, entity);
		if (data == null) return model;
		return ((TileEntityModel.Baked)model).withData(data);
	}

}
