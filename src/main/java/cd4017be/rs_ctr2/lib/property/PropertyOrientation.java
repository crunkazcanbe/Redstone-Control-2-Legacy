package cd4017be.rs_ctr2.lib.property;

import static cd4017be.rs_ctr2.lib.util.Orientation.*;

import java.util.Arrays;

import cd4017be.rs_ctr2.lib.util.Orientation;
import net.minecraft.block.properties.PropertyEnum;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.EnumFacing;

/**@author CD4017BE (1.12 port) */
public abstract class PropertyOrientation extends PropertyEnum<Orientation> {

	protected PropertyOrientation(String name, Orientation... allowedValues) {
		super(name, Orientation.class, Arrays.asList(allowedValues));
	}

	/**@param placer
	 * @param face clicked face
	 * @return orientation for placement */
	public abstract Orientation getPlacementState(EntityLivingBase placer, EnumFacing face);

	public static final PropertyOrientation HOR_AXIS = new PropertyOrientation(
		"orient", S12, W12, N12, E12
	) {
		@Override
		public Orientation getPlacementState(EntityLivingBase placer, EnumFacing face) {
			return Orientation.byBack(placer.getHorizontalFacing());
		}
	};

	public static final PropertyOrientation ALL_AXIS = new PropertyOrientation(
		"orient", S12, W12, N12, E12, UN, DS
	) {
		@Override
		public Orientation getPlacementState(EntityLivingBase placer, EnumFacing face) {
			float p = placer.rotationPitch;
			if (p > 45F) return DS;
			if (p < -45F) return UN;
			return Orientation.byBack(placer.getHorizontalFacing());
		}
	};

}
