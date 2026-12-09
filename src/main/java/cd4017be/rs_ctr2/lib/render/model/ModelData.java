package cd4017be.rs_ctr2.lib.render.model;

import java.util.List;

import net.minecraftforge.common.property.IUnlistedProperty;

/**1.12 replacement for the 1.16 IModelData/ModelDataMap used by grid and frame models.
 * Passed to the baked model through an {@link IUnlistedProperty} of the extended block state. */
public class ModelData {

	public static final IUnlistedProperty<ModelData> PROPERTY = new IUnlistedProperty<ModelData>() {
		@Override public String getName() { return "model_data"; }
		@Override public boolean isValid(ModelData value) { return true; }
		@Override public Class<ModelData> getType() { return ModelData.class; }
		@Override public String valueToString(ModelData value) { return "model_data"; }
	};

	public static final ModelData EMPTY = new ModelData();

	public List<PartModel> parts;
	public JitBakedModel jit;

}
